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

import org.apache.http.HttpResponse;
import org.apache.http.HttpVersion;
import org.apache.http.message.BasicHttpResponse;
import org.junit.Assert;
import org.junit.Test;

public class TestGraphQLHttpFailure
{
    private static String xs(int count)
    {
        return new String(new char[count]).replace('\0', 'x');
    }

    private static HttpResponse response(int status, String reason)
    {
        return new BasicHttpResponse(HttpVersion.HTTP_1_1, status, reason);
    }

    @Test
    public void graphQLShapedBodyIsReducedToItsMessages()
    {
        String body = "{\"errors\":[{\"message\":\"first problem\",\"locations\":[{\"line\":1}]},{\"message\":\"second problem\"}],\"data\":null}";

        Assert.assertEquals("status 400 Bad Request - first problem; second problem", GraphQLHttpFailure.describe(response(400, "Bad Request"), body));
    }

    @Test
    public void errorEntryWithoutMessageFallsBackToItsJson()
    {
        Assert.assertEquals("status 400 Bad Request - {\"code\":7}", GraphQLHttpFailure.describe(response(400, "Bad Request"), "{\"errors\":[{\"code\":7}]}"));
    }

    @Test
    public void nonGraphQLBodyIsKeptVerbatim()
    {
        Assert.assertEquals("status 502 Bad Gateway - upstream timed out", GraphQLHttpFailure.describe(response(502, "Bad Gateway"), "upstream timed out"));
        Assert.assertEquals("status 500 Server Error - {\"errors\":[]}", GraphQLHttpFailure.describe(response(500, "Server Error"), "{\"errors\":[]}"));
    }

    @Test
    public void emptyBodyReportsTheAuthenticateHeaderWhenPresent()
    {
        HttpResponse unauthorized = response(401, "Unauthorized");
        unauthorized.addHeader("WWW-Authenticate", "Bearer realm=\"api\"");

        Assert.assertEquals("status 401 Unauthorized (empty response body; WWW-Authenticate: Bearer realm=\"api\")", GraphQLHttpFailure.describe(unauthorized, ""));
    }

    @Test
    public void emptyBodyWithoutAuthenticateHeaderSaysSo()
    {
        Assert.assertEquals("status 403 Forbidden (empty response body)", GraphQLHttpFailure.describe(response(403, "Forbidden"), null));
    }

    @Test
    public void missingReasonPhraseIsOmitted()
    {
        Assert.assertEquals("status 401 (empty response body)", GraphQLHttpFailure.describe(response(401, ""), "  "));
    }

    @Test
    public void nullMessageFallsBackToTheErrorJson()
    {
        Assert.assertEquals("status 400 Bad Request - {\"message\":null}", GraphQLHttpFailure.describe(response(400, "Bad Request"), "{\"errors\":[{\"message\":null}]}"));
    }

    @Test
    public void oversizedBodyIsTruncated()
    {
        String body = xs(5000);

        Assert.assertEquals("status 502 Bad Gateway - " + xs(1000) + "... (truncated)", GraphQLHttpFailure.describe(response(502, "Bad Gateway"), body));
    }

    @Test
    public void oversizedAuthenticateHeaderIsTruncated()
    {
        HttpResponse unauthorized = response(401, "Unauthorized");
        unauthorized.addHeader("WWW-Authenticate", xs(5000));

        Assert.assertEquals("status 401 Unauthorized (empty response body; WWW-Authenticate: " + xs(1000) + "... (truncated))", GraphQLHttpFailure.describe(unauthorized, ""));
    }
}
