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

package org.finos.legend.pure.code.core.relational;

import junit.framework.TestSuite;
import org.eclipse.collections.api.factory.Sets;
import org.eclipse.collections.api.set.ImmutableSet;
import org.finos.legend.pure.m3.navigation.M3Properties;
import org.finos.legend.pure.m3.navigation.PackageableElement.PackageableElement;
import org.finos.legend.pure.m3.serialization.runtime.RuntimeOptions;
import org.finos.legend.pure.runtime.java.compiled.compiler.JavaCompilerState;
import org.finos.legend.pure.runtime.java.compiled.execution.CompiledExecutionSupport;
import org.finos.legend.pure.runtime.java.compiled.execution.ConsoleCompiled;
import org.finos.legend.pure.runtime.java.compiled.extension.CompiledExtensionLoader;
import org.finos.legend.pure.m4.coreinstance.CoreInstance;
import org.finos.legend.pure.runtime.java.compiled.testHelper.PureTestBuilderCompiled;

/**
 * The tests of {@link Test_Pure_Relational} with the SQL optimizer forced on for every query. Their SQL assertions are skipped, since
 * they pin the SQL the default (legacy) SQL post-processing produces: the tests check that the optimized SQL runs and returns the same data.
 */
public class Test_Pure_Relational_SqlOptimizerForced
{
    private static final ImmutableSet<String> OPTIONS = Sets.immutable.with("ForceSqlOptimization", "SqlAssertModeSkip");

    // They compare whole plans, legacy SQL included, with assertEquals, which the SQL assertion mode does not reach.
    private static final ImmutableSet<String> PINS_LEGACY_SQL_IN_PLAN_TEXT = Sets.immutable.with(
            "meta::pure::executionPlan::tests::testTwoMappingsOneRuntime",
            "meta::pure::executionPlan::tests::testTwoMappingsOneRuntimeWithoutExternalMapping",
            "meta::relational::testDataGeneration::tests::alloy::testAlloyTestDatGenWithQuotedColumnsForViews",
            "meta::relational::tests::mapping::relation::graphFetch::plan::testRelationFunctionGraphFetchPlanCrossDatabaseChild",
            "meta::relational::tests::mapping::relation::graphFetch::plan::testRelationFunctionGraphFetchPlanNestedRelationFunctionChild",
            "meta::relational::tests::mapping::relation::graphFetch::plan::testRelationFunctionGraphFetchPlanRootPrimitivesOnly",
            "meta::relational::tests::mapping::union::testEnumFilterWithUnionMappingPlanGeneration",
            "meta::relational::tests::query::take::testFilterLimitInSequenceForTableAccessor",
            "meta::relational::tests::query::take::testLimitFilterInSequenceForTableAccessor");

    public static TestSuite suite()
    {
        return Test_Pure_Relational.suite(withOptions(PureTestBuilderCompiled.getClassLoaderExecutionSupport()), ci -> !pinsLegacySqlInPlanText(ci));
    }

    private static boolean pinsLegacySqlInPlanText(CoreInstance test)
    {
        CoreInstance functionName = test.getValueForMetaPropertyToOne(M3Properties.functionName);
        return functionName != null && PINS_LEGACY_SQL_IN_PLAN_TEXT.contains(PackageableElement.getUserPathForPackageableElement(test.getValueForMetaPropertyToOne(M3Properties._package)) + "::" + functionName.getName());
    }

    private static CompiledExecutionSupport withOptions(CompiledExecutionSupport executionSupport)
    {
        RuntimeOptions options = executionSupport.getRuntimeOptions();
        return new CompiledExecutionSupport(
                new JavaCompilerState(null, executionSupport.getClassLoader()),
                executionSupport.getProcessorSupport(),
                null,
                executionSupport.getCodeStorage(),
                null,
                null,
                new ConsoleCompiled(),
                null,
                null,
                null,
                Sets.mutable.empty(),
                CompiledExtensionLoader.extensions(),
                name -> OPTIONS.contains(name) || options.isOptionSet(name));
    }
}
