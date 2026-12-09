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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.Response;
import net.javacrumbs.jsonunit.JsonAssert;
import org.apache.commons.io.IOUtils;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParser;
import org.finos.legend.engine.language.pure.modelManager.ModelManager;
import org.finos.legend.engine.language.pure.relational.api.relationMapping.RelationalToRelationMappingApi;
import org.finos.legend.engine.language.pure.relational.api.relationMapping.RelationalToRelationMappingInput;
import org.finos.legend.engine.language.pure.relational.api.relationMapping.RelationalToRelationMappingResult;
import org.finos.legend.engine.protocol.pure.m3.PackageableElement;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.mapping.Mapping;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.mapping.relationFunction.RelationFunctionClassMapping;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.ImportAwareCodeSection;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.SectionIndex;
import org.finos.legend.engine.shared.core.ObjectMapperFactory;
import org.finos.legend.engine.shared.core.deployment.DeploymentMode;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.finos.legend.engine.shared.core.operational.errorManagement.ExceptionError;
import org.finos.legend.pure.generated.Root_meta_relational_transform_toRelationMapping_ConversionResult;
import org.finos.legend.pure.generated.core_pure_protocol_protocol;
import org.finos.legend.pure.generated.core_relational_relational_transform_toRelationMapping_convert;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class TestRelationalToRelationMappingApi
{
    private static final String PACKAGE = "meta::relational::tests::transform::toRelationMapping";
    private static final String RESOURCES = "core_relational/relational/tests/transform/toRelationMapping/";
    private static final String GOLDENS = "r2rGoldens/";
    private static final String GOLDEN_UPDATE_PROPERTY = "legend.r2r.golden.update";

    private static final ModelManager MODEL_MANAGER = new ModelManager(DeploymentMode.TEST);
    private static final RelationalToRelationMappingApi API = new RelationalToRelationMappingApi(MODEL_MANAGER);
    private static final ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.getNewStandardObjectMapperWithPureProtocolExtensionSupports();

    private static final class Category
    {
        private final String mapping;
        private final RelationalToRelationMappingInput.Mode mode;
        private final String mappingSuffix;
        private final String functionsSuffix;

        private Category(String mapping, RelationalToRelationMappingInput.Mode mode, String mappingSuffix, String functionsSuffix)
        {
            this.mapping = mapping;
            this.mode = mode;
            this.mappingSuffix = mappingSuffix;
            this.functionsSuffix = functionsSuffix;
        }

        private String mappingPath()
        {
            return PACKAGE + "::" + this.mapping;
        }

        private String convertedMappingPath()
        {
            return mappingPath() + this.mappingSuffix;
        }

        private String functionPackage()
        {
            return mappingPath() + this.functionsSuffix;
        }
    }

    private static Category strict(String mapping)
    {
        return new Category(mapping, RelationalToRelationMappingInput.Mode.STRICT, "Relation", "Functions");
    }

    private static Category lenient(String mapping)
    {
        return new Category(mapping, RelationalToRelationMappingInput.Mode.LENIENT, "Lenient", "LenientFunctions");
    }

    private static final List<Category> CATEGORIES = List.of(
            strict("SimpleColumnsMapping"),
            strict("FilterMapping"),
            strict("FilterWithJoinMapping"),
            strict("FilterWithInnerJoinMapping"),
            strict("JoinedPrimitiveMapping"),
            strict("ToManyPrimitiveMapping"),
            strict("EmbeddedMapping"),
            strict("InlineEmbeddedMapping"),
            strict("OtherwiseEmbeddedMapping"),
            strict("EnumerationMapping"),
            strict("LocalPropertyMapping"),
            strict("PrimaryKeyMapping"),
            strict("GroupByMapping"),
            strict("DistinctMapping"),
            strict("ExtendsMapping"),
            strict("UnionMapping"),
            strict("AssociationMapping"),
            strict("ViewMapping"),
            strict("MilestoningMapping"),
            strict("NullableToRequiredMapping"),
            lenient("DynaFunctionsMapping"),
            lenient("ToManyPrimitiveMapping"),
            strict("ChainedClassJoinMapping"),
            strict("InnerChainedClassJoinMapping"),
            strict("ExtendsChainMapping"),
            strict("NullKeyJoinMapping"),
            strict("EnumEntriesMapping"),
            strict("InlineFilterMapping"),
            strict("InlineFilterBothTablesMapping"),
            strict("InlineFilterMainTableMapping"),
            strict("SubclassTargetMapping"),
            strict("EmbeddedJoinMapping"),
            strict("NestedEmbeddedJoinMapping"),
            strict("JoinOperandMapping"),
            strict("JoinInExpressionMapping"),
            strict("NotEqualNullableMapping"),
            strict("InnerKeyNameMapping"),
            strict("GuardConstantsMapping")
    );

    private static PureModelContextData classicModel;
    private static PureModel legendPureModel;

    @TestFactory
    public Stream<DynamicTest> everyCategoryConvertsCompilesAndMatchesTheLegendPureConversion()
    {
        List<DynamicTest> tests = new ArrayList<>();
        for (Category category : CATEGORIES)
        {
            RelationalToRelationMappingResult result = convert(category);
            tests.add(DynamicTest.dynamicTest(category.mapping + " matches its golden", () -> assertGolden(category, result)));
            tests.add(DynamicTest.dynamicTest(category.mapping + " leaves no set unconverted", () -> Assertions.assertEquals(List.of(), result.unconvertedSetIds)));
            tests.add(DynamicTest.dynamicTest(category.mapping + " compiles with the original model", () -> compile(result.elements)));
            tests.add(DynamicTest.dynamicTest(category.mapping + " converts the same on the legend-pure compiled mapping", () -> assertSameAsLegendPure(category, result)));
        }
        return tests.stream();
    }

    @Test
    public void unknownMappingPathIsABadRequest()
    {
        assertBadRequest(call(input(classicModel(), "a::NoSuchMapping", RelationalToRelationMappingInput.Mode.STRICT)), "NoSuchMapping");
    }

    @Test
    public void modelThatDoesNotCompileIsABadRequest()
    {
        RelationalToRelationMappingInput input = input(PureGrammarParser.newInstance().parseModel("###Pure\nClass a::A\n{\n  name: a::Missing[1];\n}\n"), "a::M", RelationalToRelationMappingInput.Mode.STRICT);
        assertBadRequest(call(input), "Missing");
    }

    @Test
    public void missingBodyIsABadRequest()
    {
        assertBadRequest(call(null), "request body");
    }

    @Test
    public void missingModelIsABadRequest()
    {
        assertBadRequest(call(input(null, "a::M", RelationalToRelationMappingInput.Mode.STRICT)), "'model'");
    }

    @Test
    public void nullAndBlankMappingAreBadRequests()
    {
        assertBadRequest(call(input(classicModel(), null, RelationalToRelationMappingInput.Mode.STRICT)), "'mapping'");
        assertBadRequest(call(input(classicModel(), "  ", RelationalToRelationMappingInput.Mode.STRICT)), "'mapping'");
    }

    @Test
    public void blankMappingPathAndFunctionPackageUseTheDefaults()
    {
        Category category = strict("SimpleColumnsMapping");
        RelationalToRelationMappingResult defaults = convertWith(category, null, null);
        RelationalToRelationMappingResult blank = convertWith(category, "", "  ");
        Assertions.assertEquals(json(defaults), json(blank));
        Assertions.assertEquals("SimpleColumnsMappingRelation", defaults.elements.getElementsOfType(Mapping.class).get(0).name);
    }

    @Test
    public void coalesceInAFunctionBodyImportsFlowInThePureSection()
    {
        String model = "###Relational\nDatabase t::DB(Table T(ID INTEGER PRIMARY KEY, A VARCHAR(10), N VARCHAR(10)) Filter F(coalesce(T.A, 'x') = 'y'))\n"
                + "###Pure\nClass t::P\n{\n  n: String[1];\n}\n"
                + "###Mapping\nMapping t::M\n(\n  t::P: Relational\n  {\n    ~filter [t::DB]F\n    n: [t::DB]T.N\n  }\n)\n";
        PureModelContextData original = PureGrammarParser.newInstance().parseModel(model);
        RelationalToRelationMappingResult result = (RelationalToRelationMappingResult) call(input(original, "t::M", RelationalToRelationMappingInput.Mode.LENIENT)).getEntity();
        Assertions.assertTrue(result.unconvertedSetIds.isEmpty());
        Assertions.assertTrue(imports(result, "Pure").contains("meta::pure::functions::flow"));
        Assertions.assertFalse(imports(result, "Mapping").contains("meta::pure::functions::flow"));
        MODEL_MANAGER.loadModel(PureModelContextData.newBuilder().withPureModelContextData(original).withPureModelContextData(copy(result.elements)).withSectionIndexesMerged().build(), "vX_X_X", Identity.getAnonymousIdentity(), null);
    }

    @Test
    public void coalesceInAMappingLambdaImportsFlowInTheMappingSection()
    {
        RelationalToRelationMappingResult result = convert(strict("JoinInExpressionMapping"));
        Assertions.assertTrue(imports(result, "Mapping").contains("meta::pure::functions::flow"));
    }

    @Test
    public void strictLeavesTheSetOutAndLenientConvertsIt()
    {
        RelationalToRelationMappingResult strictResult = convert(strict("DynaFunctionsMapping"));
        Assertions.assertEquals(List.of("meta_relational_tests_transform_toRelationMapping_PersonDerived"), strictResult.unconvertedSetIds);
        Assertions.assertTrue(strictResult.diagnostics.stream().allMatch(d -> "ERROR".equals(d.severity) && "SEMANTIC_CHANGE".equals(d.code)));
        Assertions.assertTrue(classMappings(strictResult.elements).isEmpty());

        RelationalToRelationMappingResult lenientResult = convert(lenient("DynaFunctionsMapping"));
        Assertions.assertTrue(lenientResult.unconvertedSetIds.isEmpty());
        Assertions.assertTrue(lenientResult.diagnostics.stream().allMatch(d -> "WARNING".equals(d.severity) && "SEMANTIC_CHANGE".equals(d.code)));
        Assertions.assertEquals(1, classMappings(lenientResult.elements).size());
    }

    @Test
    public void unconvertedPropertyIsAbsentAndReportedWithItsClassicExpression()
    {
        RelationalToRelationMappingResult result = convert(strict("ModelJoinTargetColumnsMapping"));
        RelationalToRelationMappingResult.Diagnostic diagnostic = result.diagnostics.stream().filter(d -> "MODEL_JOIN_TARGET_COLUMNS".equals(d.code)).findFirst().orElseThrow();
        Assertions.assertEquals("WARNING", diagnostic.severity);
        Assertions.assertEquals("firm", diagnostic.property);
        Assertions.assertTrue(diagnostic.message.contains("classic expression: @Person_Firm"), diagnostic.message);
        List<String> mappedProperties = classMappings(result.elements).get(0).propertyMappings.stream().map(p -> p.property.property).collect(Collectors.toList());
        Assertions.assertEquals(List.of("firstName"), mappedProperties);
    }

    private static List<RelationFunctionClassMapping> classMappings(PureModelContextData elements)
    {
        return elements.getElementsOfType(Mapping.class).stream()
                .flatMap(m -> m.classMappings == null ? Stream.<org.finos.legend.engine.protocol.pure.v1.model.packageableElement.mapping.ClassMapping>empty() : m.classMappings.stream())
                .map(RelationFunctionClassMapping.class::cast)
                .collect(Collectors.toList());
    }

    private static RelationalToRelationMappingInput input(PureModelContextData model, String mapping, RelationalToRelationMappingInput.Mode mode)
    {
        RelationalToRelationMappingInput input = new RelationalToRelationMappingInput();
        input.model = model;
        input.mapping = mapping;
        input.mode = mode;
        return input;
    }

    private static RelationalToRelationMappingResult convert(Category category)
    {
        return convertWith(category, category.convertedMappingPath(), category.functionPackage());
    }

    private static RelationalToRelationMappingResult convertWith(Category category, String mappingPath, String functionPackage)
    {
        RelationalToRelationMappingInput input = input(classicModel(), category.mappingPath(), category.mode);
        input.mappingPath = mappingPath;
        input.functionPackage = functionPackage;
        return (RelationalToRelationMappingResult) call(input).getEntity();
    }

    private static Response call(RelationalToRelationMappingInput input)
    {
        return API.transformRelationalToRelationMapping(input, null);
    }

    private static void assertBadRequest(Response response, String messagePart)
    {
        Assertions.assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());
        ExceptionError error = (ExceptionError) response.getEntity();
        Assertions.assertEquals("error", error.status);
        Assertions.assertTrue(error.getMessage().contains(messagePart), error.getMessage());
    }

    private static List<String> imports(RelationalToRelationMappingResult result, String parserName)
    {
        return result.elements.getElementsOfType(SectionIndex.class).get(0).sections.stream()
                .filter(section -> parserName.equals(section.parserName))
                .flatMap(section -> ((ImportAwareCodeSection) section).imports.stream())
                .collect(Collectors.toList());
    }

    private static String json(RelationalToRelationMappingResult result)
    {
        try
        {
            return OBJECT_MAPPER.writeValueAsString(result);
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static void assertGolden(Category category, RelationalToRelationMappingResult result)
    {
        String actual;
        try
        {
            actual = OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException(e);
        }
        String updateDirectory = System.getProperty(GOLDEN_UPDATE_PROPERTY);
        if (updateDirectory != null)
        {
            try
            {
                Files.writeString(Paths.get(updateDirectory, category.mapping + category.mappingSuffix + ".json"), actual + "\n", StandardCharsets.UTF_8);
            }
            catch (IOException e)
            {
                throw new UncheckedIOException(e);
            }
            return;
        }
        JsonAssert.assertJsonEquals(readResource(GOLDENS + category.mapping + category.mappingSuffix + ".json"), actual);
    }

    private static void compile(PureModelContextData elements)
    {
        PureModelContextData model = PureModelContextData.newBuilder().withPureModelContextData(classicModel()).withPureModelContextData(copy(elements)).withSectionIndexesMerged().build();
        MODEL_MANAGER.loadModel(model, model.getSerializer().version, Identity.getAnonymousIdentity(), null);
    }

    private static void assertSameAsLegendPure(Category category, RelationalToRelationMappingResult engineResult)
    {
        PureModel pureModel = legendPureModel();
        Root_meta_relational_transform_toRelationMapping_ConversionResult conversion = core_relational_relational_transform_toRelationMapping_convert.Root_meta_relational_transform_toRelationMapping_convert_Mapping_1__String_$0_1$__String_$0_1$__String_$0_1$__ConversionResult_1_(
                (org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.Mapping) pureModel.getExecutionSupport().getMetadata("meta::pure::mapping::Mapping", category.mappingPath()),
                category.mode.name(),
                category.convertedMappingPath(),
                category.functionPackage(),
                pureModel.getExecutionSupport()
        );
        List<String> expected = new ArrayList<>();
        conversion._functions().forEach(function -> expected.add(normalized(core_pure_protocol_protocol.Root_meta_alloy_metadataServer_alloyToJSON_Any_1__String_1_(function, pureModel.getExecutionSupport()))));
        expected.add(normalized(core_pure_protocol_protocol.Root_meta_alloy_metadataServer_alloyToJSON_Any_1__String_1_(conversion._mapping(), pureModel.getExecutionSupport())));
        List<String> actual = engineResult.elements.getElements().stream()
                .filter(e -> !(e instanceof org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.SectionIndex))
                .map(TestRelationalToRelationMappingApi::json)
                .collect(Collectors.toList());
        Assertions.assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++)
        {
            JsonAssert.assertJsonEquals(expected.get(i), actual.get(i));
        }
    }

    private static PureModelContextData copy(PureModelContextData elements)
    {
        try
        {
            return OBJECT_MAPPER.readValue(OBJECT_MAPPER.writeValueAsString(elements), PureModelContextData.class);
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static String normalized(String protocolJson)
    {
        try
        {
            return json(OBJECT_MAPPER.readValue(protocolJson, PackageableElement.class));
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static String json(PackageableElement element)
    {
        try
        {
            return OBJECT_MAPPER.writeValueAsString(element);
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static synchronized PureModelContextData classicModel()
    {
        if (classicModel == null)
        {
            classicModel = PureGrammarParser.newInstance().parseModel(read("r2rModel.pure") + "\n\n" + read("r2rClassicMappings.pure"));
        }
        return classicModel;
    }

    private static synchronized PureModel legendPureModel()
    {
        if (legendPureModel == null)
        {
            legendPureModel = new PureModel(PureModelContextData.newBuilder().build(), "anonymous", DeploymentMode.TEST);
        }
        return legendPureModel;
    }

    private static String read(String resource)
    {
        return readResource(RESOURCES + resource);
    }

    private static String readResource(String path)
    {
        try
        {
            return IOUtils.toString(Objects.requireNonNull(TestRelationalToRelationMappingApi.class.getClassLoader().getResource(path)), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}
