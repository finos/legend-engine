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

package org.finos.legend.engine.language.pure.relational.api.relationMapping.test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.IOUtils;
import org.finos.legend.engine.language.pure.compiler.Compiler;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.HelperValueSpecificationBuilder;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParser;
import org.finos.legend.engine.language.pure.modelManager.ModelManager;
import org.finos.legend.engine.language.pure.relational.api.relationMapping.RelationalToRelationMappingApi;
import org.finos.legend.engine.language.pure.relational.api.relationMapping.RelationalToRelationMappingInput;
import org.finos.legend.engine.language.pure.relational.api.relationMapping.RelationalToRelationMappingResult;
import org.finos.legend.engine.plan.execution.PlanExecutor;
import org.finos.legend.engine.plan.execution.result.Result;
import org.finos.legend.engine.plan.execution.stores.relational.result.RelationalResult;
import org.finos.legend.engine.plan.execution.stores.relational.serialization.RelationalResultToJsonDefaultSerializer;
import org.finos.legend.engine.plan.generation.PlanGenerator;
import org.finos.legend.engine.plan.generation.transformers.LegendPlanTransformers;
import org.finos.legend.engine.plan.platform.PlanPlatform;
import org.finos.legend.engine.protocol.pure.m3.function.LambdaFunction;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.SingleExecutionPlan;
import org.finos.legend.engine.shared.core.ObjectMapperFactory;
import org.finos.legend.engine.shared.core.deployment.DeploymentMode;
import org.finos.legend.pure.generated.core_relational_relational_tests_transform_toRelationMapping_r2rSetup;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.finos.legend.pure.generated.core_relational_java_platform_binding_legendJavaPlatformBinding_relationalLegendJavaPlatformBindingExtension.Root_meta_relational_executionPlan_platformBinding_legendJava_relationalExtensionsWithLegendJavaPlatformBinding__Extension_MANY_;

public class TestRelationalToRelationMappingResults
{
    private static final String PACKAGE = "meta::relational::tests::transform::toRelationMapping";
    private static final String RESOURCES = "core_relational/relational/tests/transform/toRelationMapping/";
    private static final ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.getNewStandardObjectMapperWithPureProtocolExtensionSupports();
    private static final ModelManager MODEL_MANAGER = new ModelManager(DeploymentMode.TEST);
    private static final RelationalToRelationMappingApi API = new RelationalToRelationMappingApi(MODEL_MANAGER);
    private static final PlanExecutor PLAN_EXECUTOR = PlanExecutor.newPlanExecutorWithAvailableStoreExecutors();

    private static final Map<String, Compiled> COMPILED = new HashMap<>();
    private static PureModelContextData classicModel;
    private static List<String> setupStatements;

    private static final class Compiled
    {
        private final PureModel pureModel;
        private final String classicRuntime;
        private final String convertedRuntime;

        private Compiled(PureModel pureModel, String classicRuntime, String convertedRuntime)
        {
            this.pureModel = pureModel;
            this.classicRuntime = classicRuntime;
            this.convertedRuntime = convertedRuntime;
        }
    }

    @TestFactory
    public Stream<DynamicTest> convertedMappingsGiveTheClassicResults() throws IOException
    {
        JsonNode queries = OBJECT_MAPPER.readTree(readResource("r2rComparisonQueries.json"));
        List<DynamicTest> tests = new ArrayList<>();
        for (JsonNode query : queries)
        {
            String name = query.get("name").asText();
            String mapping = query.get("mapping").asText();
            String text = query.get("query").asText();
            String expectedRows = query.has("expectedRows") ? query.get("expectedRows").toString() : null;
            tests.add(DynamicTest.dynamicTest(name, () ->
            {
                Compiled compiled = compiled(mapping);
                String converted = execute(compiled, mapping + convertedSuffix(mapping), compiled.convertedRuntime, text);
                if (expectedRows == null)
                {
                    String classic = execute(compiled, mapping, compiled.classicRuntime, text);
                    Assertions.assertEquals(classic, converted);
                }
                else
                {
                    Assertions.assertTrue(converted.endsWith("\"rows\":" + expectedRows + "}"), converted);
                }
                Assertions.assertFalse(converted.contains("\"rows\":[]"), "The query reads no row, so it proves nothing");
            }));
        }
        return tests.stream();
    }

    private static String convertedSuffix(String mapping)
    {
        return "DynaFunctionsMapping".equals(mapping) ? "Lenient" : "Relation";
    }

    private static synchronized Compiled compiled(String mapping)
    {
        return COMPILED.computeIfAbsent(mapping, TestRelationalToRelationMappingResults::compile);
    }

