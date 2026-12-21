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

package org.finos.legend.engine.server.test.pureClient.stores;

import junit.framework.Test;
import junit.framework.TestSuite;
import org.eclipse.collections.api.factory.Maps;
import org.eclipse.collections.api.factory.Sets;
import org.eclipse.collections.api.map.MutableMap;
import org.eclipse.collections.api.set.ImmutableSet;
import org.finos.legend.engine.server.test.shared.PureWithEngineHelper;
import org.finos.legend.pure.m3.navigation.M3Properties;
import org.finos.legend.pure.m3.navigation.PackageableElement.PackageableElement;
import org.finos.legend.pure.m3.serialization.runtime.RuntimeOptions;
import org.finos.legend.pure.m4.coreinstance.CoreInstance;
import org.finos.legend.pure.runtime.java.compiled.compiler.JavaCompilerState;
import org.finos.legend.pure.runtime.java.compiled.execution.CompiledExecutionSupport;
import org.finos.legend.pure.runtime.java.compiled.execution.ConsoleCompiled;
import org.finos.legend.pure.runtime.java.compiled.extension.CompiledExtensionLoader;

import static org.finos.legend.engine.server.test.shared.PureTestHelper.wrapSuite;
import static org.finos.legend.engine.test.shared.framework.PureTestHelperFramework.getClassLoaderExecutionSupport;

/**
 * The tests of {@link Test_Relational_UsingPureClientTestSuite} with the SQL optimizer forced on for every query (ForceSqlOptimization),
 * where by default it runs only when a query or connection enables it. Their SQL assertions are skipped, since they pin the SQL the
 * default produces: the tests check that the optimized SQL runs and returns the same data.
 */
public class Test_Relational_SqlOptimizerEnabled_UsingPureClientTestSuite extends TestSuite
{
    private static final ImmutableSet<String> OPTIONS = Sets.immutable.with("ForceSqlOptimization", "SqlAssertModeSkip");
    private static boolean clientVersionSetHere;
    private static final MutableMap<String, String> SERVER_OPTIONS_BEFORE = Maps.mutable.empty();

    // They compare whole plans, legacy SQL included, with assertEquals, which the SQL assertion mode does not reach.
    private static final ImmutableSet<String> PINS_LEGACY_SQL_IN_PLAN_TEXT = Sets.immutable.with(
            "meta::relational::testDataGeneration::tests::alloy::testAlloyTestDatGenWithQuotedColumnsForViews",
            "meta::relational::tests::mapping::relation::graphFetch::plan::testRelationFunctionGraphFetchPlanCrossDatabaseChild",
            "meta::relational::tests::mapping::relation::graphFetch::plan::testRelationFunctionGraphFetchPlanNestedRelationFunctionChild",
            "meta::relational::tests::mapping::relation::graphFetch::plan::testRelationFunctionGraphFetchPlanRootPrimitivesOnly",
            "meta::relational::tests::mapping::union::testEnumFilterWithUnionMappingPlanGeneration",
            "meta::relational::tests::query::take::testFilterLimitInSequenceForTableAccessor",
            "meta::relational::tests::query::take::testLimitFilterInSequenceForTableAccessor");

    public static Test suite() throws Exception
    {
        return wrapSuite(
                () ->
                {
                    clientVersionSetHere = PureWithEngineHelper.initClientVersionIfNotAlreadySet("vX_X_X");
                    return setServerOptions(true);
                },
                () -> Test_Relational_UsingPureClientTestSuite.relationalTests(withOptions(getClassLoaderExecutionSupport()), ci -> !pinsLegacySqlInPlanText(ci)),
                () -> (!clientVersionSetHere || PureWithEngineHelper.cleanUp()) && setServerOptions(false)
        );
    }

    private static boolean pinsLegacySqlInPlanText(CoreInstance test)
    {
        CoreInstance functionName = test.getValueForMetaPropertyToOne(M3Properties.functionName);
        return functionName != null && PINS_LEGACY_SQL_IN_PLAN_TEXT.contains(PackageableElement.getUserPathForPackageableElement(test.getValueForMetaPropertyToOne(M3Properties._package)) + "::" + functionName.getName());
    }

    // The engine server runs in this JVM and reads the Pure options from system properties each time it compiles a model, which it
    // does for each test's request. They are set for this suite only, so that the suites after it run with the options they had before.
    private static boolean setServerOptions(boolean set)
    {
        OPTIONS.forEach(option ->
        {
            String property = RuntimeOptions.DEFAULT_OPTION_PREFIX + option;
            if (set)
            {
                SERVER_OPTIONS_BEFORE.put(property, System.setProperty(property, "true"));
            }
            else
            {
                String before = SERVER_OPTIONS_BEFORE.remove(property);
                if (before == null)
                {
                    System.clearProperty(property);
                }
                else
                {
                    System.setProperty(property, before);
                }
            }
        });
        return true;
    }

    // The test code reads options fixed per execution support, so it gets one of its own rather than the shared one.
    private static CompiledExecutionSupport withOptions(CompiledExecutionSupport executionSupport)
    {
        RuntimeOptions options = executionSupport.getRuntimeOptions();
        ConsoleCompiled console = new ConsoleCompiled();
        console.disable();
        return new CompiledExecutionSupport(
                new JavaCompilerState(null, executionSupport.getClassLoader()),
                executionSupport.getProcessorSupport(),
                null,
                executionSupport.getCodeStorage(),
                null,
                null,
                console,
                null,
                null,
                null,
                Sets.mutable.empty(),
                CompiledExtensionLoader.extensions(),
                name -> OPTIONS.contains(name) || options.isOptionSet(name));
    }
}
