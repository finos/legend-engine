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

package org.finos.legend.engine.language.pure.relational.api.relationMapping;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.list.MutableList;
import org.finos.legend.engine.language.pure.compiler.toPureGraph.PureModel;
import org.finos.legend.engine.language.pure.modelManager.ModelManager;
import org.finos.legend.engine.protocol.Protocol;
import org.finos.legend.engine.protocol.pure.m3.PackageableElement;
import org.finos.legend.engine.protocol.pure.v1.model.context.EngineErrorType;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContext;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextData;
import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContextPointer;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.ImportAwareCodeSection;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.SectionIndex;
import org.finos.legend.engine.shared.core.ObjectMapperFactory;
import org.finos.legend.engine.shared.core.identity.Identity;
import org.finos.legend.engine.shared.core.kerberos.ProfileManagerHelper;
import org.finos.legend.engine.shared.core.operational.errorManagement.EngineException;
import org.finos.legend.engine.shared.core.operational.errorManagement.ExceptionTool;
import org.finos.legend.engine.shared.core.operational.logs.LoggingEventType;
import org.finos.legend.engine.shared.core.operational.prometheus.MetricsHandler;
import org.finos.legend.pure.generated.Root_meta_relational_transform_toRelationMapping_ConversionResult;
import org.finos.legend.pure.generated.Root_meta_relational_transform_toRelationMapping_Diagnostic;
import org.finos.legend.pure.generated.core_pure_protocol_protocol;
import org.finos.legend.pure.generated.core_relational_relational_transform_toRelationMapping_convert;
import org.finos.legend.pure.m3.coreinstance.meta.pure.mapping.Mapping;
import org.pac4j.core.profile.CommonProfile;
import org.pac4j.core.profile.ProfileManager;
import org.pac4j.jax.rs.annotations.Pac4JProfileManager;

import java.util.List;

import static org.finos.legend.engine.shared.core.operational.http.InflateInterceptor.APPLICATION_ZLIB;

@Tag(name = "Pure - Autofix")
@Path("pure/v1/compilation/autofix")
@Produces(MediaType.APPLICATION_JSON)
public class RelationalToRelationMappingApi
{
    private static final Protocol ELEMENTS_PROTOCOL = new Protocol("pure", "vX_X_X");
    private static final ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.getNewStandardObjectMapperWithPureProtocolExtensionSupports();
    private static final String COALESCE_CALL = "\"function\":\"coalesce\"";
    private static final String FLOW_PACKAGE = "meta::pure::functions::flow";

    private final ModelManager modelManager;

    public RelationalToRelationMappingApi(ModelManager modelManager)
    {
        this.modelManager = modelManager;
        MetricsHandler.createMetrics(this.getClass());
    }

    @POST
    @Path("transformRelationalToRelationMapping")
    @Operation(summary = "Transform a classic relational mapping into relation functions and a relation mapping")
    @Consumes({MediaType.APPLICATION_JSON, APPLICATION_ZLIB})
    @Produces(MediaType.APPLICATION_JSON)
    public Response transformRelationalToRelationMapping(RelationalToRelationMappingInput input, @Parameter(hidden = true) @Pac4JProfileManager ProfileManager pm)
    {
        MutableList<CommonProfile> profiles = ProfileManagerHelper.extractProfiles(pm);
        Identity identity = Identity.makeIdentity(profiles);
        try
        {
            validate(input);
            PureModelContext model = input.model;
            PureModel pureModel = this.modelManager.loadModel(model, model instanceof PureModelContextPointer ? ((PureModelContextPointer) model).serializer.version : null, identity, null);
            Mapping mapping = pureModel.getMapping(input.mapping);
            Root_meta_relational_transform_toRelationMapping_ConversionResult conversion = core_relational_relational_transform_toRelationMapping_convert.Root_meta_relational_transform_toRelationMapping_convert_Mapping_1__String_$0_1$__String_$0_1$__String_$0_1$__ConversionResult_1_(
                    mapping,
                    input.mode == null ? null : input.mode.name(),
                    providedOrNull(input.mappingPath),
                    providedOrNull(input.functionPackage),
                    pureModel.getExecutionSupport()
            );
            RelationalToRelationMappingResult result = new RelationalToRelationMappingResult();
            result.elements = elements(conversion, pureModel);
            result.diagnostics = Lists.mutable.empty();
            conversion._diagnostics().forEach(diagnostic -> result.diagnostics.add(diagnostic(diagnostic)));
            result.unconvertedSetIds = Lists.mutable.withAll(conversion._unconvertedSetIds());
            return Response.ok(result, MediaType.APPLICATION_JSON_TYPE).build();
        }
        catch (Exception ex)
        {
            MetricsHandler.observeError(LoggingEventType.COMPILE_ERROR, ex, null);
            Response.Status status = ex instanceof EngineException ? Response.Status.BAD_REQUEST : Response.Status.INTERNAL_SERVER_ERROR;
            return ExceptionTool.exceptionManager(ex, LoggingEventType.COMPILE_ERROR, status, identity.getName());
        }
    }

