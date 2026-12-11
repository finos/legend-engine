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

package org.finos.legend.engine.protocol.test;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.factory.Maps;
import org.eclipse.collections.impl.list.mutable.FastList;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.CompositeExecutionPlan;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.SingleExecutionPlan;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;

public class TestCompositeExecutionPlan
{
    private static final SingleExecutionPlan FIRST = new SingleExecutionPlan();
    private static final SingleExecutionPlan SECOND = new SingleExecutionPlan();

    private static CompositeExecutionPlan plan(String defaultKey)
    {
        return new CompositeExecutionPlan(Maps.mutable.with("first", FIRST, "second", SECOND), "executionKey", Lists.mutable.with("first", "second"), defaultKey);
    }

    private static Function<String, Object> noPathVariable()
    {
        return name ->
        {
            throw new IllegalArgumentException("No group with name <" + name + ">");
        };
    }

    @Test
    public void pathVariableWinsOverDefault()
    {
        Assertions.assertSame(SECOND, plan("first").getSingleExecutionPlan(name -> "second", Maps.mutable.empty()));
    }

    @Test
    public void requestParameterWinsOverDefault()
    {
        Map<String, Object> params = Maps.mutable.with("executionKey", FastList.newListWith("second"));
        Assertions.assertSame(SECOND, plan("first").getSingleExecutionPlan(noPathVariable(), params));
    }

    @Test
    public void defaultUsedWhenNoKeyIsSent()
    {
        Assertions.assertSame(FIRST, plan("first").getSingleExecutionPlan(noPathVariable(), Maps.mutable.empty()));
    }

    @Test
    public void defaultUsedWhenKeyIsEmpty()
    {
        Assertions.assertSame(FIRST, plan("first").getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", FastList.newListWith(""))));
        Assertions.assertSame(FIRST, plan("first").getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", FastList.newList())));
        Assertions.assertSame(FIRST, plan("first").getSingleExecutionPlan(name -> null, Maps.mutable.empty()));
    }

    @Test
    public void plainStringParameterIsAccepted()
    {
        Assertions.assertSame(SECOND, plan("first").getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", "second")));
    }

    @Test
    public void noDefaultKeepsExistingErrors()
    {
        RuntimeException missing = Assertions.assertThrows(RuntimeException.class, () -> plan(null).getSingleExecutionPlan(noPathVariable(), Maps.mutable.empty()));
        Assertions.assertTrue(missing.getMessage().startsWith("No key was passed to service pattern for execution."));
        RuntimeException unknown = Assertions.assertThrows(RuntimeException.class, () -> plan(null).getSingleExecutionPlan(name -> "other", Maps.mutable.empty()));
        Assertions.assertEquals("No plan exists for key: other. Available keys are : first, second.", unknown.getMessage());
    }

    @Test
    public void unknownKeyFailsEvenWithADefault()
    {
        RuntimeException fromParams = Assertions.assertThrows(RuntimeException.class, () -> plan("first").getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", FastList.newListWith("prd"))));
        Assertions.assertEquals("No plan exists for key: prd. Available keys are : first, second.", fromParams.getMessage());
        RuntimeException fromPath = Assertions.assertThrows(RuntimeException.class, () -> plan("first").getSingleExecutionPlan(name -> "prd", Maps.mutable.empty()));
        Assertions.assertEquals("No plan exists for key: prd. Available keys are : first, second.", fromPath.getMessage());
    }

    @Test
    public void emptyKeyWithoutADefaultIsLookedUpAsBefore()
    {
        RuntimeException empty = Assertions.assertThrows(RuntimeException.class, () -> plan(null).getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", FastList.newListWith(""))));
        Assertions.assertEquals("No plan exists for key: . Available keys are : first, second.", empty.getMessage());
    }

    @Test
    public void requestParameterIsUsedWhenThePathGroupHasNoValue()
    {
        Map<String, Object> params = Maps.mutable.with("executionKey", FastList.newListWith("second"));
        Assertions.assertSame(SECOND, plan("first").getSingleExecutionPlan(name -> null, params));
        Assertions.assertSame(SECOND, plan(null).getSingleExecutionPlan(name -> null, params));
    }

    @Test
    public void firstNonEmptyValueIsUsedWithADefault()
    {
        Assertions.assertSame(SECOND, plan("first").getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", FastList.newListWith("", "second"))));
    }

    @Test
    public void nullFirstValueWithoutADefaultIsAMissingKey()
    {
        RuntimeException missing = Assertions.assertThrows(RuntimeException.class, () -> plan(null).getSingleExecutionPlan(noPathVariable(), Maps.mutable.with("executionKey", Lists.mutable.with((Object) null))));
        Assertions.assertTrue(missing.getMessage().startsWith("No key was passed to service pattern for execution."));
        RuntimeException nullPath = Assertions.assertThrows(RuntimeException.class, () -> plan(null).getSingleExecutionPlan(name -> Lists.mutable.with(null, "second"), Maps.mutable.empty()));
        Assertions.assertEquals("No plan exists for key: null. Available keys are : first, second.", nullPath.getMessage());
    }

    @Test
    public void defaultKeyIsOmittedFromJsonWhenAbsent() throws Exception
    {
        ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);
        Assertions.assertFalse(mapper.readTree(mapper.writeValueAsString(plan(null))).has("defaultKey"));
        Assertions.assertEquals("first", mapper.readTree(mapper.writeValueAsString(plan("first"))).get("defaultKey").asText());
    }
}
