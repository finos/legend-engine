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

package org.finos.legend.engine.plan.execution.stores.graphQLStore.plugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.eclipse.collections.api.factory.Lists;
import org.finos.legend.engine.protocol.graphQLStore.executionPlan.GraphQLListVariable;
import org.finos.legend.engine.shared.core.operational.errorManagement.EngineException;

import java.io.IOException;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

final class GraphQLListVariableResolver
{
    private static final String VARIABLE_MARKER = "$var";
    private static final String ON_ABSENT = "onAbsent";
    private static final String DROP = "drop";
    private static final String OMIT = "omit";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    interface VariableLookup
    {
        boolean has(String name);

        Object get(String name);
    }

    private GraphQLListVariableResolver()
    {
    }

    // Returns null when the variable should be left out of the request entirely
    static JsonNode resolve(GraphQLListVariable listVariable, VariableLookup variables)
    {
        ArrayNode resolved = OBJECT_MAPPER.createArrayNode();
        for (String element : listVariable.elements)
        {
            resolveElement(listVariable.name, element, variables).forEach(resolved::add);
        }
        return resolved.size() == 0 && !listVariable.sendWhenEmpty ? null : resolved;
    }

    private static List<JsonNode> resolveElement(String listName, String elementJson, VariableLookup variables)
    {
        JsonNode template;
        try
        {
            template = OBJECT_MAPPER.readTree(elementJson);
        }
        catch (IOException e)
        {
            throw new EngineException("GraphQL store: malformed element template for list argument '" + listName + "': " + e.getMessage());
        }
        try
        {
            JsonNode resolved = substitute(listName, template, variables);
            if (isVariableMarker(template) && resolved.isArray())
            {
                return Lists.mutable.ofAll(resolved);
            }
            if (isVariableMarker(template) && resolved.isNull())
            {
                return Collections.emptyList();
            }
            return resolved.isMissingNode() ? Collections.emptyList() : Collections.singletonList(resolved);
        }
        catch (ElementDropped dropped)
        {
            return Collections.emptyList();
        }
    }

    private static JsonNode substitute(String listName, JsonNode template, VariableLookup variables)
    {
        if (template.isObject())
        {
            if (isVariableMarker(template))
            {
                return substituteVariable(listName, template, variables);
            }
            ObjectNode result = OBJECT_MAPPER.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> fields = template.fields();
            while (fields.hasNext())
            {
                Map.Entry<String, JsonNode> field = fields.next();
                JsonNode value = substitute(listName, field.getValue(), variables);
                if (!value.isMissingNode())
                {
                    result.set(field.getKey(), value);
                }
            }
            return result;
        }
        if (template.isArray())
        {
            ArrayNode result = OBJECT_MAPPER.createArrayNode();
            template.forEach(child ->
            {
                JsonNode value = substitute(listName, child, variables);
                if (!value.isMissingNode())
                {
                    result.add(value);
                }
            });
            return result;
        }
        return template;
    }

    private static JsonNode substituteVariable(String listName, JsonNode marker, VariableLookup variables)
    {
        String variableName = marker.get(VARIABLE_MARKER).asText();
        if (!variables.has(variableName))
        {
            String onAbsent = marker.path(ON_ABSENT).asText("");
            if (DROP.equals(onAbsent))
            {
                throw ElementDropped.INSTANCE;
            }
            if (OMIT.equals(onAbsent))
            {
                return MissingNode.getInstance();
            }
            throw new EngineException("GraphQL store: unable to resolve required variable '" + variableName + "' used by list argument '" + listName + "'");
        }
        Object value = variables.get(variableName);
        return value == null ? NullNode.getInstance() : OBJECT_MAPPER.valueToTree(value);
    }

    private static boolean isVariableMarker(JsonNode template)
    {
        return template.isObject() && template.has(VARIABLE_MARKER) && (template.size() == 1 || template.size() == 2 && template.has(ON_ABSENT));
    }

    private static final class ElementDropped extends RuntimeException
    {
        private static final ElementDropped INSTANCE = new ElementDropped();

        private ElementDropped()
        {
            super(null, null, false, false);
        }
    }
}
