lexer grammar CodeLexerGrammar;

import CoreFragmentGrammar;

fragment ParserPrefix:             '\n###';

SECTION_START:                      ParserPrefix ValidString;
NON_HASH:                           ~[#\n]+ | '\n';
HASH:                               '#';


// --------------------------------------- INVALID -------------------------------------------

INVALID:                                    Invalid;
