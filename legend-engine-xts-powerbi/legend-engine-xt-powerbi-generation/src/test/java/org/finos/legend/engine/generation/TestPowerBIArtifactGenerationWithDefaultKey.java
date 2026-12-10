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

package org.finos.legend.engine.generation;

import org.eclipse.collections.api.factory.Lists;
import org.finos.legend.engine.language.pure.compiler.Compiler;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParser;
import org.finos.legend.engine.protocol.pure.PureClientVersions;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.KeyedExecutionParameter;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureMultiExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureSingleExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Service;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.finos.legend.pure.m4.exception.PureException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.stream.Collectors;

public class TestPowerBIArtifactGenerationWithDefaultKey
{
    private static final String MODEL = "models/powerbi-artifact-generation-dataspaces.pure";
    private static final String DATA_SPACE = "spaces::dataspaceWithValidExecutables";
    private static final String SERVICE = "services::customerService";

    @Test
    public void testServiceConvertedToADefaultKeyMultiGeneratesTheSameArtifacts() throws Exception
    {
        Assertions.assertEquals(generateArtifacts(parseModel()), generateArtifacts(convertToMulti(parseModel(), "lake")));
    }

    @Test
    public void testServiceConvertedToAMultiWithoutDefaultKeyIsStillRejected() throws Exception
    {
        PureModelContextData converted = convertToMulti(parseModel(), null);
        PureException e = Assertions.assertThrows(PureException.class, () -> generateArtifacts(converted));
        Assertions.assertEquals("Only single execution services are supported for Power BI artifact generation. Service with pattern \"/customers\" is not a single execution service.", e.getInfo());
    }

    private static PureModelContextData parseModel() throws Exception
    {
        try (Scanner scanner = new Scanner(Objects.requireNonNull(TestPowerBIArtifactGenerationWithDefaultKey.class.getClassLoader().getResourceAsStream(MODEL)), StandardCharsets.UTF_8.name()))
        {
            return PureGrammarParser.newInstance().parseModel(scanner.useDelimiter("\\A").next().replace("\r", ""), false);
        }
    }

    private static PureModelContextData convertToMulti(PureModelContextData pureModelContextData, String defaultKey)
    {
        Service service = pureModelContextData.getElementsOfType(Service.class).stream().filter(s -> s.getPath().equals(SERVICE)).findFirst().orElseThrow(() -> new AssertionError(SERVICE));
        PureSingleExecution single = (PureSingleExecution) service.execution;
        PureMultiExecution multi = new PureMultiExecution();
        multi.func = single.func;
        multi.executionKey = "env";
        multi.defaultKey = defaultKey;
        multi.executionParameters = Lists.mutable.empty();
        for (String key : Lists.mutable.with("lakehouse", "lake"))
        {
            KeyedExecutionParameter parameter = new KeyedExecutionParameter();
            parameter.key = key;
            parameter.mapping = single.mapping;
            parameter.runtime = single.runtime;
            multi.executionParameters.add(parameter);
        }
        service.execution = multi;
        return pureModelContextData;
    }

    private static Map<String, String> generateArtifacts(PureModelContextData pureModelContextData)
    {
        PureModel pureModel = Compiler.compile(pureModelContextData, null, Identity.getAnonymousIdentity().getName());
        PowerBIArtifactGenerationExtension extension = new PowerBIArtifactGenerationExtension();
        return extension.generate(pureModel.getPackageableElement(DATA_SPACE), pureModel, pureModelContextData, PureClientVersions.production).stream()
                .filter(a -> !a.path.endsWith("/.platform"))
                .collect(Collectors.toMap(a -> a.path, a -> a.content));
    }
}
