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

package org.finos.legend.engine.pure.code.core;

import junit.extensions.TestSetup;
import junit.framework.Test;

public class Test_Shadow_JavaGeneration
{
    private static final String IMPLEMENTATION_PROPERTY = "legend.java.stringifier";

    public static Test suite()
    {
        return new TestSetup(Test_Pure_JavaGeneration.suite())
        {
            private String previous;

            @Override
            protected void setUp()
            {
                this.previous = System.setProperty(IMPLEMENTATION_PROPERTY, "SHADOW");
            }

            @Override
            protected void tearDown()
            {
                if (this.previous == null)
                {
                    System.clearProperty(IMPLEMENTATION_PROPERTY);
                }
                else
                {
                    System.setProperty(IMPLEMENTATION_PROPERTY, this.previous);
                }
            }
        };
    }
}