    private static void validate(RelationalToRelationMappingInput input)
    {
        if (input == null)
        {
            throw new EngineException("The request body is required", EngineErrorType.COMPILATION);
        }
        if (input.model == null)
        {
            throw new EngineException("The 'model' of the request is required", EngineErrorType.COMPILATION);
        }
        if (input.mapping == null || input.mapping.trim().isEmpty())
        {
            throw new EngineException("The 'mapping' of the request is required", EngineErrorType.COMPILATION);
        }
    }

    private static String providedOrNull(String value)
    {
        return value == null || value.trim().isEmpty() ? null : value;
    }

    private static PureModelContextData elements(Root_meta_relational_transform_toRelationMapping_ConversionResult conversion, PureModel pureModel)
    {
        MutableList<PackageableElement> functions = Lists.mutable.empty();
        MutableList<String> functionJsons = Lists.mutable.empty();
        conversion._functions().forEach(function ->
        {
            String functionJson = json(function, pureModel);
            functionJsons.add(functionJson);
            functions.add(read(functionJson));
        });
        String mappingJson = json(conversion._mapping(), pureModel);
        PackageableElement mapping = read(mappingJson);
        MutableList<PackageableElement> elements = Lists.mutable.withAll(functions);
        elements.add(mapping);
        elements.add(sectionIndex(functions, mapping, functionJsons.anySatisfy(RelationalToRelationMappingApi::usesCoalesce), usesCoalesce(mappingJson)));
        return PureModelContextData.newBuilder().withSerializer(ELEMENTS_PROTOCOL).withElements(elements).build();
    }

    private static SectionIndex sectionIndex(MutableList<PackageableElement> functions, PackageableElement mapping, boolean functionsUseCoalesce, boolean mappingUsesCoalesce)
    {
        SectionIndex sectionIndex = new SectionIndex();
        sectionIndex.name = "SectionIndex";
        sectionIndex._package = "__internal__";
        if (functions.notEmpty())
        {
            MutableList<String> functionImports = Lists.mutable.with("meta::pure::metamodel::relation", "meta::pure::functions::relation");
            if (functionsUseCoalesce)
            {
                functionImports.add(FLOW_PACKAGE);
            }
            sectionIndex.sections.add(section("Pure", functionImports, functions.collect(PackageableElement::getPath)));
        }
        MutableList<String> mappingImports = mappingUsesCoalesce ? Lists.mutable.with(FLOW_PACKAGE) : Lists.mutable.empty();
        sectionIndex.sections.add(section("Mapping", mappingImports, Lists.mutable.with(mapping.getPath())));
        return sectionIndex;
    }

    private static boolean usesCoalesce(String protocolJson)
    {
        return protocolJson.contains(COALESCE_CALL);
    }

    private static ImportAwareCodeSection section(String parserName, List<String> imports, List<String> elements)
    {
        ImportAwareCodeSection section = new ImportAwareCodeSection();
        section.parserName = parserName;
        section.imports = imports;
        section.elements = elements;
        return section;
    }

    private static String json(Object protocolElement, PureModel pureModel)
    {
        return core_pure_protocol_protocol.Root_meta_alloy_metadataServer_alloyToJSON_Any_1__String_1_(protocolElement, pureModel.getExecutionSupport());
    }

    private static PackageableElement read(String json)
    {
        try
        {
            return OBJECT_MAPPER.readValue(json, PackageableElement.class);
        }
        catch (JsonProcessingException e)
        {
            throw new EngineException("Failed to read the converted elements", e);
        }
    }

    private static RelationalToRelationMappingResult.Diagnostic diagnostic(Root_meta_relational_transform_toRelationMapping_Diagnostic source)
    {
        RelationalToRelationMappingResult.Diagnostic diagnostic = new RelationalToRelationMappingResult.Diagnostic();
        diagnostic.code = source._code();
        diagnostic.severity = source._severity()._name();
        diagnostic.setId = source._setId();
        diagnostic.property = source._property();
        diagnostic.message = source._message();
        return diagnostic;
    }
}
