// Copyright 2026 Goldman Sachs
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package org.finos.legend.engine.plan.execution.stores.graphQLStore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.Header;
import org.apache.http.HttpResponse;

import java.util.ArrayList;
import java.util.List;

public final class GraphQLHttpFailure
{
    private static final int MAX_BODY_LENGTH = 1000;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private GraphQLHttpFailure()
    {
    }

    // Gateways answer 401/403 with an empty body and put the reason in the status line and the
    // WWW-Authenticate header, so fall back to those instead of ending the message with a bare " - ".
    public static String describe(HttpResponse response, String responseBody)
    {
        int statusCode = response.getStatusLine().getStatusCode();
        String reason = response.getStatusLine().getReasonPhrase();
        String message = "status " + statusCode + (reason == null || reason.isEmpty() ? "" : " " + reason);
        if (responseBody == null || responseBody.trim().isEmpty())
        {
            Header authenticate = response.getFirstHeader("WWW-Authenticate");
            return message + (authenticate == null ? " (empty response body)" : " (empty response body; WWW-Authenticate: " + truncated(authenticate.getValue()) + ")");
        }
        String graphQLMessages = graphQLErrorMessages(responseBody);
        return message + " - " + truncated(graphQLMessages == null ? responseBody : graphQLMessages);
    }

    public static String errorMessages(JsonNode errors)
    {
        List<String> messages = new ArrayList<>();
        errors.forEach(e -> messages.add(e.hasNonNull("message") ? e.get("message").asText() : e.toString()));
        return String.join("; ", messages);
    }

    private static String truncated(String text)
    {
        return text.length() <= MAX_BODY_LENGTH ? text : text.substring(0, MAX_BODY_LENGTH) + "... (truncated)";
    }

    private static String graphQLErrorMessages(String responseBody)
    {
        try
        {
            JsonNode errors = OBJECT_MAPPER.readTree(responseBody).get("errors");
            if (errors == null || !errors.isArray() || errors.size() == 0)
            {
                return null;
            }
            return errorMessages(errors);
        }
        catch (Exception e)
        {
            return null;
        }
    }
}
