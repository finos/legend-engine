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

package org.finos.legend.engine.language.pure.grammar.from;

import org.antlr.v4.runtime.ANTLRErrorListener;
import org.antlr.v4.runtime.ANTLRErrorStrategy;
import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.atn.PredictionMode;
import org.antlr.v4.runtime.misc.ParseCancellationException;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * ANTLR's two-stage parse: SLL prediction first, and only on a syntax error a second, full LL parse with the
 * parser's own error handling, so errors are reported as with LL alone.
 */
public final class TwoStageParsing
{
    private TwoStageParsing()
    {
    }

    public static <P extends Parser, C extends ParserRuleContext> C parse(P parser, Function<? super P, ? extends C> rule)
    {
        List<ANTLRErrorListener> listeners = new ArrayList<>(parser.getErrorListeners());
        ANTLRErrorStrategy errorHandler = parser.getErrorHandler();
        parser.getInterpreter().setPredictionMode(PredictionMode.SLL);
        parser.removeErrorListeners();
        parser.setErrorHandler(new BailErrorStrategy());
        try
        {
            return rule.apply(parser);
        }
        catch (ParseCancellationException e)
        {
            parser.setErrorHandler(errorHandler);
            listeners.forEach(parser::addErrorListener);
            parser.getInterpreter().setPredictionMode(PredictionMode.LL);
            parser.reset();
            return rule.apply(parser);
        }
    }
}
