// Copyright 2021 Goldman Sachs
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

package org.finos.legend.engine.language.pure.dsl.service.grammar.from;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.misc.Interval;
import org.eclipse.collections.api.block.function.Function3;
import org.eclipse.collections.impl.factory.Lists;
import org.eclipse.collections.impl.utility.ListIterate;
import org.finos.legend.engine.language.pure.dsl.service.grammar.from.extension.IServiceGrammarParserExtension;
import org.finos.legend.engine.language.pure.grammar.from.ParseTreeWalkerSourceInformation;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParserContext;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParserUtility;
import org.finos.legend.engine.language.pure.grammar.from.antlr4.ServiceParserGrammar;
import org.finos.legend.engine.language.pure.grammar.from.data.embedded.HelperEmbeddedDataGrammarParser;
import org.finos.legend.engine.language.pure.grammar.from.domain.DomainParser;
import org.finos.legend.engine.language.pure.grammar.from.extension.PureGrammarParserExtension;
import org.finos.legend.engine.language.pure.grammar.from.extension.PureGrammarParserExtensions;
import org.finos.legend.engine.language.pure.grammar.from.runtime.RuntimeParser;
import org.finos.legend.engine.language.pure.grammar.from.test.assertion.HelperTestAssertionGrammarParser;
import org.finos.legend.engine.protocol.pure.m3.SourceInformation;
import org.finos.legend.engine.protocol.pure.v1.model.context.EngineErrorType;
import org.finos.legend.engine.protocol.pure.v1.model.context.PackageableElementPointer;
import org.finos.legend.engine.protocol.pure.v1.model.context.PackageableElementType;
import org.finos.legend.engine.protocol.pure.v1.model.data.BaseDataResolver;
import org.finos.legend.engine.protocol.pure.v1.model.data.DataResolver;
import org.finos.legend.engine.protocol.pure.v1.model.data.ReferenceDataResolver;
import org.finos.legend.engine.protocol.pure.m3.PackageableElement;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.domain.ParameterValue;
import org.finos.legend.engine.protocol.pure.m3.extension.StereotypePtr;
import org.finos.legend.engine.protocol.pure.m3.extension.TagPtr;
import org.finos.legend.engine.protocol.pure.m3.extension.TaggedValue;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.runtime.Runtime;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.runtime.RuntimePointer;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.ImportAwareCodeSection;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.ConnectionTestData;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.DeploymentOwnership;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Execution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.KeyedExecutionParameter;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.KeyedSingleExecutionTest;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.MultiExecutionTest;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Ownership;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PostValidation;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PostValidationAssertion;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureMultiExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.PureSingleExecution;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.RuntimeComponents;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.Service;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.ServiceTest;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.ServiceTestSuite;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.ServiceTest_Legacy;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.SingleExecutionTest;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.TestContainer;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.TestData;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.ExecutionEnvironmentInstance;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.SingleExecutionParameters;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.MultiExecutionParameters;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.service.UserListOwnership;
import org.finos.legend.engine.protocol.pure.v1.model.test.assertion.TestAssertion;
import org.finos.legend.engine.protocol.pure.m3.valuespecification.ValueSpecification;
import org.finos.legend.engine.protocol.pure.m3.valuespecification.constant.classInstance.ClassInstance;
import org.finos.legend.engine.protocol.pure.m3.function.LambdaFunction;
import org.finos.legend.engine.protocol.pure.v1.model.valueSpecification.raw.classInstance.PureList;
import org.finos.legend.engine.shared.core.operational.errorManagement.EngineException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ServiceParseTreeWalker
{
    private final CharStream input;
    private final ParseTreeWalkerSourceInformation walkerSourceInformation;
    private final Consumer<PackageableElement> elementConsumer;
    private final ImportAwareCodeSection section;
    private final PureGrammarParserContext context;

    public ServiceParseTreeWalker(CharStream input, ParseTreeWalkerSourceInformation walkerSourceInformation, Consumer<PackageableElement> elementConsumer, ImportAwareCodeSection section, PureGrammarParserContext context)
    {
        this.input = input;
        this.walkerSourceInformation = walkerSourceInformation;
        this.elementConsumer = elementConsumer;
        this.section = section;
        this.context = context;
    }

    public void visit(ServiceParserGrammar.DefinitionContext ctx)
    {
        if (ctx.service() != null && !ctx.service().isEmpty())
        {
            this.section.imports = ListIterate.collect(ctx.imports().importStatement(), importCtx -> PureGrammarParserUtility.fromPath(importCtx.packagePath().identifier()));
            ctx.service().stream().map(this::visitService).peek(e -> this.section.elements.add(e.getPath())).forEach(this.elementConsumer);
        }
        if (ctx.execEnvs() != null && !ctx.execEnvs().isEmpty())
        {
            ctx.execEnvs().stream().map(this::visitExecutionEnvironment).peek(e -> this.section.elements.add(e.getPath())).forEach(this.elementConsumer);
        }
    }

    public Service visitService(ServiceParserGrammar.ServiceContext ctx)
    {
        Service service = new Service();
        service.name = PureGrammarParserUtility.fromIdentifier(ctx.qualifiedName().identifier());
        service._package = ctx.qualifiedName().packagePath() == null ? "" : PureGrammarParserUtility.fromPath(ctx.qualifiedName().packagePath().identifier());
        service.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        service.stereotypes = ctx.stereotypes() == null ? Lists.mutable.empty() : this.visitStereotypes(ctx.stereotypes());
        service.taggedValues = PureGrammarParserUtility.taggedValuesWithDocumentation(
                ctx.documentation() == null ? null : ctx.documentation().STRING().getSymbol(),
                ctx.taggedValues() == null ? Lists.mutable.empty() : this.visitTaggedValues(ctx.taggedValues()),
                this.walkerSourceInformation);

        // pattern
        ServiceParserGrammar.ServicePatternContext patternContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.servicePattern(), "pattern", service.sourceInformation);
        service.pattern = PureGrammarParserUtility.fromGrammarString(patternContext.STRING().getText(), true);
        // documentation
        ServiceParserGrammar.ServiceDocumentationContext documentationContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.serviceDocumentation(), "documentation", service.sourceInformation);
        service.documentation = PureGrammarParserUtility.fromGrammarString(documentationContext.STRING().getText(), true);
        // title
        ServiceParserGrammar.ServiceTitleContext titleContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceTitle(), "title", service.sourceInformation);
        service.title = titleContext != null ? PureGrammarParserUtility.fromGrammarString(titleContext.STRING().getText(), true) : null;
        // auto activate update flag (optional)
        ServiceParserGrammar.ServiceAutoActivateUpdatesContext autoActivateUpdatesContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceAutoActivateUpdates(), "autoActivateUpdates", service.sourceInformation);
        service.autoActivateUpdates = autoActivateUpdatesContext != null && Boolean.parseBoolean(autoActivateUpdatesContext.BOOLEAN().getText());
        // owners (optional)
        ServiceParserGrammar.ServiceOwnersContext ownersContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceOwners(), "owners", service.sourceInformation);
        service.owners = ownersContext != null && ownersContext.STRING() != null ? ListIterate.collect(ownersContext.STRING(), ownerCtx -> PureGrammarParserUtility.fromGrammarString(ownerCtx.getText(), true)) : new ArrayList<>();

        //Ownership (optional)
        ServiceParserGrammar.ServiceOwnershipContext ownershipContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceOwnership(), "ownership", service.sourceInformation);
        if (ownershipContext != null)
        {
            service.ownership = processOwnership(ownershipContext);
        }
        // execution
        ServiceParserGrammar.ServiceExecContext execContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.serviceExec(), "execution", service.sourceInformation);
        service.execution = this.visitExecution(execContext);
        // test suites
        // TODO: this should be marked required when every service is migrated
        ServiceParserGrammar.ServiceTestSuitesContext testSuitesContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceTestSuites(), "testSuites", service.sourceInformation);
        if (testSuitesContext != null)
        {
            service.testSuites = ListIterate.collect(testSuitesContext.serviceTestSuite(), this::visitServiceTestSuite);
        }
        // test
        ServiceParserGrammar.ServiceTestContext testContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceTest(), "test", service.sourceInformation);
        if (testContext != null)
        {
            service.test = this.visitTest(testContext);
        }
        // post validation
        ServiceParserGrammar.ServicePostValidationsContext postValidationsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.servicePostValidations(), "postValidation", service.sourceInformation);
        if (postValidationsContext != null)
        {
            service.postValidations = ListIterate.collect(postValidationsContext.postValidation(), this::visitPostValidation);
        }
        // mcpServer (optional)
        ServiceParserGrammar.ServiceMcpServerContext mcpServerContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceMcpServer(), "mcpServer", service.sourceInformation);
        service.mcpServer = mcpServerContext != null ? PureGrammarParserUtility.fromIdentifier(mcpServerContext.identifier()) : null;
        if (service.mcpServer != null)
        {
            if (!service.mcpServer.matches("[a-zA-Z_][a-zA-Z0-9_]*"))
            {
                throw new EngineException("Service mcpServer should be a valid identifier ([a-zA-Z_][a-zA-Z0-9_]*)", this.walkerSourceInformation.getSourceInformation(mcpServerContext), EngineErrorType.PARSER);
            }
        }
        // sampleQuestions (optional)
        ServiceParserGrammar.ServiceSampleQuestionsContext sampleQuestionsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceSampleQuestions(), "sampleQuestions", service.sourceInformation);
        service.sampleQuestions = sampleQuestionsContext != null ? ListIterate.collect(sampleQuestionsContext.STRING(), questionCtx -> PureGrammarParserUtility.fromGrammarString(questionCtx.getText(), true)) : null;
        return service;
    }

    private ServiceTestSuite visitServiceTestSuite(ServiceParserGrammar.ServiceTestSuiteContext ctx)
    {
        ServiceTestSuite serviceTestSuite = new ServiceTestSuite();
        serviceTestSuite.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);
        serviceTestSuite.id = PureGrammarParserUtility.fromIdentifier(ctx.identifier());

        ServiceParserGrammar.ServiceTestSuiteBodyContext body = ctx.serviceTestSuiteBody();
        if (body.PAREN_OPEN() != null)
        {
            // Flat (DataResolver-based) form
            visitServiceTestSuiteFlat(body, serviceTestSuite);
        }
        else
        {
            // Legacy brace form with data:[ connections:[...] ] and tests:[ ... ].
            ServiceParserGrammar.ServiceTestSuiteDataContext testSuiteDataContext = PureGrammarParserUtility.validateAndExtractOptionalField(body.serviceTestSuiteData(), "data", serviceTestSuite.sourceInformation);
            if (testSuiteDataContext != null)
            {
                serviceTestSuite.testData = visitServiceTestData(testSuiteDataContext);
            }

            ServiceParserGrammar.ServiceTestSuiteTestsContext testSuiteTestsContext = PureGrammarParserUtility.validateAndExtractRequiredField(body.serviceTestSuiteTests(), "tests", serviceTestSuite.sourceInformation);
            serviceTestSuite.tests = ListIterate.collect(testSuiteTestsContext.serviceTestBlock(), this::visitServiceTest);
        }

        return serviceTestSuite;
    }

    private void visitServiceTestSuiteFlat(ServiceParserGrammar.ServiceTestSuiteBodyContext body, ServiceTestSuite serviceTestSuite)
    {
        if (body.STRING() != null)
        {
            serviceTestSuite.doc = PureGrammarParserUtility.fromGrammarString(body.STRING().getText(), true);
        }

        TestData testData = new TestData();
        testData.sourceInformation = this.walkerSourceInformation.getSourceInformation(body);
        testData.serviceTestData = ListIterate.collect(body.serviceTestDataStatement(), this::visitServiceTestDataStatement);
        if (!testData.serviceTestData.isEmpty())
        {
            serviceTestSuite.testData = testData;
        }
        serviceTestSuite.tests = ListIterate.collect(body.serviceAtomicTest(), this::visitServiceAtomicTest);
    }

    private DataResolver visitServiceTestDataStatement(ServiceParserGrammar.ServiceTestDataStatementContext ctx)
    {
        if (ctx.baseDataResolver() != null)
        {
            return visitBaseDataResolver(ctx.baseDataResolver());
        }
        return visitReferenceDataResolver(ctx.referenceDataResolver());
    }

    private ReferenceDataResolver visitReferenceDataResolver(ServiceParserGrammar.ReferenceDataResolverContext ctx)
    {
        ReferenceDataResolver resolver = new ReferenceDataResolver();
        resolver.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);
        resolver.elementPointer = new PackageableElementPointer(
                (ctx.qualifiedName().packagePath() == null ? "" : (PureGrammarParserUtility.fromPath(ctx.qualifiedName().packagePath().identifier()) + "::")) + PureGrammarParserUtility.fromIdentifier(ctx.qualifiedName().identifier())
        );
        resolver.elementPointer.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx.qualifiedName());
        return resolver;
    }

    private BaseDataResolver visitBaseDataResolver(ServiceParserGrammar.BaseDataResolverContext ctx)
    {
        BaseDataResolver resolver = new BaseDataResolver();
        resolver.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);
        resolver.elementPointer = new PackageableElementPointer(
                (ctx.qualifiedName().packagePath() == null ? "" : (PureGrammarParserUtility.fromPath(ctx.qualifiedName().packagePath().identifier()) + "::")) + PureGrammarParserUtility.fromIdentifier(ctx.qualifiedName().identifier())
        );
        resolver.elementPointer.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx.qualifiedName());
        resolver.data = HelperEmbeddedDataGrammarParser.parseEmbeddedData(ctx.embeddedData(), this.walkerSourceInformation, this.context.getPureGrammarParserExtensions());
        return resolver;
    }

    private ServiceTest visitServiceAtomicTest(ServiceParserGrammar.ServiceAtomicTestContext ctx)
    {
        ServiceTest serviceTest = new ServiceTest();
        serviceTest.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);
        serviceTest.id = PureGrammarParserUtility.fromIdentifier(ctx.testId);
        if (ctx.doc != null)
        {
            serviceTest.doc = PureGrammarParserUtility.fromGrammarString(ctx.doc.getText(), true);
        }
        if (ctx.serviceTestParameter() != null && !ctx.serviceTestParameter().isEmpty())
        {
            serviceTest.parameters = ListIterate.collect(ctx.serviceTestParameter(), this::visitServiceTestParameter);
        }
        if (ctx.key != null && !ctx.key.isEmpty())
        {
            serviceTest.keys = ListIterate.collect(ctx.key, k -> PureGrammarParserUtility.fromGrammarString(k.getText(), true));
        }
        if (ctx.serializationFormat != null)
        {
            serviceTest.serializationFormat = PureGrammarParserUtility.fromIdentifier(ctx.serializationFormat);
        }

        SourceInformation embeddedSourceInfo = this.walkerSourceInformation.getSourceInformation(ctx.embeddedData());
        String embeddedType = PureGrammarParserUtility.fromIdentifier(ctx.embeddedData().identifier());
        TestAssertion assertion;
        if ("Relation".equals(embeddedType))
        {
            String content = org.finos.legend.engine.language.pure.grammar.from.test.assertion.HelperTestAssertionGrammarParser
                    .extractIslandContent(ctx.embeddedData().embeddedDataContent());
            ParseTreeWalkerSourceInformation innerWalkerSourceInformation = org.finos.legend.engine.language.pure.grammar.from.test.assertion.HelperTestAssertionGrammarParser
                    .buildIslandSourceInformation(ctx.embeddedData().ISLAND_OPEN(), this.walkerSourceInformation);
            org.finos.legend.engine.protocol.pure.v1.model.data.relation.RelationElement element =
                    org.finos.legend.engine.language.pure.grammar.from.test.assertion.HelperTestAssertionGrammarParser
                            .parseRelationElement(content, innerWalkerSourceInformation, embeddedSourceInfo);
            org.finos.legend.engine.protocol.pure.v1.model.test.assertion.EqualToRelation eq =
                    new org.finos.legend.engine.protocol.pure.v1.model.test.assertion.EqualToRelation();
            eq.id = "default";
            eq.expected = element;
            eq.sourceInformation = embeddedSourceInfo;
            assertion = eq;
        }
        else
        {
            org.finos.legend.engine.protocol.pure.v1.model.data.EmbeddedData embedded =
                    HelperEmbeddedDataGrammarParser.parseEmbeddedData(ctx.embeddedData(), this.walkerSourceInformation, this.context.getPureGrammarParserExtensions());
            assertion = buildAssertionFromEmbeddedData(embedded, embeddedSourceInfo);
        }
        serviceTest.assertions = Collections.singletonList(assertion);
        return serviceTest;
    }

    private TestAssertion buildAssertionFromEmbeddedData(org.finos.legend.engine.protocol.pure.v1.model.data.EmbeddedData embedded, SourceInformation sourceInfo)
    {
        if (embedded instanceof org.finos.legend.engine.protocol.pure.v1.model.data.relation.RelationElementsData)
        {
            org.finos.legend.engine.protocol.pure.v1.model.data.relation.RelationElementsData rel =
                    (org.finos.legend.engine.protocol.pure.v1.model.data.relation.RelationElementsData) embedded;
            if (rel.relationElements == null || rel.relationElements.size() != 1)
            {
                throw new EngineException("Service atomic test with '=> Relation #{...}#' expects exactly one relation element as the expected result",
                        sourceInfo, EngineErrorType.PARSER);
            }
            org.finos.legend.engine.protocol.pure.v1.model.test.assertion.EqualToRelation assertion =
                    new org.finos.legend.engine.protocol.pure.v1.model.test.assertion.EqualToRelation();
            assertion.id = "default";
            assertion.expected = rel.relationElements.get(0);
            assertion.sourceInformation = sourceInfo;
            return assertion;
        }
        if (embedded instanceof org.finos.legend.engine.protocol.pure.v1.model.data.ExternalFormatData)
        {
            org.finos.legend.engine.protocol.pure.v1.model.test.assertion.EqualToJson assertion =
                    new org.finos.legend.engine.protocol.pure.v1.model.test.assertion.EqualToJson();
            assertion.id = "default";
            assertion.expected = (org.finos.legend.engine.protocol.pure.v1.model.data.ExternalFormatData) embedded;
            assertion.sourceInformation = sourceInfo;
            return assertion;
        }
        throw new EngineException("Service atomic test '=> ...' expects Relation or ExternalFormat embedded data as the expected result; got: "
                + embedded.getClass().getSimpleName(), sourceInfo, EngineErrorType.PARSER);
    }

    private TestData visitServiceTestData(ServiceParserGrammar.ServiceTestSuiteDataContext ctx)
    {
        TestData testData = new TestData();

        testData.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);
        ServiceParserGrammar.ServiceTestConnectionsDataContext testConnectionsDataContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceTestConnectionsData(), "connections", testData.sourceInformation);
        if (testConnectionsDataContext != null)
        {
            testData.connectionsTestData = ListIterate.collect(testConnectionsDataContext.serviceTestConnectionData(), this::visitServiceTestConnectionData);
        }

        return testData;
    }

    private ConnectionTestData visitServiceTestConnectionData(ServiceParserGrammar.ServiceTestConnectionDataContext ctx)
    {
        ConnectionTestData connectionData = new ConnectionTestData();

        connectionData.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);
        connectionData.id = (ctx.qualifiedName().packagePath() == null ? "" : (PureGrammarParserUtility.fromPath(ctx.qualifiedName().packagePath().identifier()) + "::")) + PureGrammarParserUtility.fromIdentifier(ctx.qualifiedName().identifier());
        connectionData.data = HelperEmbeddedDataGrammarParser.parseEmbeddedData(ctx.embeddedData(), this.walkerSourceInformation, this.context.getPureGrammarParserExtensions());

        return connectionData;
    }

    private ServiceTest visitServiceTest(ServiceParserGrammar.ServiceTestBlockContext ctx)
    {
        ServiceTest serviceTest = new ServiceTest();

        serviceTest.sourceInformation = this.walkerSourceInformation.getSourceInformation(ctx);

        serviceTest.id = PureGrammarParserUtility.fromIdentifier(ctx.identifier());

        // serializationFormat
        ServiceParserGrammar.ServiceTestSerializationContext serializationFormatContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceTestSerialization(), "serializationFormat", serviceTest.sourceInformation);
        if (serializationFormatContext != null)
        {
            serviceTest.serializationFormat = PureGrammarParserUtility.fromIdentifier(serializationFormatContext.identifier());
        }

        // parameters
        ServiceParserGrammar.ServiceTestParametersContext testParametersContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceTestParameters(), "parameters", serviceTest.sourceInformation);
        if (testParametersContext != null)
        {
            serviceTest.parameters = ListIterate.collect(testParametersContext.serviceTestParameter(), this::visitServiceTestParameter);
        }

        //keys
        ServiceParserGrammar.KeysContext scopeContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.keys(), "keys", serviceTest.sourceInformation);
        serviceTest.keys = scopeContext != null && scopeContext.STRING() != null ? ListIterate.collect(scopeContext.STRING(), keyInScopeCtx -> PureGrammarParserUtility.fromGrammarString(keyInScopeCtx.getText(), true)) : new ArrayList<>();

        // asserts
        ServiceParserGrammar.ServiceTestAssertsContext testAssertsContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.serviceTestAsserts(), "asserts", serviceTest.sourceInformation);
        serviceTest.assertions = ListIterate.collect(testAssertsContext.serviceTestAssert(), this::visitServiceTestAsserts);

        return serviceTest;
    }

    private ParameterValue visitServiceTestParameter(ServiceParserGrammar.ServiceTestParameterContext ctx)
    {
        ParameterValue parameterValue = new ParameterValue();

        parameterValue.name = PureGrammarParserUtility.fromIdentifier(ctx.identifier());
        parameterValue.value = this.visitTestParameter(ctx.primitiveValue());

        return parameterValue;
    }

    private TestAssertion visitServiceTestAsserts(ServiceParserGrammar.ServiceTestAssertContext ctx)
    {
        TestAssertion testAssertion = HelperTestAssertionGrammarParser.parseTestAssertion(ctx.testAssertion(), this.walkerSourceInformation, this.context.getPureGrammarParserExtensions());
        testAssertion.id = PureGrammarParserUtility.fromIdentifier(ctx.identifier());

        return testAssertion;
    }

    private List<TaggedValue> visitTaggedValues(ServiceParserGrammar.TaggedValuesContext ctx)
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

    private List<StereotypePtr> visitStereotypes(ServiceParserGrammar.StereotypesContext ctx)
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

    private Ownership processOwnership(ServiceParserGrammar.ServiceOwnershipContext ownershipContext)
    {
        if (ownershipContext.deployment() != null)
        {
            DeploymentOwnership d = new DeploymentOwnership();
            d.identifier = PureGrammarParserUtility.fromGrammarString(ownershipContext.deployment().STRING().getText(), true);
            return d;
        }
        else if (ownershipContext.userList() != null)
        {
            UserListOwnership u = new UserListOwnership();
            u.users = ownershipContext.userList().STRING() != null ? ListIterate.collect(ownershipContext.userList().STRING(), ownerCtx -> PureGrammarParserUtility.fromGrammarString(ownerCtx.getText(), true)) : new ArrayList<>();
            return u;
        }
        else
        {
            throw new EngineException("Ownership type not valid ", this.walkerSourceInformation.getSourceInformation(ownershipContext), EngineErrorType.PARSER);
        }
    }

    private Execution visitExecution(ServiceParserGrammar.ServiceExecContext ctx)
    {
        if (ctx.singleExec() != null)
        {
            ServiceParserGrammar.SingleExecContext pureSingleExecContext = ctx.singleExec();
            PureSingleExecution pureSingleExecution = new PureSingleExecution();
            pureSingleExecution.sourceInformation = walkerSourceInformation.getSourceInformation(pureSingleExecContext);
            // function/query
            ServiceParserGrammar.ServiceFuncContext funcContext = PureGrammarParserUtility.validateAndExtractRequiredField(pureSingleExecContext.serviceFunc(), "query", pureSingleExecution.sourceInformation);
            pureSingleExecution.func = visitLambda(funcContext.combinedExpression());
            // mapping
            ServiceParserGrammar.ServiceMappingContext mappingContext = PureGrammarParserUtility.validateAndExtractOptionalField(pureSingleExecContext.serviceMapping(), "mapping", pureSingleExecution.sourceInformation);

            // runtime
            ServiceParserGrammar.ServiceRuntimeContext runtimeContext = PureGrammarParserUtility.validateAndExtractOptionalField(pureSingleExecContext.serviceRuntime(), "runtime", pureSingleExecution.sourceInformation);
            if (mappingContext != null && runtimeContext != null)
            {
                pureSingleExecution.mapping = PureGrammarParserUtility.fromQualifiedName(mappingContext.qualifiedName().packagePath() == null ? Collections.emptyList() : mappingContext.qualifiedName().packagePath().identifier(), mappingContext.qualifiedName().identifier());
                pureSingleExecution.mappingSourceInformation = walkerSourceInformation.getSourceInformation(mappingContext.qualifiedName());
                pureSingleExecution.runtime = this.visitRuntime(runtimeContext);
            }
            else if (mappingContext == null && runtimeContext == null)
            {
                pureSingleExecution.mapping = null;
                pureSingleExecution.runtime = null;
            }
            else
            {
                if (mappingContext == null)
                {
                    throw new EngineException("Field 'mapping' is required", pureSingleExecution.sourceInformation, EngineErrorType.PARSER);
                }
                else
                {
                    throw new EngineException("Field 'runtime' is required", pureSingleExecution.sourceInformation, EngineErrorType.PARSER);
                }
            }
            return pureSingleExecution;
        }
        else if (ctx.multiExec() != null)
        {
            ServiceParserGrammar.MultiExecContext pureMultiExecContext = ctx.multiExec();
            PureMultiExecution pureMultiExecution = new PureMultiExecution();
            pureMultiExecution.sourceInformation = walkerSourceInformation.getSourceInformation(pureMultiExecContext);
            // function/query
            ServiceParserGrammar.ServiceFuncContext funcContext = PureGrammarParserUtility.validateAndExtractRequiredField(pureMultiExecContext.serviceFunc(), "query", pureMultiExecution.sourceInformation);
            pureMultiExecution.func = visitLambda(funcContext.combinedExpression());
            // execution key
            ServiceParserGrammar.ExecKeyContext execKeyContext = PureGrammarParserUtility.validateAndExtractOptionalField(pureMultiExecContext.execKey(), "key", pureMultiExecution.sourceInformation);
            if (execKeyContext != null)
            {
                pureMultiExecution.executionKey = PureGrammarParserUtility.fromGrammarString(execKeyContext.STRING().getText(), true);
            }
            ServiceParserGrammar.ExecDefaultKeyContext execDefaultKeyContext = PureGrammarParserUtility.validateAndExtractOptionalField(pureMultiExecContext.execDefaultKey(), "defaultKey", pureMultiExecution.sourceInformation);
            if (execDefaultKeyContext != null)
            {
                pureMultiExecution.defaultKey = PureGrammarParserUtility.fromGrammarString(execDefaultKeyContext.STRING().getText(), true);
            }
            if (pureMultiExecContext.execParameter() != null && !pureMultiExecContext.execParameter().isEmpty())
            {
                // execution parameters (indexed by execution key)
                PureGrammarParserUtility.validateAndExtractRequiredField(pureMultiExecContext.execKey(), "key", pureMultiExecution.sourceInformation);
                pureMultiExecution.executionParameters = ListIterate.collect(pureMultiExecContext.execParameter(), this::visitKeyedExecutionParameter);
            }
            return pureMultiExecution;
        }
        else if (ctx.extensionExec() != null)
        {
            return visitExtensionExec(ctx.extensionExec());
        }
        throw new EngineException("Unknown execution type", walkerSourceInformation.getSourceInformation(ctx), EngineErrorType.PARSER);
    }

    private Execution visitExtensionExec(ServiceParserGrammar.ExtensionExecContext ctx)
    {
        String executionType = ctx.VALID_STRING().getText();
        SourceInformation sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        Map<String, Function3<String, ParseTreeWalkerSourceInformation, PureGrammarParserExtensions, Execution>> allParsers = getRegisteredExecutionParsers();
        Function3<String, ParseTreeWalkerSourceInformation, PureGrammarParserExtensions, Execution> parser = allParsers.get(executionType);
        if (parser == null)
        {
            String validTypes = allParsers.isEmpty()
                ? ""
                : ", " + allParsers.keySet().stream().sorted().map(t -> "'" + t + "'").collect(Collectors.joining(", "));
            throw new EngineException("Unknown execution type: " + executionType + ". Valid alternatives: ['Single', 'Multi'" + validTypes + "]", sourceInformation, EngineErrorType.PARSER);
        }
        String content = ctx.extensionExecContent().getText();
        int startLine = ctx.extensionExecContent().getStart().getLine();
        int lineOffset = walkerSourceInformation.getLineOffset() + startLine - 1;
        int columnOffset = (startLine == 1 ? walkerSourceInformation.getColumnOffset() : 0) + ctx.extensionExecContent().getStart().getCharPositionInLine();
        ParseTreeWalkerSourceInformation extensionWalkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(walkerSourceInformation.getSourceId(), lineOffset, columnOffset).withReturnSourceInfo(this.walkerSourceInformation.getReturnSourceInfo()).build();
        return parser.value(content, extensionWalkerSourceInformation, this.context.getPureGrammarParserExtensions());
    }

    private Map<String, Function3<String, ParseTreeWalkerSourceInformation, PureGrammarParserExtensions, Execution>> getRegisteredExecutionParsers()
    {
        Map<String, Function3<String, ParseTreeWalkerSourceInformation, PureGrammarParserExtensions, Execution>> allParsers = new java.util.LinkedHashMap<>();
        PureGrammarParserExtensions extensions = this.context.getPureGrammarParserExtensions();
        for (PureGrammarParserExtension extension : extensions.getExtensions())
        {
            if (extension instanceof IServiceGrammarParserExtension)
            {
                allParsers.putAll(((IServiceGrammarParserExtension) extension).getExtraServiceExecutionParsers());
            }
        }
        return allParsers;
    }

    private Runtime visitRuntime(ServiceParserGrammar.ServiceRuntimeContext serviceRuntimeContext)
    {
        if (serviceRuntimeContext.runtimePointer() != null)
        {
            RuntimePointer runtimePointer = new RuntimePointer();
            if (serviceRuntimeContext.runtimePointer().qualifiedName() != null)
            {
                runtimePointer.runtime = PureGrammarParserUtility.fromQualifiedName(serviceRuntimeContext.runtimePointer().qualifiedName().packagePath() == null ? Collections.emptyList() : serviceRuntimeContext.runtimePointer().qualifiedName().packagePath().identifier(), serviceRuntimeContext.runtimePointer().qualifiedName().identifier());
                runtimePointer.sourceInformation = walkerSourceInformation.getSourceInformation(serviceRuntimeContext.runtimePointer().qualifiedName());
            }
            return runtimePointer;
        }
        else if (serviceRuntimeContext.embeddedRuntime() != null)
        {
            StringBuilder embeddedRuntimeText = new StringBuilder();
            for (ServiceParserGrammar.EmbeddedRuntimeContentContext fragment : serviceRuntimeContext.embeddedRuntime().embeddedRuntimeContent())
            {
                embeddedRuntimeText.append(fragment.getText());
            }
            String embeddedRuntimeParsingText = embeddedRuntimeText.length() > 0 ? embeddedRuntimeText.substring(0, embeddedRuntimeText.length() - 2) : embeddedRuntimeText.toString();
            RuntimeParser runtimeParser = RuntimeParser.newInstance(this.context.getPureGrammarParserExtensions());
            // prepare island grammar walker source information
            int startLine = serviceRuntimeContext.embeddedRuntime().ISLAND_OPEN().getSymbol().getLine();
            int lineOffset = walkerSourceInformation.getLineOffset() + startLine - 1;
            // only add current walker source information column offset if this is the first line
            int columnOffset = (startLine == 1 ? walkerSourceInformation.getColumnOffset() : 0) + serviceRuntimeContext.embeddedRuntime().ISLAND_OPEN().getSymbol().getCharPositionInLine() + serviceRuntimeContext.embeddedRuntime().ISLAND_OPEN().getText().length();
            ParseTreeWalkerSourceInformation embeddedRuntimeWalkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(walkerSourceInformation.getSourceId(), lineOffset, columnOffset).withReturnSourceInfo(this.walkerSourceInformation.getReturnSourceInfo()).build();
            SourceInformation embeddedRuntimeSourceInformation = walkerSourceInformation.getSourceInformation(serviceRuntimeContext.embeddedRuntime());
            return runtimeParser.parseEmbeddedRuntime(embeddedRuntimeParsingText, embeddedRuntimeWalkerSourceInformation, embeddedRuntimeSourceInformation);
        }
        throw new UnsupportedOperationException();
    }

    private KeyedExecutionParameter visitKeyedExecutionParameter(ServiceParserGrammar.ExecParameterContext ctx)
    {
        KeyedExecutionParameter keyedExecutionParameter = new KeyedExecutionParameter();
        keyedExecutionParameter.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        // execution key value
        keyedExecutionParameter.key = PureGrammarParserUtility.fromGrammarString(ctx.execParameterSignature().STRING().getText(), true);
        // mapping
        ServiceParserGrammar.ServiceMappingContext mappingContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.serviceMapping(), "mapping", keyedExecutionParameter.sourceInformation);
        keyedExecutionParameter.mapping = PureGrammarParserUtility.fromQualifiedName(mappingContext.qualifiedName().packagePath() == null ? Collections.emptyList() : mappingContext.qualifiedName().packagePath().identifier(), mappingContext.qualifiedName().identifier());
        keyedExecutionParameter.mappingSourceInformation = walkerSourceInformation.getSourceInformation(mappingContext.qualifiedName());
        // runtime
        ServiceParserGrammar.ServiceRuntimeContext runtimeContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.serviceRuntime(), "runtime", keyedExecutionParameter.sourceInformation);
        keyedExecutionParameter.runtime = this.visitRuntime(runtimeContext);
        return keyedExecutionParameter;
    }

    private ServiceTest_Legacy visitTest(ServiceParserGrammar.ServiceTestContext ctx)
    {
        if (ctx.singleTest() != null)
        {
            ServiceParserGrammar.SingleTestContext singleTestContext = ctx.singleTest();
            SingleExecutionTest singleExecutionTest = new SingleExecutionTest();
            singleExecutionTest.sourceInformation = walkerSourceInformation.getSourceInformation(singleTestContext);
            // test data
            ServiceParserGrammar.TestDataContext testDataContext = PureGrammarParserUtility.validateAndExtractRequiredField(singleTestContext.testData(), "data", singleExecutionTest.sourceInformation);
            singleExecutionTest.data = PureGrammarParserUtility.fromGrammarString(testDataContext.STRING().getText(), true);
            // test asserts (optional)
            ServiceParserGrammar.TestAssertsContext assertsContext = PureGrammarParserUtility.validateAndExtractOptionalField(singleTestContext.testAsserts(), "asserts", singleExecutionTest.sourceInformation);
            singleExecutionTest.asserts = assertsContext != null ? ListIterate.collect(assertsContext.testAssert(), this::visitTestContainer) : new ArrayList<>();
            return singleExecutionTest;
        }
        else if (ctx.multiTest() != null)
        {
            ServiceParserGrammar.MultiTestContext multiTestContext = ctx.multiTest();
            MultiExecutionTest multiExecutionTest = new MultiExecutionTest();
            multiExecutionTest.sourceInformation = walkerSourceInformation.getSourceInformation(multiTestContext);
            // tests (indexed by execution key)
            multiExecutionTest.tests = ListIterate.collect(multiTestContext.multiTestElement(), this::visitKeyedSingleExecutionTest);
            return multiExecutionTest;
        }
        throw new UnsupportedOperationException();
    }

    private TestContainer visitTestContainer(ServiceParserGrammar.TestAssertContext ctx)
    {
        TestContainer testContainer = new TestContainer();
        testContainer.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        testContainer.parametersValues = this.visitTestParameters(ctx.testParameters());
        testContainer._assert = this.visitLambda(ctx.combinedExpression());
        return testContainer;
    }

    private List<ValueSpecification> visitTestParameters(ServiceParserGrammar.TestParametersContext ctx)
    {
        List<ValueSpecification> testParameters = ctx != null && ctx.testParam() != null ? ListIterate.collect(ctx.testParam(), this::visitParam) : null;
        return testParameters;
    }

    private ValueSpecification visitParam(ServiceParserGrammar.TestParamContext ctx)
    {
        if (ctx != null)
        {
            if (ctx.testListValueParam() != null)
            {
                List<ValueSpecification> paramValues = ListIterate.collect(ctx.testListValueParam().primitiveValue(), this::visitTestParameter);
                PureList param = new PureList();
                param.values = paramValues;
                param.sourceInformation = walkerSourceInformation.getSourceInformation(ctx.testListValueParam());
                return new ClassInstance("listInstance", param, param.sourceInformation);
            }
            else if (ctx.testSingleValueParam() != null)
            {
                return visitTestParameter(ctx.testSingleValueParam().primitiveValue());
            }
        }
        throw new UnsupportedOperationException();
    }

    private ValueSpecification visitTestParameter(ServiceParserGrammar.PrimitiveValueContext ctx)
    {
        DomainParser parser = new DomainParser();
        int startLine = ctx.getStart().getLine();
        int lineOffset = walkerSourceInformation.getLineOffset() + startLine - 1;
        int columnOffset = (startLine == 1 ? walkerSourceInformation.getColumnOffset() : 0) + ctx.getStart().getCharPositionInLine();
        ParseTreeWalkerSourceInformation serviceParamSourceInformation = new ParseTreeWalkerSourceInformation.Builder(walkerSourceInformation.getSourceId(), lineOffset, columnOffset).build();
        String parameter = this.input.getText(new Interval(ctx.start.getStartIndex(), ctx.stop.getStopIndex()));
        ValueSpecification valueSpecification = parser.parsePrimitiveValue(parameter, serviceParamSourceInformation, this.context);
        return valueSpecification;
    }

    private KeyedSingleExecutionTest visitKeyedSingleExecutionTest(ServiceParserGrammar.MultiTestElementContext ctx)
    {
        KeyedSingleExecutionTest keyedSingleExecutionTest = new KeyedSingleExecutionTest();
        keyedSingleExecutionTest.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        // execution key value
        keyedSingleExecutionTest.key = PureGrammarParserUtility.fromGrammarString(ctx.multiTestElementSignature().STRING().getText(), true);
        // test data
        ServiceParserGrammar.TestDataContext testDataContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.testData(), "data", keyedSingleExecutionTest.sourceInformation);
        keyedSingleExecutionTest.data = PureGrammarParserUtility.fromGrammarString(testDataContext.STRING().getText(), true);
        // test asserts (optional)
        ServiceParserGrammar.TestAssertsContext assertsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.testAsserts(), "asserts", keyedSingleExecutionTest.sourceInformation);
        keyedSingleExecutionTest.asserts = assertsContext != null ? ListIterate.collect(assertsContext.testAssert(), this::visitTestContainer) : new ArrayList<>();
        return keyedSingleExecutionTest;
    }

    private LambdaFunction visitLambda(ServiceParserGrammar.CombinedExpressionContext ctx)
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

    private PostValidation visitPostValidation(ServiceParserGrammar.PostValidationContext ctx)
    {
        PostValidation postValidation = new PostValidation();
        postValidation.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        // description
        ServiceParserGrammar.PostValidationDescriptionContext descriptionContext = PureGrammarParserUtility.validateAndExtractRequiredField(ctx.postValidationDescription(), "description", postValidation.sourceInformation);
        postValidation.description = PureGrammarParserUtility.fromGrammarString(descriptionContext.STRING().getText(), true);
        // parameters
        postValidation.parameters = ListIterate.collect(PureGrammarParserUtility.validateAndExtractRequiredField(ctx.postValidationParameters(), "params", postValidation.sourceInformation).combinedExpression(), this::visitLambda);
        // assertions
        postValidation.assertions = ListIterate.collect(PureGrammarParserUtility.validateAndExtractRequiredField(ctx.postValidationAssertions(), "assertions", postValidation.sourceInformation).postValidationAssertion(), this::visitPostValidationAssertion);
        return postValidation;
    }

    private PostValidationAssertion visitPostValidationAssertion(ServiceParserGrammar.PostValidationAssertionContext ctx)
    {
        PostValidationAssertion postValidationAssertion = new PostValidationAssertion();
        postValidationAssertion.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        postValidationAssertion.id = PureGrammarParserUtility.fromIdentifier(ctx.identifier());
        postValidationAssertion.assertion = visitLambda(ctx.combinedExpression());
        return postValidationAssertion;
    }

    //execution environment parsing
    private ExecutionEnvironmentInstance visitExecutionEnvironment(ServiceParserGrammar.ExecEnvsContext ctx)
    {
        ExecutionEnvironmentInstance execEnv = new ExecutionEnvironmentInstance();
        execEnv.name = PureGrammarParserUtility.fromIdentifier(ctx.qualifiedName().identifier());
        execEnv._package = ctx.qualifiedName().packagePath() == null ? "" : PureGrammarParserUtility.fromPath(ctx.qualifiedName().packagePath().identifier());
        execEnv.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        List<ServiceParserGrammar.ExecParamsContext> execEnvCtxList = PureGrammarParserUtility.validateRequiredListField(ctx.executions().execParams(), "executions", walkerSourceInformation.getSourceInformation(ctx.executions()));
        if (execEnvCtxList.stream().anyMatch(x -> x.singleExecEnv() != null))
        {
            execEnv.executionParameters = ListIterate.collect(execEnvCtxList, execEnvContext -> this.visitSingleExecutionParameters(execEnvContext.singleExecEnv()));
        }
        else if (execEnvCtxList.stream().anyMatch(x -> x.multiExecEnv() != null))
        {
            execEnv.executionParameters = ListIterate.collect(execEnvCtxList, execEnvContext -> this.visitMultiExecutionParameters(execEnvContext.multiExecEnv()));
        }
        else
        {
            throw new EngineException("Valid types for ExecutionEnvironment are: Single, Multi");
        }
        return execEnv;
    }

    private SingleExecutionParameters visitSingleExecutionParameters(ServiceParserGrammar.SingleExecEnvContext ctx)
    {
        SingleExecutionParameters singleExecParams = new SingleExecutionParameters();
        singleExecParams.sourceInformation = walkerSourceInformation.getSourceInformation(ctx);
        singleExecParams.key = PureGrammarParserUtility.fromIdentifier(ctx.identifier());
        if (singleExecParams.key.contains(" "))
        {
            throw new EngineException("Execution param key cannot contain spaces. Invalid Key: " + singleExecParams.key, singleExecParams.sourceInformation, EngineErrorType.PARSER);
        }
        ServiceParserGrammar.ServiceMappingContext mappingContext = PureGrammarParserUtility.validateAndExtractRequiredField(Collections.singletonList(ctx.serviceMapping()), "mapping", singleExecParams.sourceInformation);
        singleExecParams.mapping = PureGrammarParserUtility.fromQualifiedName(mappingContext.qualifiedName().packagePath() == null ? Collections.emptyList() : mappingContext.qualifiedName().packagePath().identifier(), mappingContext.qualifiedName().identifier());
        singleExecParams.mappingSourceInformation = walkerSourceInformation.getSourceInformation(mappingContext.qualifiedName());
        // runtime
        ServiceParserGrammar.ServiceRuntimeContext runtimeContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceRuntime(), "runtime", singleExecParams.sourceInformation);
        if (runtimeContext != null)
        {
            singleExecParams.runtime = this.visitRuntime(runtimeContext);
        }
        ServiceParserGrammar.ServiceRuntimeComponentsContext serviceRuntimeComponentsContext = PureGrammarParserUtility.validateAndExtractOptionalField(ctx.serviceRuntimeComponents(), "runtimeComponents", singleExecParams.sourceInformation);
        if (serviceRuntimeComponentsContext != null)
        {
            singleExecParams.runtimeComponents = this.visitRuntimeComponents(serviceRuntimeComponentsContext);
        }
        return singleExecParams;
    }

    private MultiExecutionParameters visitMultiExecutionParameters(ServiceParserGrammar.MultiExecEnvContext ctx)
    {
        MultiExecutionParameters multiExecParams = new MultiExecutionParameters();
        multiExecParams.masterKey = PureGrammarParserUtility.fromIdentifier(ctx.identifier());
        List<ServiceParserGrammar.SingleExecEnvContext> singleExecCtxList = PureGrammarParserUtility.validateRequiredListField(ctx.singleExecEnv(), "executions", walkerSourceInformation.getSourceInformation(ctx));
        multiExecParams.singleExecutionParameters = ListIterate.collect(singleExecCtxList, this::visitSingleExecutionParameters);
        return multiExecParams;
    }

    private RuntimeComponents visitRuntimeComponents(ServiceParserGrammar.ServiceRuntimeComponentsContext ctx)
    {
        RuntimeComponents runtimeComponents = new RuntimeComponents();

        ServiceParserGrammar.ComponentRuntimeContext componentRuntime = ctx.componentRuntime().get(0);
        ServiceParserGrammar.ComponentClassContext componentClass = ctx.componentClass().get(0);
        ServiceParserGrammar.ComponentBindingContext componentBinding = ctx.componentBinding().get(0);
        RuntimePointer runtimePtr = new RuntimePointer();
        runtimePtr.runtime = PureGrammarParserUtility.fromQualifiedName(componentRuntime.runtimePointer().qualifiedName().packagePath() == null ? Collections.emptyList() : componentRuntime.runtimePointer().qualifiedName().packagePath().identifier(), componentRuntime.runtimePointer().qualifiedName().identifier());
        runtimePtr.sourceInformation = walkerSourceInformation.getSourceInformation(componentRuntime);
        PackageableElementPointer bindingPtr = new PackageableElementPointer();
        bindingPtr.type = PackageableElementType.BINDING;
        bindingPtr.path = PureGrammarParserUtility.fromQualifiedName(componentBinding.qualifiedName().packagePath() == null ? Collections.emptyList() : componentBinding.qualifiedName().packagePath().identifier(), componentBinding.qualifiedName().identifier());
        bindingPtr.sourceInformation = walkerSourceInformation.getSourceInformation(componentBinding);

        PackageableElementPointer classPtr = new PackageableElementPointer();
        classPtr.type = PackageableElementType.CLASS;
        classPtr.path = PureGrammarParserUtility.fromQualifiedName(componentClass.qualifiedName().packagePath() == null ? Collections.emptyList() : componentClass.qualifiedName().packagePath().identifier(), componentClass.qualifiedName().identifier());
        classPtr.sourceInformation = walkerSourceInformation.getSourceInformation(componentClass);

        runtimeComponents.clazz = classPtr;
        runtimeComponents.binding = bindingPtr;
        runtimeComponents.runtime = runtimePtr;
        return runtimeComponents;
    }
}
