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
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.factory.Maps;
import org.finos.legend.engine.protocol.graphQLStore.executionPlan.GraphQLListVariable;
import org.finos.legend.engine.shared.core.operational.errorManagement.EngineException;
import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.Map;

public class TestGraphQLListVariableResolver
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String VALUE_FILTER = "{\"key\":\"test_key\",\"value\":{\"$var\":\"filterValue\",\"onAbsent\":\"drop\"}}";
    private static final String DEPARTMENT_FILTER = "{\"key\":\"department\",\"value\":{\"$var\":\"department\",\"onAbsent\":\"drop\"}}";
    private static final String FILTER_WITH_OMITTABLE_COMPARISON = "{\"key\":\"k\",\"value\":{\"$var\":\"v\"},\"comparison\":{\"$var\":\"cmp\",\"onAbsent\":\"omit\"}}";

    private static GraphQLListVariable listVariable(boolean sendWhenEmpty, String... elements)
    {
        GraphQLListVariable listVariable = new GraphQLListVariable();
        listVariable.name = "filters";
        listVariable.sendWhenEmpty = sendWhenEmpty;
        listVariable.elements = Lists.mutable.with(elements);
        return listVariable;
    }

    private static JsonNode resolve(GraphQLListVariable listVariable, Map<String, Object> values)
    {
        return GraphQLListVariableResolver.resolve(listVariable, new GraphQLListVariableResolver.VariableLookup()
        {
            @Override
            public boolean has(String name)
            {
                return values.containsKey(name);
            }

            @Override
            public Object get(String name)
            {
                return values.get(name);
            }
        });
    }

    private static JsonNode json(String text) throws Exception
    {
        return OBJECT_MAPPER.readTree(text);
    }

    @Test
    public void presentVariableIsSubstitutedIntoItsElement() throws Exception
    {
        JsonNode resolved = resolve(listVariable(false, VALUE_FILTER), Maps.mutable.with("filterValue", "test-value"));

        Assert.assertEquals(json("[{\"key\":\"test_key\",\"value\":\"test-value\"}]"), resolved);
    }

    @Test
    public void absentDropVariableDropsOnlyItsElement() throws Exception
    {
        JsonNode resolved = resolve(listVariable(false, VALUE_FILTER, DEPARTMENT_FILTER), Maps.mutable.with("department", "TECH"));

        Assert.assertEquals(json("[{\"key\":\"department\",\"value\":\"TECH\"}]"), resolved);
    }

    @Test
    public void explicitNullIsSentWhereAMissingVariableWouldDropTheElement() throws Exception
    {
        Map<String, Object> values = Maps.mutable.empty();
        values.put("filterValue", null);

        Assert.assertEquals(json("[{\"key\":\"test_key\",\"value\":null}]"), resolve(listVariable(false, VALUE_FILTER), values));
        Assert.assertNull(resolve(listVariable(false, VALUE_FILTER), Maps.mutable.empty()));
    }

    @Test
    public void explicitNullBoundToOmitVariableIsSentInItsField() throws Exception
    {
        Map<String, Object> values = Maps.mutable.with("v", "x");
        values.put("cmp", null);

        Assert.assertEquals(json("[{\"key\":\"k\",\"value\":\"x\",\"comparison\":null}]"), resolve(listVariable(false, FILTER_WITH_OMITTABLE_COMPARISON), values));
    }

    @Test
    public void explicitNullBoundToRequiredVariableIsSentNotReportedAsMissing() throws Exception
    {
        Map<String, Object> values = Maps.mutable.empty();
        values.put("v", null);
        values.put("cmp", "EQ");

        Assert.assertEquals(json("[{\"key\":\"k\",\"value\":null,\"comparison\":\"EQ\"}]"), resolve(listVariable(false, FILTER_WITH_OMITTABLE_COMPARISON), values));
    }

    @Test
    public void explicitNullBareListVariableContributesNoElements() throws Exception
    {
        Map<String, Object> values = Maps.mutable.empty();
        values.put("ids", null);

        Assert.assertEquals(json("[]"), resolve(listVariable(true, "{\"$var\":\"ids\"}"), values));
    }

    @Test
    public void emptyCollectionBoundToDropVariableKeepsItsElement() throws Exception
    {
        JsonNode resolved = resolve(listVariable(false, DEPARTMENT_FILTER), Maps.mutable.with("department", Collections.emptyList()));

        Assert.assertEquals(json("[{\"key\":\"department\",\"value\":[]}]"), resolved);
    }

    @Test
    public void emptyCollectionBoundToOmitVariableIsSentInItsField() throws Exception
    {
        Map<String, Object> values = Maps.mutable.with("v", "x");
        values.put("cmp", Collections.emptyList());

        Assert.assertEquals(json("[{\"key\":\"k\",\"value\":\"x\",\"comparison\":[]}]"), resolve(listVariable(false, FILTER_WITH_OMITTABLE_COMPARISON), values));
    }

    @Test
    public void everyElementDroppedLeavesTheVariableOutOfTheRequest()
    {
        Assert.assertNull(resolve(listVariable(false, VALUE_FILTER), Maps.mutable.empty()));
    }

    @Test
    public void everyElementDroppedStillSendsAnEmptyListWhenTheArgumentIsRequired() throws Exception
    {
        Assert.assertEquals(json("[]"), resolve(listVariable(true, VALUE_FILTER), Maps.mutable.empty()));
    }

    @Test
    public void elementWithNoVariablesIsAlwaysKept() throws Exception
    {
        String fixed = "{\"key\":\"active\",\"value\":\"true\"}";

        Assert.assertEquals(json("[{\"key\":\"active\",\"value\":\"true\"}]"), resolve(listVariable(false, fixed, VALUE_FILTER), Maps.mutable.empty()));
    }

    @Test
    public void missingRequiredVariableFailsLoudly()
    {
        String withRequired = "{\"key\":\"k\",\"value\":{\"$var\":\"must\"}}";

        EngineException e = Assert.assertThrows(EngineException.class, () -> resolve(listVariable(false, withRequired), Maps.mutable.empty()));
        Assert.assertTrue(e.getMessage().contains("'must'") && e.getMessage().contains("'filters'"));
    }

    @Test
    public void requiredVariableBoundToAnEmptyListIsNotReportedAsMissing() throws Exception
    {
        String bare = "{\"$var\":\"ids\"}";

        Assert.assertEquals(json("[]"), resolve(listVariable(true, bare), Maps.mutable.with("ids", Collections.emptyList())));
    }

    @Test
    public void nestedVariablesAreSubstitutedAtEveryDepth() throws Exception
    {
        String nested = "{\"outer\":{\"inner\":[{\"$var\":\"a\"},3]}}";

        Assert.assertEquals(json("[{\"outer\":{\"inner\":[7,3]}}]"), resolve(listVariable(false, nested), Maps.mutable.with("a", 7)));
    }

    @Test
    public void dropVariableNestedInsideAnObjectDropsTheWholeElement() throws Exception
    {
        String nestedDrop = "{\"outer\":{\"value\":{\"$var\":\"d\",\"onAbsent\":\"drop\"}}}";

        Assert.assertEquals(json("[]"), resolve(listVariable(true, nestedDrop), Maps.mutable.empty()));
    }

    @Test
    public void bareMultiValuedVariableIsSplicedIntoTheListInsteadOfNestedInIt() throws Exception
    {
        String bare = "{\"$var\":\"ids\",\"onAbsent\":\"drop\"}";

        Assert.assertEquals(json("[1,2,3]"), resolve(listVariable(false, bare), Maps.mutable.with("ids", Lists.mutable.with(1, 2, 3))));
    }

    @Test
    public void malformedElementTemplateFailsWithTheListArgumentNamed()
    {
        EngineException e = Assert.assertThrows(EngineException.class, () -> resolve(listVariable(false, "{not json"), Maps.mutable.empty()));
        Assert.assertTrue(e.getMessage().contains("'filters'"));
    }

    @Test
    public void omitVariableWithAbsentValueIsLeftOutOfItsFilterAndTheFilterIsKept() throws Exception
    {
        JsonNode resolved = resolve(listVariable(false, FILTER_WITH_OMITTABLE_COMPARISON), Maps.mutable.with("v", "x"));

        Assert.assertEquals(json("[{\"key\":\"k\",\"value\":\"x\"}]"), resolved);
    }

    @Test
    public void omitVariableWithPresentValueIsSent() throws Exception
    {
        Map<String, Object> values = Maps.mutable.with("v", "x");
        values.put("cmp", "EQ");

        Assert.assertEquals(json("[{\"key\":\"k\",\"value\":\"x\",\"comparison\":\"EQ\"}]"), resolve(listVariable(false, FILTER_WITH_OMITTABLE_COMPARISON), values));
    }
}
