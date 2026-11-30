package printscript.formatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import printscript.common.Version;
import printscript.lexer.LexerFactory;
import printscript.parser.ParserFactory;

class PrintScriptFormatterTest {

    // El formatter recibe sentencias: el test arma lexer y parser igual que el CLI.
    private String format(String source, FormattingRules rules) {
        var tokens = LexerFactory.create(new StringReader(source), Version.V1_1);
        var statements = ParserFactory.create(tokens, Version.V1_1);
        var writer = new StringWriter();
        new PrintScriptFormatter(rules).format(statements, writer);
        return writer.toString();
    }

    @Test
    void formatsWithAllSpacingRulesOn() {
        String source = "let     a:number=13*4\n;\nlet   b :string  =   \"hi\" ;";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        false,
                        1,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("let a : number = 13 * 4;\nlet b : string = \"hi\";", result);
    }

    @Test
    void formatsWithAllSpacingRulesOff() {
        String source = "let   a : number = 2 + 2 ;";
        var rules =
                new FormattingRules(
                        Optional.of(false),
                        Optional.of(false),
                        Optional.of(false),
                        Optional.of(false),
                        false,
                        1,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("let a:number=2 + 2;", result);
    }

    @Test
    void spaceBeforeColonOnlyAppliesBeforeNotAfter() {
        String source = "let a:number=5;";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(false),
                        Optional.of(false),
                        Optional.of(false),
                        false,
                        1,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("let a :number=5;", result);
    }

    @Test
    void spaceAfterAssignOnlyAppliesAfterNotBefore() {
        String source = "let a:number=5;";
        var rules =
                new FormattingRules(
                        Optional.of(false),
                        Optional.of(false),
                        Optional.of(false),
                        Optional.of(true),
                        false,
                        1,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("let a:number= 5;", result);
    }

    @Test
    void noBlankLinesAfterPrintlnWhenConfiguredToZero() {
        String source = "println(a);\nprintln(b);";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        false,
                        0,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("println(a);\nprintln(b);", result);
    }

    @Test
    void twoBlankLinesAfterPrintlnWhenConfiguredToTwo() {
        String source = "println(a);\nprintln(b);";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        false,
                        2,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("println(a);\n\n\nprintln(b);", result);
    }

    @Test
    void blankLinesAfterPrintlnDoNotApplyWhenPrecedingStatementIsNotPrintln() {
        String source = "let a: string = \"hi\";\nprintln(a);";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        false,
                        2,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals("let a : string = \"hi\";\nprintln(a);", result);
    }

    @Test
    void parenthesesNeverHaveSpaceAroundThemWhenNotConfigured() {
        String source = "println(\"hola\");";
        var rules = FormattingRules.defaults();

        String result = format(source, rules);

        assertEquals("println(\"hola\");", result);
    }

    @Test
    void ifBraceGoesOnNextLineWhenConfigured() {
        String source =
                "let something: boolean = true;\nif (something) {\nprintln(\"Entered if\");\n}";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        false,
                        1,
                        false,
                        2);

        String result = format(source, rules);

        assertEquals(
                "let something : boolean = true;\nif (something)\n{\n  println(\"Entered if\");\n}",
                result);
    }

    @Test
    void ifBraceStaysOnSameLineByDefault() {
        String source =
                "let something: boolean = true;\nif (something)\n{\nprintln(\"Entered if\");\n}";
        var rules = FormattingRules.defaults();

        String result = format(source, rules);

        assertEquals(
                "let something: boolean = true;\nif (something) {\n  println(\"Entered if\");\n}",
                result);
    }

    @Test
    void indentsNestedIfBlocksAccordingToConfiguredSize() {
        String source =
                "let something: boolean = true;\nif (something) {\nif (something) {\nprintln(\"Entered two ifs\");\n}\n}";
        var rules =
                new FormattingRules(
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        Optional.of(true),
                        false,
                        1,
                        true,
                        4);

        String result = format(source, rules);

        assertEquals(
                "let something : boolean = true;\nif (something) {\n    if (something) {\n        println(\"Entered two ifs\");\n    }\n}",
                result);
    }

    @Test
    void unconfiguredColonSpacingPreservesOriginalPerOccurrence() {
        String source = "let a:number = 1;\nlet b: number = 2;\nlet c : number = 3;";
        var rules = FormattingRules.defaults();

        String result = format(source, rules);

        assertEquals("let a:number = 1;\nlet b: number = 2;\nlet c : number = 3;", result);
    }

    @Test
    void singleSpaceSeparationForcesExactlyOneSpaceEverywhereIncludingParens() {
        String source = "let something:      string=\"a really cool thing\";\nprintln(something);";
        var rules =
                new FormattingRules(
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        true,
                        0,
                        true,
                        2);

        String result = format(source, rules);

        assertEquals(
                "let something : string = \"a really cool thing\";\nprintln ( something );",
                result);
    }

    @Test
    void stringWithDoubleQuotesIsWrittenWithSingleQuotes() {
        String source = "let s: string = 'dijo \"hola\"';";

        assertEquals(source, format(source, FormattingRules.defaults()));
    }

    @Test
    void stringWithoutDoubleQuotesIsNormalizedToDoubleQuotes() {
        assertEquals(
                "let s: string = \"hola\";",
                format("let s: string = 'hola';", FormattingRules.defaults()));
    }

    @Test
    void keepsParenthesesOnlyWhereThePrecedenceNeedsThem() {
        String source = "let x: number = (1 + 2) * 3 - (4 - 5) + (6 * 7);";

        assertEquals(
                "let x: number = (1 + 2) * 3 - (4 - 5) + 6 * 7;",
                format(source, FormattingRules.defaults()));
    }

    @Test
    void formatsIfElseWithAssignmentAndConstInsideTheBlocks() {
        String source =
                "let ok: boolean = true;\nif(ok){x=readInput(\"n\");}else{const y: string ="
                        + " readEnv(\"HOME\");}";

        assertEquals(
                "let ok: boolean = true;\nif (ok) {\n  x=readInput(\"n\");\n} else {\n  const y:"
                        + " string = readEnv(\"HOME\");\n}",
                format(source, FormattingRules.defaults()));
    }

    @Test
    void formatsDeclarationWithoutValueBooleansAndNegativeNumbers() {
        String source = "let a: number;\nlet b: number = -5 * 2;\nlet c: boolean = false;";

        assertEquals(source, format(source, FormattingRules.defaults()));
    }

    @Test
    void usesOneSpaceWhenTheOriginalPiecesWereOnDifferentLines() {
        assertEquals(
                "let a : number = 1;", format("let a\n: number = 1;", FormattingRules.defaults()));
    }

    @Test
    void refusesToFormatCodeWithSyntaxErrors() {
        assertThrows(
                IllegalArgumentException.class,
                () -> format("let x number = 5;", FormattingRules.defaults()));
    }
}
