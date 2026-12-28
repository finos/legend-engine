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
import org.finos.legend.pure.runtime.java.compiled.extension.CompiledExtension;
import org.finos.legend.pure.runtime.java.compiled.generation.processors.natives.AbstractNativeFunctionGeneric;
import org.finos.legend.pure.runtime.java.compiled.generation.processors.natives.Native;

import java.util.List;

public class StringifierCompiledExtension implements CompiledExtension
{
    // NativeStringifier is compiled with the generated metamodel classes in legend-engine-xt-javaGeneration-pure, so it is named rather than referenced
    private static final String NATIVE_STRINGIFIER = "org.finos.legend.engine.external.language.java.stringifier.NativeStringifier";

    private static class ImplementationNative extends AbstractNativeFunctionGeneric
    {
        ImplementationNative()
        {
            super(NATIVE_STRINGIFIER + ".implementation", new Class[]{}, "stringifierImplementation__String_1_");
        }
    }

    private static class OfClassNative extends AbstractNativeFunctionGeneric
    {
        OfClassNative()
        {
            super(NATIVE_STRINGIFIER + ".ofClass",
                    new Object[]{
                            "org.finos.legend.pure.generated.Root_meta_external_language_java_serialization_Stringifier",
                            "org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Class",
                            "ExecutionSupport"},
                    false, true, true,
                    "ofClassNative_Stringifier_1__Class_1__String_1_");
        }
    }

    @Override
    public List<Native> getExtraNatives()
    {
        return Lists.fixedSize.with(new ImplementationNative(), new OfClassNative());
    }

    @Override
    public String getRelatedRepository()
    {
        return "core_external_language_java";
    }

    public static CompiledExtension extension()
    {
        return new StringifierCompiledExtension();
    }
}
