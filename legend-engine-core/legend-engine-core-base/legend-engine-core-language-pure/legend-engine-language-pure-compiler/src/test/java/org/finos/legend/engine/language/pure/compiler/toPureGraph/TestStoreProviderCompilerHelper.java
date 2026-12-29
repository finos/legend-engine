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

package org.finos.legend.engine.language.pure.compiler.toPureGraph;

import org.finos.legend.engine.language.pure.compiler.test.fromGrammar.EmbeddedPureCompilerExtension;
import org.finos.legend.engine.shared.core.operational.errorManagement.EngineException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestStoreProviderCompilerHelper
{
    @Test
    public void testStoreLookupDoesNotRebuildExtensions()
    {
        CompileContext context = PureModel.getCorePureModel().getContext();
        int buildsBefore = EmbeddedPureCompilerExtension.BUILD_COUNT.get();

        EngineException e = Assertions.assertThrows(EngineException.class, () -> HelperRuntimeBuilder.getStore("test::MissingStore", null, context));

        Assertions.assertTrue(e.getMessage().contains("test::MissingStore"), e.getMessage());
        Assertions.assertEquals(buildsBefore, EmbeddedPureCompilerExtension.BUILD_COUNT.get());
    }
}
