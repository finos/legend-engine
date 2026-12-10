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
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;

public class TestDataSpaceAnalyticsWithDefaultKeyService
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Map<String, JsonNode> EXECUTABLES = new HashMap<>();

    @BeforeAll
    public static void analyzeDataSpace() throws Exception
    {
        String model;
        try (Scanner scanner = new Scanner(Objects.requireNonNull(TestDataSpaceAnalyticsWithDefaultKeyService.class.getClassLoader().getResourceAsStream("models/dataSpaceWithDefaultKeyService.pure")), StandardCharsets.UTF_8.name()))
        {
            model = scanner.useDelimiter("\\A").next();
        }
        PureModelContextData pureModelContextData = PureGrammarParser.newInstance().parseModel(model, false);
        PureModel pureModel = Compiler.compile(pureModelContextData, DeploymentMode.TEST, Identity.getAnonymousIdentity().getName());
        List<Artifact> outputs = new DataSpaceAnalyticsArtifactGenerationExtension().generate(pureModel.getPackageableElement("domain::COVIDDataspace"), pureModel, pureModelContextData, PureClientVersions.production);
        Artifact analytics = outputs.stream().filter(a -> "AnalyticsResult.json".equals(a.path)).findFirst().orElseThrow(() -> new AssertionError("No AnalyticsResult.json"));
        OBJECT_MAPPER.readTree(analytics.content).get("executables").forEach(e -> EXECUTABLES.put(e.get("executable").asText(), e));
    }

    @Test
    public void testDefaultKeyServiceIsDescribedAsTheSingleServiceItReplaced()
    {
        JsonAssert.assertJsonEquals(withoutIdentity(EXECUTABLES.get("service::CovidDataSingle")), withoutIdentity(EXECUTABLES.get("service::CovidDataConverted")));
    }

    @Test
    public void testDefaultKeyServiceInfoComesFromTheDefaultExecution()
    {
        JsonNode info = EXECUTABLES.get("service::CovidDataConverted").get("info");
        Assertions.assertEquals("service", info.get("_type").asText());
        Assertions.assertEquals("/covid/converted", info.get("pattern").asText());
        Assertions.assertEquals("mapping::CovidDataMapping", info.get("mapping").asText());
        Assertions.assertEquals("runtime::H2Runtime", info.get("runtime").asText());
        Assertions.assertEquals("INTEGER", EXECUTABLES.get("service::CovidDataConverted").get("result").get("columns").get(0).get("relationalType").asText());
    }

    @Test
    public void testMultiServiceWithoutDefaultKeyKeepsItsAnalytics()
    {
        JsonNode multi = EXECUTABLES.get("service::CovidDataMulti");
        Assertions.assertFalse(multi.has("info"));
        Assertions.assertEquals("VARCHAR(200)", multi.get("result").get("columns").get(0).get("relationalType").asText());
    }

    private static JsonNode withoutIdentity(JsonNode executable)
    {
        ObjectNode copy = executable.deepCopy();
        copy.remove("executable");
        copy.remove("title");
        ((ObjectNode) copy.get("info")).remove("pattern");
        return copy;
    }
}
