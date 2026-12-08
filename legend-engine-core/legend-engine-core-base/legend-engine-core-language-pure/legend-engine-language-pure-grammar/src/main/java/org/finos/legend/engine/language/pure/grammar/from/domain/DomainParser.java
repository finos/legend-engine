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

package org.finos.legend.engine.language.pure.grammar.from.domain;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.eclipse.collections.api.factory.Lists;
import org.finos.legend.engine.language.pure.grammar.from.DEPRECATED_SectionGrammarParser;
import org.finos.legend.engine.language.pure.grammar.from.ParseTreeWalkerSourceInformation;
import org.finos.legend.engine.language.pure.grammar.from.ParserErrorListener;
import org.finos.legend.engine.language.pure.grammar.from.PureGrammarParserContext;
import org.finos.legend.engine.language.pure.grammar.from.SourceCodeParserInfo;
import org.finos.legend.engine.language.pure.grammar.from.TwoStageParsing;
import org.finos.legend.engine.language.pure.grammar.from.antlr4.domain.DomainLexerGrammar;
import org.finos.legend.engine.language.pure.grammar.from.antlr4.domain.DomainParserGrammar;
import org.finos.legend.engine.language.pure.grammar.from.extension.PureGrammarParserExtensions;
import org.finos.legend.engine.protocol.pure.m3.SourceInformation;
import org.finos.legend.engine.protocol.pure.m3.PackageableElement;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.ImportAwareCodeSection;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.section.Section;
import org.finos.legend.engine.protocol.pure.m3.valuespecification.ValueSpecification;
import org.finos.legend.engine.protocol.pure.m3.valuespecification.constant.classInstance.ClassInstance;
import org.finos.legend.engine.protocol.pure.m3.function.LambdaFunction;
import org.finos.legend.engine.protocol.pure.dsl.graph.valuespecification.constant.classInstance.RootGraphFetchTree;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DomainParser implements DEPRECATED_SectionGrammarParser
{
    public static final String name = "Pure";

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public SourceCodeParserInfo getParserInfo(String code, SourceInformation sourceInformation, ParseTreeWalkerSourceInformation walkerSourceInformation)
    {
        return this.getParserInfo(code, sourceInformation, walkerSourceInformation, true);
    }

    private SourceCodeParserInfo getParserInfo(String code, SourceInformation sectionSourceInformation, ParseTreeWalkerSourceInformation walkerSourceInformation, boolean includeRootContext)
    {
        CharStream input = CharStreams.fromString(code);
        ParserErrorListener errorListener = new ParserErrorListener(walkerSourceInformation);
        DomainLexerGrammar lexer = new DomainLexerGrammar(input);
        lexer.removeErrorListeners();
        lexer.addErrorListener(errorListener);
        DomainParserGrammar parser = new DomainParserGrammar(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(errorListener);
        return new SourceCodeParserInfo(code, input, sectionSourceInformation, walkerSourceInformation, lexer, parser, includeRootContext ? TwoStageParsing.parse(parser, DomainParserGrammar::definition) : null);
    }

    @Override
    public Section parse(SourceCodeParserInfo sectionParserInfo, Consumer<PackageableElement> elementConsumer, PureGrammarParserContext parserContext)
    {
        ImportAwareCodeSection section = new ImportAwareCodeSection();
        section.parserName = this.getName();
        section.sourceInformation = sectionParserInfo.sourceInformation;
        DomainParseTreeWalker walker = new DomainParseTreeWalker(sectionParserInfo.walkerSourceInformation, parserContext, section);
        walker.visitDefinition((DomainParserGrammar.DefinitionContext) sectionParserInfo.rootContext, elementConsumer);
        return section;
    }

    public LambdaFunction parseLambda(String code, String sourceId, int lineOffset, int columnOffset, boolean returnSourceInfo)
    {
        return parseLambda(code, new PureGrammarParserContext(PureGrammarParserExtensions.fromAvailableExtensions()), sourceId, lineOffset, columnOffset, returnSourceInfo);
    }

    public LambdaFunction parseLambda(String code, PureGrammarParserContext parserContext, String sourceId, int lineOffset, int columnOffset, boolean returnSourceInfo)
    {
        ParseTreeWalkerSourceInformation lambdaWalkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(sourceId, lineOffset, columnOffset).withReturnSourceInfo(returnSourceInfo).build();
        String prefix = "function go():Any[*]{";
        String fullCode = prefix + code + "\n}";
        ParseTreeWalkerSourceInformation walkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(lambdaWalkerSourceInformation)
                // NOTE: as we prepend the lambda with this prefix, we need to subtract this prefix length from the column offset
                .withColumnOffset(lambdaWalkerSourceInformation.getColumnOffset() - prefix.length()).build();
        SourceCodeParserInfo sectionParserInfo = this.getParserInfo(fullCode, null, walkerSourceInformation, true);
        DomainParseTreeWalker walker = new DomainParseTreeWalker(walkerSourceInformation, parserContext, null);
        return (LambdaFunction) walker.concreteFunctionDefinition(((DomainParserGrammar.DefinitionContext) sectionParserInfo.rootContext).elementDefinition(0).functionDefinition());
    }

    public ValueSpecification parseCombinedExpression(String code, ParseTreeWalkerSourceInformation combinedExpressionWalkerSourceInformation, PureGrammarParserContext parserContext)
    {
        return parseCombinedExpression(code, combinedExpressionWalkerSourceInformation, parserContext, false);
    }

    // TODO PropertyBracketExpression is deprecated.  Remove method once all use has been addressed
    public ValueSpecification parseCombinedExpression(String code, ParseTreeWalkerSourceInformation combinedExpressionWalkerSourceInformation, PureGrammarParserContext parserContext, boolean allowPropertyBracketExpression)
    {
        List<String> typeParametersNames = new ArrayList<>();
        DomainParseTreeWalker.LambdaContext lambdaContext = new DomainParseTreeWalker.LambdaContext("");
        ParseTreeWalkerSourceInformation walkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(combinedExpressionWalkerSourceInformation).build();
        SourceCodeParserInfo sectionParserInfo = this.getParserInfo(code, null, walkerSourceInformation, false);
        DomainParseTreeWalker walker = new DomainParseTreeWalker(walkerSourceInformation, parserContext, allowPropertyBracketExpression);
        return walker.combinedExpression(TwoStageParsing.parse((DomainParserGrammar) sectionParserInfo.parser, DomainParserGrammar::combinedExpression), "line", typeParametersNames, lambdaContext, "", true, false);
    }

    public ValueSpecification parsePrimitiveValue(String code, ParseTreeWalkerSourceInformation serviceParamWalkerSourceInformation, PureGrammarParserContext parserContext)
    {
        List<String> typeParametersNames = new ArrayList<>();
        DomainParseTreeWalker.LambdaContext lambdaContext = new DomainParseTreeWalker.LambdaContext("");
        ParseTreeWalkerSourceInformation walkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(serviceParamWalkerSourceInformation).build();
        SourceCodeParserInfo sectionParserInfo = this.getParserInfo(code, null, walkerSourceInformation, false);
        DomainParseTreeWalker walker = new DomainParseTreeWalker(walkerSourceInformation, parserContext, false);
        return walker.primitiveValue(TwoStageParsing.parse((DomainParserGrammar) sectionParserInfo.parser, DomainParserGrammar::primitiveValue), "line", typeParametersNames, lambdaContext, "", true, false);
    }

    public RootGraphFetchTree parseGraphFetch(String input, String sourceId, int lineOffset, int columnOffset, boolean returnSourceInfo)
    {
        return (RootGraphFetchTree) ((ClassInstance) parseValueSpecification(input, sourceId, lineOffset, columnOffset, returnSourceInfo)).value;
    }

    public ValueSpecification parseValueSpecification(String input, String sourceId, int lineOffset, int columnOffset, boolean returnSourceInfo)
    {
        PureGrammarParserContext parserContext = new PureGrammarParserContext(PureGrammarParserExtensions.fromAvailableExtensions());
        ParseTreeWalkerSourceInformation lambdaWalkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(sourceId, lineOffset, columnOffset).withReturnSourceInfo(returnSourceInfo).build();
        String prefix = "function go():Any[*]{let x = ";
        String fullCode = prefix + input + ";}";
        ParseTreeWalkerSourceInformation walkerSourceInformation = new ParseTreeWalkerSourceInformation.Builder(lambdaWalkerSourceInformation)
                // NOTE: as we prepend the lambda with this prefix, we need to subtract this prefix length from the column offset
                .withColumnOffset(lambdaWalkerSourceInformation.getColumnOffset() - prefix.length()).build();
        SourceCodeParserInfo sectionParserInfo = this.getParserInfo(fullCode, null, walkerSourceInformation, true);
        DomainParseTreeWalker walker = new DomainParseTreeWalker(walkerSourceInformation, parserContext, null);
        return walker.combinedExpression(((DomainParserGrammar.DefinitionContext) sectionParserInfo.rootContext).elementDefinition(0).functionDefinition().codeBlock().programLine(0).letExpression().combinedExpression(), "", Lists.mutable.empty(), null, "", false, returnSourceInfo);
    }
}