package printscript.formatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import printscript.common.Version;
import printscript.lexer.LexerFactory;
import printscript.parser.ParserFactory;

// Mismo formato que el TCK: src/test/resources/cases/<versión>/<caso>/ con input.ps, expected.ps
// y, si el caso necesita reglas, config.json (sin config se usan las reglas por defecto).
// Cada carpeta es un test, corrido con la versión de su carpeta padre: para agregar un caso
// alcanza con crear la carpeta.
class FormatterCasesTest {

    static Stream<Arguments> cases() throws IOException, URISyntaxException {
        Path root = Path.of(FormatterCasesTest.class.getResource("/cases").toURI());
        List<Arguments> cases = new ArrayList<>();
        for (Version version : Version.values()) {
            Path versionFolder = root.resolve(version.label());
            if (!Files.isDirectory(versionFolder)) {
                continue;
            }
            try (Stream<Path> folders = Files.list(versionFolder)) {
                folders.sorted()
                        .forEach(
                                folder ->
                                        cases.add(
                                                Arguments.of(
                                                        version.label(),
                                                        versionFolder.relativize(folder).toString(),
                                                        folder)));
            }
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "version {0} - {1}")
    @MethodSource("cases")
    void formatsAsExpected(String version, String name, Path folder) throws IOException {
        assertEquals(read(folder.resolve("expected.ps")), format(folder, Version.from(version)));
    }

    // Un error de sintaxis no es un caso de "entrada → salida": se prueba aparte.
    @Test
    void refusesToFormatCodeWithSyntaxErrors() {
        var tokens = LexerFactory.create(new StringReader("let x number = 5;"), Version.V1_1);
        var statements = ParserFactory.create(tokens, Version.V1_1);
        var formatter = new PrintScriptFormatter(FormattingRules.defaults());

        assertThrows(
                IllegalArgumentException.class,
                () -> formatter.format(statements, new StringWriter()));
    }

    private static String format(Path folder, Version version) throws IOException {
        FormattingRules rules = rulesFor(folder.resolve("config.json"));
        try (Reader source =
                Files.newBufferedReader(folder.resolve("input.ps"), StandardCharsets.UTF_8)) {
            var tokens = LexerFactory.create(source, version);
            var statements = ParserFactory.create(tokens, version);
            var out = new StringWriter();
            FormatterFactory.create(rules, version).format(statements, out);
            return out.toString();
        }
    }

    private static FormattingRules rulesFor(Path config) throws IOException {
        if (!Files.exists(config)) {
            return FormattingRules.defaults();
        }
        try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
            return new FormattingRulesLoader().load(reader);
        }
    }

    // En Windows git puede dejar los archivos con \r\n, y los editores agregan un salto al final:
    // se normalizan para comparar solo el contenido.
    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
    }
}
