// Copyright 2022 Goldman Sachs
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

package org.finos.legend.engine.query.graphQL.api.execute.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.io.IOException;

public class Query
{
    public String operationName;
    public String query;
    @JsonDeserialize(using = VariablesDeserializer.class)
    public String variables;

    public static class VariablesDeserializer extends JsonDeserializer<String>
    {
        @Override
        public String deserialize(JsonParser parser, DeserializationContext context) throws IOException
        {
            JsonNode node = context.readTree(parser);
            if (node.isTextual())
            {
                return node.textValue();
            }
            if (node.isObject() || node.isNull())
            {
                return node.toString();
            }
            return (String) context.handleUnexpectedToken(String.class, parser.currentToken(), parser, "'variables' must be a JSON object or a string but was %s", node.getNodeType());
        }
    }
}
