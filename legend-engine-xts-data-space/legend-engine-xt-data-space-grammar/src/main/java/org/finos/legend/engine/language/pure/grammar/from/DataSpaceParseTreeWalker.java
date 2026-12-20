// Copyright 2020 Goldman Sachs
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

package org.finos.legend.engine.language.pure.grammar.from;

import org.antlr.v4.runtime.CharStream;
import org.eclipse.collections.impl.factory.Lists;
import org.eclipse.collections.impl.utility.ArrayIterate;
import org.eclipse.collections.impl.utility.ListIterate;
import org.antlr.v4.runtime.misc.Interval;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParserUtility;
import org.finos.legend.engine.language.pure.grammar.from.domain.DomainParser;
import org.finos.legend.engine.language.pure.grammar.from.antlr4.DataSpaceParserGrammar;
import org.finos.legend.engine.language.pure.grammar.from.data.embedded.HelperEmbeddedDataGrammarParser;
import org.finos.legend.engine.language.pure.grammar.from.test.assertion.HelperTestAssertionGrammarParser;
import org.finos.legend.engine.protocol.pure.m3.SourceInformation;
import org.finos.legend.engine.protocol.pure.v1.model.context.EngineErrorType;
import org.finos.legend.engine.protocol.pure.v1.model.context.PackageableElementPointer;
import org.finos.legend.engine.protocol.pure.v1.model.context.PackageableElementType;
import org.finos.legend.engine.protocol.pure.v1.model.data.DataElementReference;
import org.finos.legend.engine.protocol.pure.v1.model.data.EmbeddedData;
import org.finos.legend.engine.protocol.pure.v1.model.data.relation.RelationElement;
import org.finos.legend.engine.protocol.pure.m3.PackageableElement;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpace;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceDiagram;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceElementPointer;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceExecutable;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceExecutionContext;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceSupportCombinedInfo;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceSupportEmail;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceSupportFullInfo;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceLink;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceEmail;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceExpertise;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceSupportInfo;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceOperationalMetadata;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceDeploymentEnv;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceDeploymentOwner;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceMcpServer;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceRegion;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceDeliveryFrequency;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceTemplateExecutable;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpacePackageableElementExecutable;
import org.finos.legend.engine.protocol.pure.m3.extension.StereotypePtr;
import org.finos.legend.engine.protocol.pure.m3.extension.TagPtr;
import org.finos.legend.engine.protocol.pure.m3.extension.TaggedValue;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.DefaultCodeSection;
import org.finos.legend.engine.shared.core.operational.errorManagement.EngineException;
import org.finos.legend.engine.protocol.pure.m3.valuespecification.ValueSpecification;
import org.finos.legend.engine.protocol.pure.m3.function.LambdaFunction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class DataSpaceParseTreeWalker
{
    private final CharStream input;
    private final ParseTreeWalkerSourceInformation walkerSourceInformation;
    private final Consumer<PackageableElement> elementConsumer;
    private final DefaultCodeSection section;
    private final PureGrammarParserContext context;

    public DataSpaceParseTreeWalker(CharStream input, ParseTreeWalkerSourceInformation walkerSourceInformation, Consumer<PackageableElement> elementConsumer, DefaultCodeSection section, PureGrammarParserContext context)
    {
        this.input = input;
        this.walkerSourceInformation = walkerSourceInformation;
        this.elementConsumer = elementConsumer;
        this.section = section;
        this.context = context;
    }

    public void visit(DataSpaceParserGrammar.DefinitionContext ctx)
    {
        ctx.dataSpaceElement().stream().map(this::visitDataSpace).peek(e -> this.section.elements.add(e.getPath())).forEach(this.elementConsumer);
    }

    private DataSpace visitDataSpace(DataSpaceParserGrammar.DataSpaceElementContext ctx)
    {
        DataSpace dataSpace = new DataSpace();
        dataSpace.name = PureGrammarParserUtility.fromIdentifier(ctx.qualifiedName().identifier());
        dataSpace._package = ctx.qualifiedName().packagePath() == null ? "" : PureGrammarParserUtility.fromPath(ctx.qualifiedName().packagePath().identifier());
        dataSpace.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        dataSpace.stereotypes = ctx.stereotypes() == null ? Lists.mutable.empty() : this.visitStereotypes(ctx.stereotypes());
        dataSpace.taggedValues = PureGrammarParserUtility.taggedValuesWithDocumentation(
                ctx.documentation() == null ? null : ctx.documentation().STRING().getSymbol(),
                ctx.taggedValues() == null ? Lists.mutable.empty() : this.visitTaggedValues(ctx.taggedValues()),
                this.walkerSourceInformation);

        // Execution contexts (optional)
        DataSpaceParserGrammar.ExecutionContextsContext executionContextsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContexts(), "executionContexts", dataSpace.sourceInformation);
        dataSpace.executionContexts = executionContextsContext != null ? ListIterate.collect(executionContextsContext.executionContext(), executionContext -> this.visitDataSpaceExecutionContext(executionContext)) : Lists.mutable.empty();

        // Default execution context (optional)
        DataSpaceParserGrammar.DefaultExecutionContextContext defaultExecutionContextContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.defaultExecutionContext(), "defaultExecutionContext", dataSpace.sourceInformation);
        dataSpace.defaultExecutionContext = defaultExecutionContextContext != null ? PureGrammarParserUtility.fromGrammarString(defaultExecutionContextContext.STRING().getText(), true) : null;

        // Title (optional)
        DataSpaceParserGrammar.TitleContext titleContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.title(), "title", dataSpace.sourceInformation);
        dataSpace.title = titleContext != null ? PureGrammarParserUtility.fromGrammarString(titleContext.STRING().getText(), true) : null;

        // Description (optional)
        DataSpaceParserGrammar.DescriptionContext descriptionContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.description(), "description", dataSpace.sourceInformation);
        dataSpace.description = descriptionContext != null ? PureGrammarParserUtility.fromGrammarString(descriptionContext.STRING().getText(), true) : null;

        // Elements (optional)
        DataSpaceParserGrammar.ElementsContext elementsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.elements(), "elements", dataSpace.sourceInformation);
        dataSpace.elements = elementsContext != null ? ListIterate.collect(elementsContext.elementScopePath(), elementScopePathContext ->
        {
            DataSpaceElementPointer pointer = new DataSpaceElementPointer();
            pointer.path = PureGrammarParserUtility.fromQualifiedName(elementScopePathContext.qualifiedName().packagePath() == null ? Collections.emptyList() : elementScopePathContext.qualifiedName().packagePath().identifier(), elementScopePathContext.qualifiedName().identifier());
            pointer.sourceInformation = walkerSourceInformation.getSourceInformation(elementScopePathContext);
            if (elementScopePathContext.MINUS() != null)
            {
                pointer.exclude = true;
            }
            return pointer;
        }) : null;

        // Executables (optional)
        DataSpaceParserGrammar.ExecutablesContext executablesContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executables(), "executables", dataSpace.sourceInformation);
        dataSpace.executables = executablesContext != null ? ListIterate.collect(executablesContext.executable(), executableContext -> visitDataSpaceExecutable(executableContext)) : null;

        // Diagrams (optional)
        DataSpaceParserGrammar.DiagramsContext diagramsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.diagrams(), "diagrams", dataSpace.sourceInformation);
        dataSpace.diagrams = diagramsContext != null ? ListIterate.collect(diagramsContext.diagram(), this::visitDataSpaceDiagram) : null;

        // Featured diagrams (optional)
        // This has been deprecated in favor of diagrams
        DataSpaceParserGrammar.FeaturedDiagramsContext featuredDiagramsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.featuredDiagrams(), "featuredDiagrams", dataSpace.sourceInformation);
        if (featuredDiagramsContext != null)
        {
            List<DataSpaceDiagram> featuredDiagrams = ListIterate.collect(featuredDiagramsContext.qualifiedName(), diagramPathContext ->
            {
                DataSpaceDiagram diagram = new DataSpaceDiagram();
                diagram.sourceInformation = this.walkerSourceInformation.getSourceInformation(diagramPathContext);
                diagram.title = "";
                diagram.diagram = new PackageableElementPointer(
                        PureGrammarParserUtility.fromQualifiedName(diagramPathContext.packagePath() == null ? Collections.emptyList() : diagramPathContext.packagePath().identifier(), diagramPathContext.identifier())
                );
                diagram.diagram.sourceInformation = diagram.sourceInformation;
                return diagram;
            });
            if (dataSpace.diagrams != null)
            {
                dataSpace.diagrams.addAll(featuredDiagrams);
            }
            else
            {
                dataSpace.diagrams = featuredDiagrams;
            }
        }

        // Support info (optional)
        DataSpaceParserGrammar.SupportInfoContext supportInfoContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.supportInfo(), "supportInfo", dataSpace.sourceInformation);
        dataSpace.supportInfo = supportInfoContext != null ? this.visitDataSpaceSupportInfo(supportInfoContext) : null;

        // Operational metadata (optional)
        DataSpaceParserGrammar.OperationalMetadataContext operationalMetadataContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.operationalMetadata(), "operationalMetadata", dataSpace.sourceInformation);
        dataSpace.operationalMetadata = operationalMetadataContext != null ? this.visitDataSpaceOperationalMetadata(operationalMetadataContext) : null;

        // Owner (optional)
        dataSpace.owner = ctx.owner() != null ? this.visitDataSpaceOwner(ctx.owner()) : null;

        // MCP server (optional)
        DataSpaceParserGrammar.McpServerContext mcpServerContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.mcpServer(), "mcpServer", dataSpace.sourceInformation);
        dataSpace.mcpServer = mcpServerContext != null ? this.visitDataSpaceMcpServer(mcpServerContext) : null;

        return dataSpace;
    }

    private DataSpaceMcpServer visitDataSpaceMcpServer(DataSpaceParserGrammar.McpServerContext ctx)
    {
        DataSpaceMcpServer mcpServer = new DataSpaceMcpServer();
        mcpServer.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        DataSpaceParserGrammar.McpServerIdContext idContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.mcpServerId(), "id", mcpServer.sourceInformation);
        mcpServer.id = idContext != null ? PureGrammarParserUtility.fromIdentifier(idContext.identifier()) : null;
        if (mcpServer.id != null && !mcpServer.id.matches("[a-zA-Z_][a-zA-Z0-9_]*"))
        {
            throw new EngineException("Data space mcpServer id should be a valid identifier ([a-zA-Z_][a-zA-Z0-9_]*)", this.walkerSourceInformation.getSourceInformation(idContext), EngineErrorType.PARSER);
        }

        DataSpaceParserGrammar.SampleQuestionsContext sampleQuestionsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.sampleQuestions(), "sampleQuestions", mcpServer.sourceInformation);
        mcpServer.sampleQuestions = sampleQuestionsContext != null ? ListIterate.collect(sampleQuestionsContext.STRING(), val -> PureGrammarParserUtility.fromGrammarString(val.getText(), true)) : null;

        DataSpaceParserGrammar.McpServerUseLatestActivatedGenerationContext useLatestActivatedGenerationContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.mcpServerUseLatestActivatedGeneration(), "useLatestActivatedGeneration", mcpServer.sourceInformation);
        mcpServer.useLatestActivatedGeneration = useLatestActivatedGenerationContext != null ? Boolean.parseBoolean(useLatestActivatedGenerationContext.BOOLEAN().getText()) : null;

        return mcpServer;
    }

    private DataSpaceDeploymentOwner visitDataSpaceOwner(DataSpaceParserGrammar.OwnerContext ctx)
    {
        DataSpaceDeploymentOwner owner = new DataSpaceDeploymentOwner();
        owner.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        String keyword = PureGrammarParserUtility.fromIdentifier(ctx.identifier(0));
        if (!"owner".equals(keyword))
        {
            throw new EngineException("Unexpected token '" + keyword + "', expected 'owner'", this.walkerSourceInformation.getSourceInformation(ctx.identifier(0)), EngineErrorType.PARSER);
        }

        String env = PureGrammarParserUtility.fromIdentifier(ctx.identifier(1));
        owner.env = ArrayIterate.detect(DataSpaceDeploymentEnv.values(), value -> value.name().toLowerCase().equals(env));
        if (owner.env == null)
        {
            throw new EngineException("Unknown owner environment '" + env + "'. Valid values: " + ArrayIterate.collect(DataSpaceDeploymentEnv.values(), value -> value.name().toLowerCase(), Lists.mutable.empty()), this.walkerSourceInformation.getSourceInformation(ctx.identifier(1)), EngineErrorType.PARSER);
        }

        try
        {
            owner.identifier = Integer.parseInt(ctx.INTEGER().getText());
        }
        catch (NumberFormatException e)
        {
            throw new EngineException("Invalid owner identifier '" + ctx.INTEGER().getText() + "'", owner.sourceInformation, EngineErrorType.PARSER);
        }
        return owner;
    }

    private DataSpaceOperationalMetadata visitDataSpaceOperationalMetadata(DataSpaceParserGrammar.OperationalMetadataContext ctx)
    {
        DataSpaceOperationalMetadata operationalMetadata = new DataSpaceOperationalMetadata();
        operationalMetadata.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        DataSpaceParserGrammar.OmCoverageRegionsContext coverageRegionsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.omCoverageRegions(), "coverageRegions", operationalMetadata.sourceInformation);
        if (coverageRegionsContext != null)
        {
            operationalMetadata.coverageRegions = ListIterate.collect(coverageRegionsContext.identifier(), identifierContext ->
            {
                String value = PureGrammarParserUtility.fromIdentifier(identifierContext);
                try
                {
                    return DataSpaceRegion.valueOf(value);
                }
                catch (IllegalArgumentException e)
                {
                    throw new EngineException("Unknown coverage region '" + value + "'. Valid values: " + java.util.Arrays.toString(DataSpaceRegion.values()), this.walkerSourceInformation.getSourceInformation(identifierContext), EngineErrorType.PARSER);
                }
            });
        }

        DataSpaceParserGrammar.OmUpdateFrequencyContext updateFrequencyContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.omUpdateFrequency(), "updateFrequency", operationalMetadata.sourceInformation);
        if (updateFrequencyContext != null)
        {
            String value = PureGrammarParserUtility.fromIdentifier(updateFrequencyContext.identifier());
            try
            {
                operationalMetadata.updateFrequency = DataSpaceDeliveryFrequency.valueOf(value);
            }
            catch (IllegalArgumentException e)
            {
                throw new EngineException("Unknown update frequency '" + value + "'. Valid values: " + java.util.Arrays.toString(DataSpaceDeliveryFrequency.values()), this.walkerSourceInformation.getSourceInformation(updateFrequencyContext.identifier()), EngineErrorType.PARSER);
            }
        }

        return operationalMetadata;
    }

    private DataSpaceExecutionContext visitDataSpaceExecutionContext(DataSpaceParserGrammar.ExecutionContextContext ctx)
    {
        DataSpaceExecutionContext executionContext = new DataSpaceExecutionContext();
        executionContext.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        // Name
        DataSpaceParserGrammar.ExecutionContextNameContext executionContextNameContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.executionContextName(), "name", executionContext.sourceInformation);
        executionContext.name = PureGrammarParserUtility.fromGrammarString(executionContextNameContext.STRING().getText(), true);

        // Title (optional)
        DataSpaceParserGrammar.ExecutionContextTitleContext titleContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContextTitle(), "title", executionContext.sourceInformation);
        executionContext.title = titleContext != null ? PureGrammarParserUtility.fromGrammarString(titleContext.STRING().getText(), true) : null;

        // Description (optional)
        DataSpaceParserGrammar.ExecutionContextDescriptionContext descriptionContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContextDescription(), "description", executionContext.sourceInformation);
        executionContext.description = descriptionContext != null ? PureGrammarParserUtility.fromGrammarString(descriptionContext.STRING().getText(), true) : null;

        // Mapping
        DataSpaceParserGrammar.ExecutionContextMappingContext mappingContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContextMapping(), "mapping", executionContext.sourceInformation);
        if (mappingContext != null)
        {
            executionContext.mapping = new PackageableElementPointer(
                    PackageableElementType.MAPPING,
                    PureGrammarParserUtility.fromQualifiedName(mappingContext.qualifiedName().packagePath() == null ? Collections.emptyList() : mappingContext.qualifiedName().packagePath().identifier(), mappingContext.qualifiedName().identifier())
            );
            executionContext.mapping.sourceInformation = walkerSourceInformation.getSourceInformation(mappingContext);
        }

        DataSpaceParserGrammar.ExecutionContextMappingProviderContext mappingProviderContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContextMappingProvider(), "mappingProvider", executionContext.sourceInformation);
        if (mappingProviderContext != null)
        {
            org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceMappingProvider provider =
                    new org.finos.legend.engine.protocol.pure.v1.model.packageableElement.dataSpace.DataSpaceMappingProvider();
            provider.sourceInformation = walkerSourceInformation.getSourceInformation(mappingProviderContext);
            provider.element = new PackageableElementPointer(
                    null,
                    PureGrammarParserUtility.fromQualifiedName(mappingProviderContext.qualifiedName().packagePath() == null ? Collections.emptyList() : mappingProviderContext.qualifiedName().packagePath().identifier(), mappingProviderContext.qualifiedName().identifier())
            );
            provider.element.sourceInformation = walkerSourceInformation.getSourceInformation(mappingProviderContext.qualifiedName());
            provider.keys = mappingProviderContext.identifier() == null ? null :
                    ListIterate.collect(mappingProviderContext.identifier(), id -> PureGrammarParserUtility.fromIdentifier(id));
            executionContext.mappingProvider = provider;
        }

        if (executionContext.mapping == null && executionContext.mappingProvider == null)
        {
            throw new EngineException("Data space execution context must define either 'mapping' or 'mappingProvider'", executionContext.sourceInformation, EngineErrorType.PARSER);
        }
        if (executionContext.mapping != null && executionContext.mappingProvider != null)
        {
            throw new EngineException("Data space execution context cannot define both 'mapping' and 'mappingProvider'", executionContext.sourceInformation, EngineErrorType.PARSER);
        }

        // Runtime
        DataSpaceParserGrammar.ExecutionContextDefaultRuntimeContext defaultRuntimeContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContextDefaultRuntime(), "defaultRuntime", executionContext.sourceInformation);
        if (defaultRuntimeContext != null)
        {
            executionContext.defaultRuntime = new PackageableElementPointer(
                    PackageableElementType.RUNTIME,
                    PureGrammarParserUtility.fromQualifiedName(defaultRuntimeContext.qualifiedName().packagePath() == null ? Collections.emptyList() : defaultRuntimeContext.qualifiedName().packagePath().identifier(), defaultRuntimeContext.qualifiedName().identifier())
            );
            executionContext.defaultRuntime.sourceInformation = walkerSourceInformation.getSourceInformation(defaultRuntimeContext);
        }

        // TestData
        DataSpaceParserGrammar.ExecutionContextTestDataContext data = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executionContextTestData(), "testData", executionContext.sourceInformation);
        if (data == null)
        {
            executionContext.testData = null;
        }
        else
        {
            EmbeddedData embeddedData = HelperEmbeddedDataGrammarParser.parseEmbeddedData(data.embeddedData(), this.walkerSourceInformation, this.context.getPureGrammarParserExtensions());
            if (!(embeddedData instanceof DataElementReference))
            {
                throw new EngineException("Test data within a DataSpace must be created as a DataElementReference type, not an EmbeddedData type.", walkerSourceInformation.getSourceInformation(data), EngineErrorType.PARSER);
            }
            executionContext.testData = (DataElementReference) embeddedData;
        }

        return executionContext;
    }

    private DataSpaceExecutable visitDataSpaceExecutable(DataSpaceParserGrammar.ExecutableContext ctx)
    {
        if (ctx.executableTemplateQuery() != null && ctx.executableTemplateQuery().size() > 0)
        {
            return visitDataSpaceTemplateExecutable(ctx);
        }
        else if (ctx.executablePath() != null && ctx.executablePath().size() > 0)
        {
            return visitDataSpacePackageableElementExecutable(ctx);
        }
        throw new UnsupportedOperationException("Can't parse unsupported dataSpace executable. please specify token 'execute' or 'query'.");
    }

    private DataSpaceExecutable visitDataSpacePackageableElementExecutable(DataSpaceParserGrammar.ExecutableContext ctx)
    {
        DataSpacePackageableElementExecutable executable = new DataSpacePackageableElementExecutable();
        executable.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        // ID
        DataSpaceParserGrammar.ExecutableIdContext executableIdContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executableId(), "id", executable.sourceInformation);
        if (executableIdContext != null)
        {
            executable.id = executableIdContext.VALID_STRING() != null ? executableIdContext.VALID_STRING().getText() : executableIdContext.DECIMAL() != null ? executableIdContext.DECIMAL().getText() : executableIdContext.INTEGER().getText();
        }

        // title
        DataSpaceParserGrammar.ExecutableTitleContext executableTitleContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.executableTitle(), "title", executable.sourceInformation);
        executable.title = PureGrammarParserUtility.fromGrammarString(executableTitleContext.STRING().getText(), true);

        // Description (optional)
        DataSpaceParserGrammar.ExecutableDescriptionContext descriptionContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executableDescription(), "description", executable.sourceInformation);
        executable.description = descriptionContext != null ? PureGrammarParserUtility.fromGrammarString(descriptionContext.STRING().getText(), true) : null;

        // executionContextKey
        DataSpaceParserGrammar.ExecutableExecutionContextKeyContext executionContextKeyContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executableExecutionContextKey(), "executionContextKey", executable.sourceInformation);
        if (executionContextKeyContext != null)
        {
            executable.executionContextKey = PureGrammarParserUtility.fromGrammarString(executionContextKeyContext.STRING().getText(), true);
        }

        // executable
        DataSpaceParserGrammar.ExecutablePathContext executableContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.executablePath(), "executable", executable.sourceInformation);
        if (executableContext.functionIdentifier() != null)
        {
            executable.executable = new PackageableElementPointer(PackageableElementType.FUNCTION, executableContext.functionIdentifier().getText(), walkerSourceInformation.getSourceInformation(executableContext.functionIdentifier()));
        }
        else if (executableContext.qualifiedName() != null)
        {
            executable.executable = new PackageableElementPointer(
                    PureGrammarParserUtility.fromQualifiedName(executableContext.qualifiedName().packagePath() == null ? Collections.emptyList() : executableContext.qualifiedName().packagePath().identifier(), executableContext.qualifiedName().identifier())
            );
        }
        else
        {
            throw new UnsupportedOperationException("Can't parse unsupported executable in dataspace packageablement executable");
        }
        executable.executable.sourceInformation = walkerSourceInformation.getSourceInformation(executableContext);

        // sampleValues (optional)
        executable.sampleValues = visitDataSpaceExecutableSampleValues(ctx);

        return executable;
    }

    private DataSpaceExecutable visitDataSpaceTemplateExecutable(DataSpaceParserGrammar.ExecutableContext ctx)
    {
        DataSpaceTemplateExecutable executable = new DataSpaceTemplateExecutable();
        SourceInformation sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        // ID
        DataSpaceParserGrammar.ExecutableIdContext executableTemplateQueryIdContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.executableId(), "id", sourceInformation);
        String id = executableTemplateQueryIdContext.VALID_STRING() != null ? executableTemplateQueryIdContext.VALID_STRING().getText() : executableTemplateQueryIdContext.DECIMAL() != null ? executableTemplateQueryIdContext.DECIMAL().getText() : executableTemplateQueryIdContext.INTEGER().getText();

        // Title
        DataSpaceParserGrammar.ExecutableTitleContext executableTitleContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.executableTitle(), "title", sourceInformation);
        String title = PureGrammarParserUtility.fromGrammarString(executableTitleContext.STRING().getText(), true);

        // Description (optional)
        DataSpaceParserGrammar.ExecutableDescriptionContext descriptionContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executableDescription(), "description", sourceInformation);
        String description = descriptionContext != null ? PureGrammarParserUtility.fromGrammarString(descriptionContext.STRING().getText(), true) : null;

        // executionContextKey
        DataSpaceParserGrammar.ExecutableExecutionContextKeyContext executionContextKeyContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executableExecutionContextKey(), "executionContextKey", sourceInformation);
        String executionContextKey = executionContextKeyContext != null ? PureGrammarParserUtility.fromGrammarString(executionContextKeyContext.STRING().getText(), true) : null;

        // query
        DataSpaceParserGrammar.ExecutableTemplateQueryContext queryContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.executableTemplateQuery(), "query", sourceInformation);
        executable.query = visitLambda(queryContext.combinedExpression());
        executable.id = id;
        executable.description = description;
        executable.title = title;
        executable.executionContextKey = executionContextKey;
        executable.sourceInformation = sourceInformation;
        executable.sampleValues = visitDataSpaceExecutableSampleValues(ctx);
        return executable;
    }

    private RelationElement visitDataSpaceExecutableSampleValues(DataSpaceParserGrammar.ExecutableContext ctx)
    {
        DataSpaceParserGrammar.ExecutableSampleValuesContext sampleValuesCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.executableSampleValues(), "sampleValues", this.walkerSourceInformation.getSourceInformation(ctx));
        if (sampleValuesCtx == null)
        {
            return null;
        }
        DataSpaceParserGrammar.EmbeddedDataContext embeddedDataCtx = sampleValuesCtx.embeddedData();
        String type = PureGrammarParserUtility.fromIdentifier(embeddedDataCtx.identifier());
        SourceInformation sourceInfo = this.walkerSourceInformation.getSourceInformation(embeddedDataCtx);
        if (!"Relation".equals(type))
        {
            throw new EngineException("Data space executable sampleValues must be a standalone Relation element (e.g. sampleValues: Relation #{ ... }#), got type '" + type + "'", sourceInfo, EngineErrorType.PARSER);
        }
        String content = HelperTestAssertionGrammarParser.extractIslandContent(embeddedDataCtx.embeddedDataContent());
        ParseTreeWalkerSourceInformation innerWalkerSourceInformation = HelperTestAssertionGrammarParser.buildIslandSourceInformation(embeddedDataCtx.ISLAND_OPEN(), this.walkerSourceInformation);
        return HelperTestAssertionGrammarParser.parseRelationElement(content, innerWalkerSourceInformation, sourceInfo);
    }

    private LambdaFunction visitLambda(DataSpaceParserGrammar.CombinedExpressionContext ctx)
    {
        DomainParser parser = new DomainParser();
        // prepare island grammar walker source information
        int startLine = ctx.getStart().getLine();
        int lineOffset = walkerSourceInformation.getLineOffset() + startLine - 1;
        // only add current walker source information column offset if this is the first line
        int columnOffset = (startLine == 1 ? walkerSourceInformation.getColumnOffset() : 0) + ctx.getStart().getCharPositionInLine();
        ParseTreeWalkerSourceInformation combineExpressionSourceInformation = new ParseTreeWalkerSourceInformation.Builder(walkerSourceInformation.getSourceId(), lineOffset, columnOffset).withReturnSourceInfo(this.walkerSourceInformation.getReturnSourceInfo()).build();
        String lambdaString = this.input.getText(new Interval(ctx.start.getStartIndex(), ctx.stop.getStopIndex()));
        ValueSpecification valueSpecification = parser.parseCombinedExpression(lambdaString, combineExpressionSourceInformation, this.context);
        if (valueSpecification instanceof LambdaFunction)
        {
            return (LambdaFunction) valueSpecification;
        }
        // NOTE: If the user just provides the body of the lambda, we will wrap a lambda around it
        // we might want to reconsider this behavior and throw error if this convenience causes any trouble
        LambdaFunction lambda = new LambdaFunction();
        lambda.body = new ArrayList<>();
        lambda.body.add(valueSpecification);
        lambda.parameters = new ArrayList<>();
        return lambda;
    }

    private DataSpaceDiagram visitDataSpaceDiagram(DataSpaceParserGrammar.DiagramContext ctx)
    {
        DataSpaceDiagram diagram = new DataSpaceDiagram();
        diagram.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        // Name
        DataSpaceParserGrammar.DiagramTitleContext executableTitleContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.diagramTitle(), "title", diagram.sourceInformation);
        diagram.title = PureGrammarParserUtility.fromGrammarString(executableTitleContext.STRING().getText(), true);

        // Description (optional)
        DataSpaceParserGrammar.DiagramDescriptionContext descriptionContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.diagramDescription(), "description", diagram.sourceInformation);
        diagram.description = descriptionContext != null ? PureGrammarParserUtility.fromGrammarString(descriptionContext.STRING().getText(), true) : null;

        // Path
        DataSpaceParserGrammar.DiagramPathContext pathContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.diagramPath(), "diagram", diagram.sourceInformation);
        diagram.diagram = new PackageableElementPointer(
                PureGrammarParserUtility.fromQualifiedName(pathContext.qualifiedName().packagePath() == null ? Collections.emptyList() : pathContext.qualifiedName().packagePath().identifier(), pathContext.qualifiedName().identifier())
        );
        diagram.diagram.sourceInformation = walkerSourceInformation.getSourceInformation(pathContext);

        return diagram;
    }

    private DataSpaceSupportInfo visitDataSpaceSupportInfo(DataSpaceParserGrammar.SupportInfoContext ctx)
    {
        if (ctx.supportCombinedInfo() != null)
        {
            DataSpaceParserGrammar.SupportCombinedInfoContext combinedInfoContext = ctx.supportCombinedInfo();
            DataSpaceSupportCombinedInfo supportInfo = new DataSpaceSupportCombinedInfo();
            supportInfo.sourceInformation = this.walkerSourceInformation.getSourceInformation(combinedInfoContext);

            // Documentation URL (optional)
            DataSpaceParserGrammar.SupportDocumentationUrlContext documentationUrlContext = PureGrammarParserUtility.validateAndExtractOptionalField(combinedInfoContext.supportDocumentationUrl(), "documentationUrl", supportInfo.sourceInformation);
            supportInfo.documentationUrl = documentationUrlContext != null ? PureGrammarParserUtility.fromGrammarString(documentationUrlContext.STRING().getText(), true) : null;

            // Emails (optional)
            DataSpaceParserGrammar.CombinedInfoEmailsContext emailsContext = PureGrammarParserUtility.validateAndExtractOptionalField(combinedInfoContext.combinedInfoEmails(), "emails", supportInfo.sourceInformation);
            supportInfo.emails = emailsContext != null ? ListIterate.collect(emailsContext.STRING(), val -> PureGrammarParserUtility.fromGrammarString(val.getText(), true)) : null;

            // Website (optional)
            DataSpaceParserGrammar.CombinedInfoWebsiteContext websiteContext = PureGrammarParserUtility.validateAndExtractOptionalField(combinedInfoContext.combinedInfoWebsite(), "website", supportInfo.sourceInformation);
            supportInfo.website = websiteContext != null ? PureGrammarParserUtility.fromGrammarString(websiteContext.STRING().getText(), true) : null;

            // FAQ URL (optional)
            DataSpaceParserGrammar.CombinedInfoFaqUrlContext faqUrlContext = PureGrammarParserUtility.validateAndExtractOptionalField(combinedInfoContext.combinedInfoFaqUrl(), "faqUrl", supportInfo.sourceInformation);
            supportInfo.faqUrl = faqUrlContext != null ? PureGrammarParserUtility.fromGrammarString(faqUrlContext.STRING().getText(), true) : null;

            // Support URL (optional)
            DataSpaceParserGrammar.CombinedInfoSupportUrlContext supportUrlContext = PureGrammarParserUtility.validateAndExtractOptionalField(combinedInfoContext.combinedInfoSupportUrl(), "supportUrl", supportInfo.sourceInformation);
            supportInfo.supportUrl = supportUrlContext != null ? PureGrammarParserUtility.fromGrammarString(supportUrlContext.STRING().getText(), true) : null;

            return supportInfo;

        }
        else if (ctx.supportEmail() != null)
        {
            DataSpaceParserGrammar.SupportEmailContext supportEmailContext = ctx.supportEmail();
            DataSpaceSupportEmail supportInfo = new DataSpaceSupportEmail();
            supportInfo.sourceInformation = this.walkerSourceInformation.getSourceInformation(supportEmailContext);

            // Documentation URL (optional)
            DataSpaceParserGrammar.SupportDocumentationUrlContext documentationUrlContext = PureGrammarParserUtility.validateAndExtractOptionalField(supportEmailContext.supportDocumentationUrl(), "documentationUrl", supportInfo.sourceInformation);
            supportInfo.documentationUrl = documentationUrlContext != null ? PureGrammarParserUtility.fromGrammarString(documentationUrlContext.STRING().getText(), true) : null;

            // Address
            DataSpaceParserGrammar.SupportEmailAddressContext supportEmailAddressContext = PureGrammarParserUtility.validateAndExtractRequiredField(supportEmailContext.supportEmailAddress(), "address", supportInfo.sourceInformation);
            supportInfo.address = PureGrammarParserUtility.fromGrammarString(supportEmailAddressContext.STRING().getText(), true);

            return supportInfo;
        }
        else if (ctx.supportFullInfo() != null)
        {
            return this.visitDataSpaceSupportFullInfo(ctx.supportFullInfo());
        }
        throw new UnsupportedOperationException("Can't parse unsupported support info");
    }

    private DataSpaceSupportFullInfo visitDataSpaceSupportFullInfo(DataSpaceParserGrammar.SupportFullInfoContext ctx)
    {
        DataSpaceSupportFullInfo full = new DataSpaceSupportFullInfo();
        full.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        DataSpaceParserGrammar.FullInfoDocumentationContext docCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.fullInfoDocumentation(), "documentation", full.sourceInformation);
        full.documentation = docCtx != null ? this.visitDataSpaceLink(docCtx.linkValue()) : null;

        DataSpaceParserGrammar.FullInfoWebsiteContext websiteCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.fullInfoWebsite(), "website", full.sourceInformation);
        full.website = websiteCtx != null ? this.visitDataSpaceLink(websiteCtx.linkValue()) : null;

        DataSpaceParserGrammar.FullInfoFaqUrlContext faqCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.fullInfoFaqUrl(), "faqUrl", full.sourceInformation);
        full.faqUrl = faqCtx != null ? this.visitDataSpaceLink(faqCtx.linkValue()) : null;

        DataSpaceParserGrammar.FullInfoSupportUrlContext supportCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.fullInfoSupportUrl(), "supportUrl", full.sourceInformation);
        full.supportUrl = supportCtx != null ? this.visitDataSpaceLink(supportCtx.linkValue()) : null;

        DataSpaceParserGrammar.FullInfoEmailsContext emailsCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.fullInfoEmails(), "emails", full.sourceInformation);
        full.emails = emailsCtx != null ? ListIterate.collect(emailsCtx.emailValue(), this::visitDataSpaceEmail) : null;

        DataSpaceParserGrammar.FullInfoExpertiseContext expertiseCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.fullInfoExpertise(), "expertise", full.sourceInformation);
        full.expertise = expertiseCtx != null ? ListIterate.collect(expertiseCtx.expertiseValue(), this::visitDataSpaceExpertise) : null;

        return full;
    }

    private DataSpaceLink visitDataSpaceLink(DataSpaceParserGrammar.LinkValueContext ctx)
    {
        DataSpaceLink link = new DataSpaceLink();
        link.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        DataSpaceParserGrammar.LinkLabelContext labelCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.linkLabel(), "label", link.sourceInformation);
        link.label = labelCtx != null ? PureGrammarParserUtility.fromGrammarString(labelCtx.STRING().getText(), true) : null;

        DataSpaceParserGrammar.LinkUrlContext urlCtx = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.linkUrl(), "url", link.sourceInformation);
        link.url = PureGrammarParserUtility.fromGrammarString(urlCtx.STRING().getText(), true);

        return link;
    }

    private DataSpaceEmail visitDataSpaceEmail(DataSpaceParserGrammar.EmailValueContext ctx)
    {
        DataSpaceEmail email = new DataSpaceEmail();
        email.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        DataSpaceParserGrammar.EmailTitleContext titleCtx = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.emailTitle(), "title", email.sourceInformation);
        email.title = PureGrammarParserUtility.fromGrammarString(titleCtx.STRING().getText(), true);

        DataSpaceParserGrammar.EmailAddressContext addressCtx = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.emailAddress(), "address", email.sourceInformation);
        email.address = PureGrammarParserUtility.fromGrammarString(addressCtx.STRING().getText(), true);

        return email;
    }

    private DataSpaceExpertise visitDataSpaceExpertise(DataSpaceParserGrammar.ExpertiseValueContext ctx)
    {
        DataSpaceExpertise expertise = new DataSpaceExpertise();
        expertise.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        DataSpaceParserGrammar.ExpertiseDescriptionContext descCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.expertiseDescription(), "description", expertise.sourceInformation);
        expertise.description = descCtx != null ? PureGrammarParserUtility.fromGrammarString(descCtx.STRING().getText(), true) : null;

        DataSpaceParserGrammar.ExpertiseExpertIdsContext idsCtx = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.expertiseExpertIds(), "expertIds", expertise.sourceInformation);
        expertise.expertIds = idsCtx != null ? ListIterate.collect(idsCtx.STRING(), val -> PureGrammarParserUtility.fromGrammarString(val.getText(), true)) : null;

        return expertise;
    }

    private List<TaggedValue> visitTaggedValues(DataSpaceParserGrammar.TaggedValuesContext ctx)
    {
        return ListIterate.collect(ctx.taggedValue(), taggedValueContext ->
        {
            TaggedValue taggedValue = new TaggedValue();
            TagPtr tagPtr = new TagPtr();
            taggedValue.tag = tagPtr;
            tagPtr.profile = PureGrammarParserUtility.fromQualifiedName(taggedValueContext.qualifiedName().packagePath() == null ? Collections.emptyList() : taggedValueContext.qualifiedName().packagePath().identifier(), taggedValueContext.qualifiedName().identifier());
            tagPtr.value = PureGrammarParserUtility.fromIdentifier(taggedValueContext.identifier());
            taggedValue.value = PureGrammarParserUtility.toCString(taggedValueContext.STRING().getText());
            taggedValue.tag.profileSourceInformation = this.walkerSourceInformation.getSourceInformation(taggedValueContext.qualifiedName());
            taggedValue.tag.sourceInformation = this.walkerSourceInformation.getSourceInformation(taggedValueContext.identifier());
            taggedValue.sourceInformation = this.walkerSourceInformation.getSourceInformation(taggedValueContext);
            return taggedValue;
        });
    }

    private List<StereotypePtr> visitStereotypes(DataSpaceParserGrammar.StereotypesContext ctx)
    {
        return ListIterate.collect(ctx.stereotype(), stereotypeContext ->
        {
            StereotypePtr stereotypePtr = new StereotypePtr();
            stereotypePtr.profile = PureGrammarParserUtility.fromQualifiedName(stereotypeContext.qualifiedName().packagePath() == null ? Collections.emptyList() : stereotypeContext.qualifiedName().packagePath().identifier(), stereotypeContext.qualifiedName().identifier());
            stereotypePtr.value = PureGrammarParserUtility.fromIdentifier(stereotypeContext.identifier());
            stereotypePtr.profileSourceInformation = this.walkerSourceInformation.getSourceInformation(stereotypeContext.qualifiedName());
            stereotypePtr.sourceInformation = this.walkerSourceInformation.getSourceInformation(stereotypeContext.identifier());
            return stereotypePtr;
        });
    }
}
