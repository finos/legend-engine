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

package org.finos.legend.engine.language.pure.dsl.service.execution;

import com.google.common.cache.CacheBuilder;
import net.javacrumbs.jsonunit.JsonAssert;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.factory.Maps;
import org.eclipse.collections.api.factory.Sets;
import org.finos.legend.engine.plan.execution.cache.ExecutionCache;
import org.finos.legend.engine.plan.execution.cache.ExecutionCacheBuilder;
import org.finos.legend.engine.plan.execution.cache.graphFetch.GraphFetchCacheKey;
import org.finos.legend.engine.plan.execution.cache.graphFetch.GraphFetchCrossAssociationKeys;
import org.finos.legend.engine.plan.execution.result.serialization.SerializationFormat;
import org.finos.legend.engine.protocol.pure.m3.multiplicity.Multiplicity;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.CompositeExecutionPlan;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.ExecutionPlan;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.SingleExecutionPlan;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class TestServiceRunnerWithDefaultKey
{
    private static final String M2M_MODEL = "/org/finos/legend/engine/pure/dsl/service/execution/test/simpleM2MService.pure";
    private static final String XSTORE_MODEL = "/org/finos/legend/engine/pure/dsl/service/execution/test/xStorePropertyAccessServices.pure";

    private static final SingleExecutionPlan FULL = TestServiceRunner.buildPlanForFetchFunction(M2M_MODEL, "test::function_String_1__String_1_");
    private static final SingleExecutionPlan FIRST = TestServiceRunner.buildPlanForFetchFunction(M2M_MODEL, "test::functionFirstName_String_1__String_1_");
    private static final SingleExecutionPlan LAKE = TestServiceRunner.buildPlanForFetchFunction(XSTORE_MODEL, "test::fetch2__String_1_");
    private static final SingleExecutionPlan LAKEHOUSE = TestServiceRunner.buildPlanForFetchFunction(XSTORE_MODEL, "test::fetch4__String_1_");

    private static final ServiceVariable EXECUTION_KEY = new ServiceVariable("executionKey", String.class, Multiplicity.ZERO_ONE);
    private static final ServiceVariable INPUT = new ServiceVariable("input", String.class, Multiplicity.PURE_ONE);

    private static final String INPUT_JSON = "{\"fullName\": \"Peter Smith\"}";
    private static final String FULL_RESULT = "{\"builder\":{\"_type\":\"json\"},\"values\":{\"firstName\":\"Peter\",\"lastName\":\"Smith\"}}";
    private static final String FIRST_RESULT = "{\"builder\":{\"_type\":\"json\"},\"values\":{\"firstName\":\"Peter\"}}";

    @Test
    public void testArgsWithoutTheKeyRunTheDefault()
    {
        JsonAssert.assertJsonEquals(FULL_RESULT, run(m2mRunner("full"), INPUT_JSON));
        JsonAssert.assertJsonEquals(FIRST_RESULT, run(m2mRunner("first"), INPUT_JSON));
    }

    @Test
    public void testArgsWithTheKeyRunThatKey()
    {
        ServiceRunner runner = m2mRunner("full");
        JsonAssert.assertJsonEquals(FIRST_RESULT, run(runner, "first", INPUT_JSON));
        JsonAssert.assertJsonEquals(FULL_RESULT, run(runner, "full", INPUT_JSON));
    }

    @Test
    public void testArgsWithANullKeyRunTheDefault()
    {
        JsonAssert.assertJsonEquals(FIRST_RESULT, run(m2mRunner("first"), null, INPUT_JSON));
    }

    @Test
    public void testOtherArgCountsStillFailWithADefault()
    {
        ServiceRunner runner = m2mRunner("full");
        assertArgCountError(2, 0, () -> run(runner));
        assertArgCountError(2, 3, () -> run(runner, "first", INPUT_JSON, "extra"));
    }

    @Test
    public void testCompositeWithoutDefaultStillRequiresTheKeyArg()
    {
        ServiceRunner runner = m2mRunner(null);
        assertArgCountError(2, 1, () -> run(runner, INPUT_JSON));
        JsonAssert.assertJsonEquals(FIRST_RESULT, run(runner, "first", INPUT_JSON));
    }

    @Test
    public void testSingleServiceStillRequiresItsOptionalTrailingArg()
    {
        ServiceRunner runner = new ServiceRunnerWithVariables(FULL, INPUT, new ServiceVariable("optional", String.class, Multiplicity.ZERO_ONE));
        assertArgCountError(2, 1, () -> run(runner, INPUT_JSON));
    }

    @Test
    public void testSingleServiceVariableNamedLikeAKeyIsStillRequired()
    {
        ServiceRunner runner = new ServiceRunnerWithVariables(FULL, EXECUTION_KEY, INPUT);
        assertArgCountError(2, 1, () -> run(runner, INPUT_JSON));
    }

    @Test
    public void testDefaultExecutionCrossKeysAreAlsoNamedAsForASingleExecution()
    {
        Map<String, GraphFetchCrossAssociationKeys> keys = crossKeysByName(xStoreRunner("lake"));
        Assertions.assertEquals(Sets.mutable.with("<lake, root.firm@test_Firm>", "<lakehouse, root.firm@test_Firm>", "<lakehouse, root.address@test_Address>", "<default, root.firm@test_Firm>"), keys.keySet());
        Assertions.assertSame(LAKE, keys.get("<default, root.firm@test_Firm>").getPlan());
    }

    @Test
    public void testCompositeWithoutDefaultHasNoSingleExecutionCrossKeyNames()
    {
        Assertions.assertEquals(Sets.mutable.with("<lake, root.firm@test_Firm>", "<lakehouse, root.firm@test_Firm>", "<lakehouse, root.address@test_Address>"), crossKeysByName(xStoreRunner(null)).keySet());
    }

    @Test
    public void testExecutionKeyNamedDefaultKeepsItsCrossKeyNames()
    {
        CompositeExecutionPlan plan = new CompositeExecutionPlan(Maps.mutable.with("lake", LAKE, "default", LAKEHOUSE), "executionKey", Lists.mutable.with("lake", "default"), "lake");
        Map<String, GraphFetchCrossAssociationKeys> keys = crossKeysByName(new ServiceRunnerWithVariables(plan, EXECUTION_KEY));
        Assertions.assertEquals(Sets.mutable.with("<lake, root.firm@test_Firm>", "<default, root.firm@test_Firm>", "<default, root.address@test_Address>"), keys.keySet());
        Assertions.assertSame(LAKEHOUSE, keys.get("<default, root.firm@test_Firm>").getPlan());
    }

    @Test
    public void testOneCacheMayServeTheDefaultAndItsKey()
    {
        Map<String, GraphFetchCrossAssociationKeys> keys = crossKeysByName(xStoreRunner("lake"));
        ExecutionCache<GraphFetchCacheKey, List<Object>> cache = newCache();

        Assertions.assertDoesNotThrow(() -> OperationalContext.newInstance().withGraphFetchCrossAssociationKeysCacheConfig(Maps.mutable.with(keys.get("<default, root.firm@test_Firm>"), cache, keys.get("<lake, root.firm@test_Firm>"), cache)));
        IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, () -> OperationalContext.newInstance().withGraphFetchCrossAssociationKeysCacheConfig(Maps.mutable.with(keys.get("<default, root.firm@test_Firm>"), cache, keys.get("<lakehouse, root.firm@test_Firm>"), cache)));
        Assertions.assertTrue(e.getMessage().startsWith("Cannot use shared cache for incompatible cross association keys"), e.getMessage());
    }

    @Test
    public void testCacheConfiguredUnderTheSingleExecutionNameServesTheDefault()
    {
        ServiceRunner runner = xStoreRunner("lake");
        ExecutionCache<GraphFetchCacheKey, List<Object>> firmCache = newCache();
        OperationalContext operationalContext = OperationalContext.newInstance().withGraphFetchCrossAssociationKeysCacheConfig(Maps.mutable.with(crossKeysByName(runner).get("<default, root.firm@test_Firm>"), firmCache));

        String result = runner.run(ServiceRunnerInput.newInstance().withOperationalContext(operationalContext).withSerializationFormat(SerializationFormat.PURE));

        JsonAssert.assertJsonEquals("[" +
                "{\"fullName\":\"P1\",\"firm\":{\"name\":\"F1\"}}," +
                "{\"fullName\":\"P2\",\"firm\":{\"name\":\"F2\"}}," +
                "{\"fullName\":\"P3\",\"firm\":null}," +
                "{\"fullName\":\"P4\",\"firm\":null}," +
                "{\"fullName\":\"P5\",\"firm\":{\"name\":\"F1\"}}" +
                "]", result);
        Assertions.assertEquals(5, firmCache.stats().requestCount());
        Assertions.assertEquals(2, firmCache.stats().hitCount());
    }

    private static ServiceRunner m2mRunner(String defaultKey)
    {
        CompositeExecutionPlan plan = new CompositeExecutionPlan(Maps.mutable.with("full", FULL, "first", FIRST), "executionKey", Lists.mutable.with("full", "first"), defaultKey);
        return new ServiceRunnerWithVariables(plan, EXECUTION_KEY, INPUT);
    }

    private static ServiceRunner xStoreRunner(String defaultKey)
    {
        CompositeExecutionPlan plan = new CompositeExecutionPlan(Maps.mutable.with("lake", LAKE, "lakehouse", LAKEHOUSE), "executionKey", Lists.mutable.with("lake", "lakehouse"), defaultKey);
        return new ServiceRunnerWithVariables(plan, EXECUTION_KEY);
    }

    private static String run(ServiceRunner runner, Object... args)
    {
        return runner.run(ServiceRunnerInput.newInstance().withArgs(Arrays.asList(args)));
    }

    private static void assertArgCountError(int expected, int passed, Executable executable)
    {
        IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, executable);
        Assertions.assertEquals("Unexpected number of parameters. Expected parameter size: " + expected + ", Passed parameter size: " + passed, e.getMessage());
    }

    private static Map<String, GraphFetchCrossAssociationKeys> crossKeysByName(ServiceRunner runner)
    {
        return runner.getGraphFetchCrossAssociationKeys().stream().collect(Collectors.toMap(GraphFetchCrossAssociationKeys::getName, Function.identity()));
    }

    private static ExecutionCache<GraphFetchCacheKey, List<Object>> newCache()
    {
        return ExecutionCacheBuilder.buildExecutionCacheFromGuavaCache(CacheBuilder.newBuilder().recordStats().build());
    }

    private static class ServiceRunnerWithVariables extends AbstractServicePlanExecutor
    {
        private final List<ServiceVariable> variables;

        ServiceRunnerWithVariables(ExecutionPlan plan, ServiceVariable... variables)
        {
            super("test::Service", plan, true);
            this.variables = Arrays.asList(variables);
        }

        @Override
        public List<ServiceVariable> getServiceVariables()
        {
            return this.variables;
        }
    }
}
