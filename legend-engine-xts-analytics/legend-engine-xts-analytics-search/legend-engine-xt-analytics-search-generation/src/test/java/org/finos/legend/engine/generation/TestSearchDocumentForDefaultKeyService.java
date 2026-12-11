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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.javacrumbs.jsonunit.JsonAssert;
import org.finos.legend.engine.language.pure.compiler.Compiler;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.language.pure.dsl.generation.extension.Artifact;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParser;
import org.finos.legend.engine.protocol.pure.PureClientVersions;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.shared.core.deployment.DeploymentMode;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

public class TestSearchDocumentForDefaultKeyService
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static PureModelContextData pureModelContextData;
    private static PureModel pureModel;

    @BeforeAll
    public static void compileModel() throws Exception
    {
        try (Scanner scanner = new Scanner(Objects.requireNonNull(TestSearchDocumentForDefaultKeyService.class.getClassLoader().getResourceAsStream("models/DefaultKeyServiceModel.pure")), StandardCharsets.UTF_8.name()))
        {
            pureModelContextData = PureGrammarParser.newInstance().parseModel(scanner.useDelimiter("\\A").next());
        }
        pureModel = Compiler.compile(pureModelContextData, DeploymentMode.TEST, Identity.getAnonymousIdentity().getName());
    }

    @Test
    public void testDefaultKeyServiceYieldsADocumentWithAnExecutionPerKey() throws Exception
    {
        JsonNode single = generateDocument("model::SingleService");
        JsonNode defaultKey = generateDocument("model::DefaultKeyService");

        Assertions.assertEquals("Service", defaultKey.get("type").asText());
        Assertions.assertEquals("model::DefaultKeyService", defaultKey.get("id").asText());
        Assertions.assertEquals(2, defaultKey.get("executions").size());
        JsonAssert.assertJsonEquals(single.get("executions").get(0), defaultKey.get("executions").get(0));
        JsonAssert.assertJsonEquals(single.get("executions").get(0), defaultKey.get("executions").get(1));
    }

    @Test
    public void testMultiServiceWithoutDefaultKeyKeepsYieldingNoDocument()
    {
        SearchDocumentArtifactGenerationExtension extension = new SearchDocumentArtifactGenerationExtension();
        Assertions.assertEquals(0, extension.generate(pureModel.getPackageableElement("model::MultiService"), pureModel, pureModelContextData, PureClientVersions.production).size());
    }

    private static JsonNode generateDocument(String servicePath) throws Exception
    {
        SearchDocumentArtifactGenerationExtension extension = new SearchDocumentArtifactGenerationExtension();
        List<Artifact> outputs = extension.generate(pureModel.getPackageableElement(servicePath), pureModel, pureModelContextData, PureClientVersions.production);
        Assertions.assertEquals(1, outputs.size(), servicePath);
        return OBJECT_MAPPER.readTree(outputs.get(0).content);
    }
}
