//  Copyright 2022 Goldman Sachs
//
//  Licensed under the Apache License, Version 2.0 (the "License");
//  you may not use this file except in compliance with the License.
//  You may obtain a copy of the License at
//
//       http://www.apache.org/licenses/LICENSE-2.0
//
//  Unless required by applicable law or agreed to in writing, software
//  distributed under the License is distributed on an "AS IS" BASIS,
//  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//  See the License for the specific language governing permissions and
//  limitations under the License.

package org.finos.legend.pure.code.core.relational;

import junit.framework.TestSuite;
import org.finos.legend.pure.m3.execution.test.PureTestBuilder;
import org.finos.legend.pure.m4.coreinstance.CoreInstance;
import org.finos.legend.pure.m4.coreinstance.SourceInformation;
import org.finos.legend.pure.runtime.java.compiled.testHelper.PureTestBuilderCompiled;
import org.finos.legend.pure.m3.execution.test.TestCollection;
import org.finos.legend.pure.m3.navigation.PackageableElement.PackageableElement;
import org.finos.legend.pure.runtime.java.compiled.execution.CompiledExecutionSupport;

import java.util.function.Predicate;

public class Test_Pure_Relational
{
    public static TestSuite suite()
    {
        return suite(PureTestBuilderCompiled.getClassLoaderExecutionSupport(), ci -> true);
    }

    static TestSuite suite(CompiledExecutionSupport executionSupport, Predicate<CoreInstance> include)
    {
        if (!executionSupport.getRuntimeOptions().isOptionSet("SqlAssertModeLog"))
        {
            executionSupport.getConsole().disable();
        }
        TestSuite suite = new TestSuite();
        //NOTE- we are not collecting parameterized test collection in meta::relational here
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::relational", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport()) && !isPlatformStoreRelationalDbTest(ci) && !isLegacySqlPostProcessingTest(ci)), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::alloy::objectReference", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::alloy::service::execution", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::lineage", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::graphFetch", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::router", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::alloy::connections", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::tds", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::executionPlan", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::mapping", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::pure::milestoning", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));
        suite.addTest(PureTestBuilderCompiled.buildSuite(TestCollection.collectTests("meta::protocols::pure", executionSupport.getProcessorSupport(), ci -> include.test(ci) && PureTestBuilder.satisfiesConditions(ci, executionSupport.getProcessorSupport())), executionSupport));

        return ExecutionEndPerTest.wrap(suite, executionSupport);
    }

    // Pure-native tests under platform_store_relational/tests/ call executeInDb and need
    // H2/DuckDB JDBC drivers at runtime. legend-pure's own runner has those drivers;
    // engine test runners that collect under meta::relational do not. The tests are
    // exercised by legend-pure-side TestPureDBFunction instead.
    // These tests pin the SQL of legacy SQL post-processing, so they only pass with that switch on: see Test_Pure_Relational_LegacySqlPostProcessing.
    private static boolean isLegacySqlPostProcessingTest(CoreInstance ci)
    {
        return PackageableElement.getUserPathForPackageableElement(ci).startsWith(Test_Pure_Relational_LegacySqlPostProcessing.LEGACY_TESTS_PACKAGE + "::");
    }

    private static boolean isPlatformStoreRelationalDbTest(CoreInstance ci)
    {
        SourceInformation sourceInformation = ci.getSourceInformation();
        if (sourceInformation == null)
        {
            return false;
        }
        String sourceId = sourceInformation.getSourceId();
        return sourceId != null && sourceId.startsWith("/platform_store_relational/tests/");
    }
}