    private static Compiled compile(String mapping)
    {
        boolean lenient = "DynaFunctionsMapping".equals(mapping);
        RelationalToRelationMappingInput input = new RelationalToRelationMappingInput();
        input.model = classicModel();
        input.mapping = PACKAGE + "::" + mapping;
        input.mode = lenient ? RelationalToRelationMappingInput.Mode.LENIENT : RelationalToRelationMappingInput.Mode.STRICT;
        input.mappingPath = PACKAGE + "::" + mapping + convertedSuffix(mapping);
        input.functionPackage = PACKAGE + "::" + mapping + (lenient ? "LenientFunctions" : "Functions");
        RelationalToRelationMappingResult result = (RelationalToRelationMappingResult) API.transformRelationalToRelationMapping(input, null).getEntity();
        Assertions.assertTrue(result.unconvertedSetIds.isEmpty());

        String classicRuntime = PACKAGE + "::" + mapping + "ClassicRuntime";
        String convertedRuntime = PACKAGE + "::" + mapping + "ConvertedRuntime";
        PureModelContextData runtimes = PureGrammarParser.newInstance().parseModel(runtime(classicRuntime, PACKAGE + "::" + mapping) + runtime(convertedRuntime, input.mappingPath));
        PureModelContextData model = PureModelContextData.newBuilder()
                .withPureModelContextData(classicModel())
                .withPureModelContextData(copy(result.elements))
                .withPureModelContextData(runtimes)
                .withSectionIndexesMerged()
                .build();
        return new Compiled(Compiler.compile(model, null, "anonymous"), classicRuntime, convertedRuntime);
    }

    private static String runtime(String path, String mapping)
    {
        return "###Runtime\n" +
                "Runtime " + path + "\n" +
                "{\n" +
                "  mappings: [" + mapping + "];\n" +
                "  connections:\n" +
                "  [\n" +
                "    " + PACKAGE + "::R2RDB:\n" +
                "    [\n" +
                "      c1: #{ RelationalDatabaseConnection { type: H2; specification: LocalH2 { testDataSetupSqls: [" + setupStatements().stream().map(TestRelationalToRelationMappingResults::quoted).collect(Collectors.joining(", ")) + "]; }; auth: DefaultH2; } }#\n" +
                "    ]\n" +
                "  ];\n" +
                "}\n";
    }

    private static String quoted(String sql)
    {
        return "'" + sql.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    private static String execute(Compiled compiled, String mapping, String runtime, String query)
    {
        PureModel pureModel = compiled.pureModel;
        LambdaFunction lambda = PureGrammarParser.newInstance().parseLambda(query, "", 0, 0, false);
        SingleExecutionPlan plan = PlanGenerator.generateExecutionPlan(
                HelperValueSpecificationBuilder.buildLambda(lambda.body, lambda.parameters, pureModel.getContext()),
                pureModel.getMapping(mapping.contains("::") ? mapping : PACKAGE + "::" + mapping),
                pureModel.getRuntime(runtime),
                null,
                pureModel,
                "vX_X_X",
                PlanPlatform.JAVA,
                null,
                Root_meta_relational_executionPlan_platformBinding_legendJava_relationalExtensionsWithLegendJavaPlatformBinding__Extension_MANY_(pureModel.getExecutionSupport()),
                LegendPlanTransformers.transformers
        );
        Result result = PLAN_EXECUTOR.execute(plan, Collections.emptyMap(), null);
        RelationalResult relational = (RelationalResult) result;
        return sorted(relational.flush(new RelationalResultToJsonDefaultSerializer(relational)));
    }

    private static String sorted(String json)
    {
        try
        {
            JsonNode result = OBJECT_MAPPER.readTree(json).get("result");
            List<String> rows = new ArrayList<>();
            result.get("rows").forEach(row -> rows.add(row.get("values").toString()));
            Collections.sort(rows);
            return "{\"columns\":" + result.get("columns") + ",\"rows\":[" + String.join(",", rows) + "]}";
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static PureModelContextData copy(PureModelContextData elements)
    {
        try
        {
            return OBJECT_MAPPER.readValue(OBJECT_MAPPER.writeValueAsString(elements), PureModelContextData.class);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static synchronized PureModelContextData classicModel()
    {
        if (classicModel == null)
        {
            classicModel = PureGrammarParser.newInstance().parseModel(readResource(RESOURCES + "r2rModel.pure") + "\n\n" + readResource(RESOURCES + "r2rClassicMappings.pure"));
        }
        return classicModel;
    }

    private static synchronized List<String> setupStatements()
    {
        if (setupStatements == null)
        {
            PureModel pureModel = new PureModel(PureModelContextData.newBuilder().build(), "anonymous", DeploymentMode.TEST);
            setupStatements = new ArrayList<>(core_relational_relational_tests_transform_toRelationMapping_r2rSetup.Root_meta_relational_tests_transform_toRelationMapping_r2rSetupStatements__String_MANY_(pureModel.getExecutionSupport()).toList());
        }
        return setupStatements;
    }

    private static String readResource(String path)
    {
        try
        {
            return IOUtils.toString(Objects.requireNonNull(TestRelationalToRelationMappingResults.class.getClassLoader().getResource(path)), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}
