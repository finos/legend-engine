//  Copyright 2026 Goldman Sachs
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

import junit.extensions.TestDecorator;
import junit.framework.Test;
import junit.framework.TestResult;
import junit.framework.TestSuite;
import org.finos.legend.pure.m3.execution.test.PureTestBuilder.PureTestCase;
import org.finos.legend.pure.m3.execution.test.TestTools;
import org.finos.legend.pure.runtime.java.compiled.execution.CompiledExecutionSupport;

import java.util.Collections;

/**
 * Ends the Pure execution after every test, as FunctionExecutionCompiled does after every top-level execution: the execution-end
 * listeners then drop the test's temporary tables and close its unread result sets. Without it they outlive the test, and a later
 * test creating a temporary table of the same name fails. Package hooks are left alone, so what a BeforePackage sets up stays
 * for the package's tests. Relies on the tests of a suite running one at a time, as they share one execution support.
 */
final class ExecutionEndPerTest
{
    private ExecutionEndPerTest()
    {
    }

    static TestSuite wrap(TestSuite suite, CompiledExecutionSupport executionSupport)
    {
        TestSuite wrapped = new TestSuite(suite.getName());
        for (Test test : Collections.list(suite.tests()))
        {
            wrapped.addTest(wrap(test, executionSupport));
        }
        return wrapped;
    }

    private static Test wrap(Test test, CompiledExecutionSupport executionSupport)
    {
        if (test instanceof TestSuite)
        {
            return wrap((TestSuite) test, executionSupport);
        }
        if (test instanceof PureTestCase && !isPackageHook((PureTestCase) test, executionSupport))
        {
            return new EndingExecution((PureTestCase) test, executionSupport);
        }
        return test;
    }

    private static boolean isPackageHook(PureTestCase test, CompiledExecutionSupport executionSupport)
    {
        return TestTools.hasBeforePackageStereotype(test.getCoreInstance(), executionSupport.getProcessorSupport())
                || TestTools.hasAfterPackageStereotype(test.getCoreInstance(), executionSupport.getProcessorSupport());
    }

    // A decorator, so reports still name the Pure test; an error from ending the execution is reported against that test.
    private static class EndingExecution extends TestDecorator
    {
        private final PureTestCase test;
        private final CompiledExecutionSupport executionSupport;

        EndingExecution(PureTestCase test, CompiledExecutionSupport executionSupport)
        {
            super(test);
            this.test = test;
            this.executionSupport = executionSupport;
        }

        @Override
        public void run(TestResult result)
        {
            result.startTest(this.test);
            result.runProtected(this.test, this::runAndEndExecution);
            result.endTest(this.test);
        }

        private void runAndEndExecution() throws Throwable
        {
            try
            {
                this.test.runBare();
            }
            catch (Throwable thrown)
            {
                try
                {
                    this.executionSupport.executionEnd(thrown instanceof Exception ? (Exception) thrown : new RuntimeException(thrown));
                }
                catch (Exception endFailure)
                {
                    thrown.addSuppressed(endFailure);
                }
                throw thrown;
            }
            this.executionSupport.executionEnd(null);
        }
    }
}
