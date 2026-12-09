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


package org.finos.legend.pure.runtime.java.extension.external.variant.compiled.natives;

import org.finos.legend.pure.m3.tests.function.base.PureExpressionTest;
import org.finos.legend.pure.runtime.java.compiled.execution.FunctionExecutionCompiledBuilder;
import org.junit.BeforeClass;
import org.junit.Test;

public class TestToCompiled extends PureExpressionTest
{
    @BeforeClass
    public static void setUp()
    {
        setUpRuntime(new FunctionExecutionCompiledBuilder().build());
    }

    @Test
    public void testIntegerFromString()
    {
        assertIntegerFromString("5", "5");
        assertIntegerFromString("+5", "5");
        assertIntegerFromString("--5", "5");
        assertIntegerFromString("+-5", "-5");
        assertIntegerFromString("-007", "-7");
        assertIntegerFromString("9223372036854775807", "9223372036854775807");
    }

    @Test
    public void testIntegerFromInvalidString()
    {
        assertCannotConvertToInteger("1.25");
        assertCannotConvertToInteger("");
        assertCannotConvertToInteger("-");
        assertCannotConvertToInteger(" 5");
        assertCannotConvertToInteger("5 ");
        assertCannotConvertToInteger("\u0665");
    }

    @Test
    public void testIntegerFromStringBeyondLong()
    {
        // Compiled mode returns a Pure Integer as a long
        assertCannotConvertToInteger("9223372036854775808");
    }

    private void assertIntegerFromString(String json, String expected)
    {
        assertExpressionTrue(toInteger(json) + " == " + expected);
    }

    private void assertCannotConvertToInteger(String json)
    {
        assertExpressionRaisesPureException("Cannot convert JSON string \"" + json + "\" to Integer", toInteger(json));
    }

    private static String toInteger(String json)
    {
        return "toOne(meta::pure::functions::variant::convert::to(meta::pure::functions::variant::convert::fromJson('\"" + json + "\"'), @Integer))";
    }
}
