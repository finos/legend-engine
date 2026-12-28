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

package org.finos.legend.engine.external.language.java.stringifier.compiled;

import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.list.MutableList;
import org.finos.legend.pure.runtime.java.compiled.extension.CompiledExtension;
import org.finos.legend.pure.runtime.java.compiled.extension.CompiledExtensionLoader;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestStringifierCompiledExtension
{
    @Test
    public void testLoadedByServiceLoader()
    {
        Assertions.assertTrue(CompiledExtensionLoader.extensions().anySatisfy(e -> e instanceof StringifierCompiledExtension));
    }

    @Test
    public void testRelatedRepository()
    {
        Assertions.assertEquals("core_external_language_java", StringifierCompiledExtension.extension().getRelatedRepository());
    }

    @Test
    public void testNativeSignatures()
    {
        CompiledExtension extension = StringifierCompiledExtension.extension();
        MutableList<String> signatures = Lists.mutable.empty();
        extension.getExtraNatives().forEach(n -> n.signatures().forEach(signatures::add));
        Assertions.assertEquals(
                Lists.mutable.with("ofClassNative_Stringifier_1__Class_1__String_1_", "stringifierImplementation__String_1_"),
                signatures.sortThis());
    }
}
