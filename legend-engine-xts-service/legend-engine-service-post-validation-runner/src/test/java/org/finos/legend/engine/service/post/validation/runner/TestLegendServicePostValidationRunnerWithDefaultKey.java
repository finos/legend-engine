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

package org.finos.legend.engine.service.post.validation.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import net.javacrumbs.jsonunit.JsonAssert;
import org.eclipse.collections.impl.utility.LazyIterate;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.CompileContext;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.plan.execution.PlanExecutor;
import org.finos.legend.engine.plan.execution.result.serialization.SerializationFormat;
import org.finos.legend.engine.plan.execution.stores.inMemory.plugin.InMemory;
import org.finos.legend.engine.plan.execution.stores.relational.plugin.Relational;
import org.finos.legend.engine.plan.generation.transformers.LegendPlanTransformers;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Service;
import org.finos.legend.engine.shared.core.ObjectMapperFactory;
import org.finos.legend.engine.shared.core.deployment.DeploymentMode;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.finos.legend.pure.generated.Root_meta_legend_service_metamodel_Service;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;

import static org.finos.legend.pure.generated.core_relational_java_platform_binding_legendJavaPlatformBinding_relationalLegendJavaPlatformBindingExtension.Root_meta_relational_executionPlan_platformBinding_legendJava_relationalExtensionsWithLegendJavaPlatformBinding__Extension_MANY_;

public class TestLegendServicePostValidationRunnerWithDefaultKey
{
    private static final String MODEL = "legend-test-services-with-validation-multi-execution-default-key.json";
    private static final String KEY_OMITTED = "meta::validation::test::DemoServiceDefaultKeyOmitted";
    private static final String KEY_GIVEN = "meta::validation::test::DemoServiceDefaultKeyExplicit";
    private static final String ASSERTION = "noFirstNamesWithLetterT";
    private static final ObjectMapper MAPPER = ObjectMapperFactory.getNewStandardObjectMapperWithPureProtocolExtensionSupports();

    private static final String DEFAULT_EXECUTION_VIOLATIONS = "{\"id\": \"noFirstNamesWithLetterT\", \"message\": \"Expected no first names to begin with the letter T\", \"violations\": [{\"firstName\":\"Terry\",\"lastName\":\"Smith\",\"age\":41}]}";
    private static final String FIRST_KEY_VIOLATIONS = "{\"id\": \"noFirstNamesWithLetterT\", \"message\": \"Expected no first names to begin with the letter T\", \"violations\": [{\"firstName\":\"Tom\",\"lastName\":\"Wilson\",\"age\":24}]}";

    @Test
    public void testValidationWithoutTheKeyRunsTheDefault() throws Exception
    {
        JsonAssert.assertJsonEquals(DEFAULT_EXECUTION_VIOLATIONS, runValidation(KEY_OMITTED, loadModel()));
    }

    @Test
    public void testValidationWithTheKeyRunsThatKey() throws Exception
    {
        JsonAssert.assertJsonEquals(FIRST_KEY_VIOLATIONS, runValidation(KEY_GIVEN, loadModel()));
    }

    @Test
    public void testEmptyStringKeyRunsTheDefault() throws Exception
    {
        JsonAssert.assertJsonEquals(DEFAULT_EXECUTION_VIOLATIONS, runValidation(KEY_GIVEN, service -> setKeyParameterBody(service, MAPPER.createObjectNode().put("_type", "string").put("value", ""))));
    }

    @Test
    public void testEmptyKeyValueRunsTheDefault() throws Exception
    {
        ObjectNode emptyCollection = MAPPER.createObjectNode().put("_type", "collection");
        emptyCollection.putObject("multiplicity").put("lowerBound", 0).put("upperBound", 0);
        emptyCollection.putArray("values");
        JsonAssert.assertJsonEquals(DEFAULT_EXECUTION_VIOLATIONS, runValidation(KEY_GIVEN, service -> setKeyParameterBody(service, emptyCollection)));
    }

    @Test
    public void testMultiExecutionWithoutDefaultStillNeedsTheKeyInThePattern()
    {
        NoSuchElementException e = Assertions.assertThrows(NoSuchElementException.class, () -> runValidation(KEY_GIVEN, service -> ((ObjectNode) service.get("execution")).remove("defaultKey")));
        Assertions.assertEquals("No param matching key found in service pattern", e.getMessage());
    }

    private static void setKeyParameterBody(ObjectNode service, ObjectNode body)
    {
        ArrayNode parameters = (ArrayNode) service.get("postValidations").get(0).get("parameters");
        ((ObjectNode) parameters.get(parameters.size() - 1)).putArray("body").add(body);
    }

    private static ObjectNode loadModel() throws Exception
    {
        URL url = Objects.requireNonNull(TestLegendServicePostValidationRunnerWithDefaultKey.class.getClassLoader().getResource(MODEL));
        return (ObjectNode) MAPPER.readTree(url);
    }

    private static String runValidation(String servicePath, Consumer<ObjectNode> editService) throws Exception
    {
        ObjectNode model = loadModel();
        for (JsonNode element : model.get("elements"))
        {
            if (servicePath.equals(element.path("package").asText() + "::" + element.path("name").asText()))
            {
                editService.accept((ObjectNode) element);
            }
        }
        return runValidation(servicePath, model);
    }

    private static String runValidation(String servicePath, ObjectNode model) throws Exception
    {
        PureModelContextData pureModelContextData = MAPPER.convertValue(model, PureModelContextData.class);
        Service service = pureModelContextData.getElementsOfType(Service.class).stream().filter(s -> s.getPath().equals(servicePath)).findFirst().orElseThrow(() -> new AssertionError(servicePath));
        PureModelContextData dataWithoutService = PureModelContextData.newBuilder().withOrigin(pureModelContextData.getOrigin()).withSerializer(pureModelContextData.getSerializer()).withElements(LazyIterate.select(pureModelContextData.getElements(), e -> e != service)).build();
        PureModel pureModel = new PureModel(dataWithoutService, Identity.getAnonymousIdentity().getName(), DeploymentMode.PROD);

        CompileContext context = pureModel.getContext(service);
        Root_meta_legend_service_metamodel_Service pureService = (Root_meta_legend_service_metamodel_Service) context.processFirstPass(service);
        context.processSecondPass(service);
        context.processThirdPass(service);

        LegendServicePostValidationRunner runner = new LegendServicePostValidationRunner(pureModel, pureService, ((PureExecution) service.execution).func.parameters, Root_meta_relational_executionPlan_platformBinding_legendJava_relationalExtensionsWithLegendJavaPlatformBinding__Extension_MANY_(pureModel.getExecutionSupport()), LegendPlanTransformers.transformers, "vX_X_X", Identity.getAnonymousIdentity(), SerializationFormat.PURE_TDSOBJECT, PlanExecutor.newPlanExecutor(Relational.build(), InMemory.build()));
        Response response = runner.runValidationAssertion(ASSERTION);
        Assertions.assertEquals(200, response.getStatus());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ((StreamingOutput) response.getEntity()).write(output);
        return output.toString(StandardCharsets.UTF_8.name());
    }
}
