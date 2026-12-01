package printscript.analyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import printscript.common.Version;
import printscript.common.result.Diagnostic;
import printscript.lexer.LexerFactory;
import printscript.parser.ParserFactory;

// Mismo formato que el TCK: src/test/resources/cases/<versión>/<caso>/ con input.ps, expected.txt
// y, si el caso necesita reglas, config.json (sin config se usan las reglas por defecto).
// expected.txt tiene un diagnóstico por línea, en orden: "[WARNING] mensaje" o "[ERROR] mensaje"
// (vacío si el código está limpio). Cada carpeta es un test, corrido con la versión de su carpeta.
class AnalyzerCasesTest {

    static Stream<Arguments> cases() throws IOException, URISyntaxException {
        Path root = Path.of(AnalyzerCasesTest.class.getResource("/cases").toURI());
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
    void reportsExpectedDiagnostics(String version, String name, Path folder) throws IOException {
        assertEquals(read(folder.resolve("expected.txt")), analyze(folder, Version.from(version)));
    }

    private static String analyze(Path folder, Version version) throws IOException {
        AnalyzerRules rules = rulesFor(folder.resolve("config.json"));
        List<String> lines = new ArrayList<>();
        try (Reader source =
                Files.newBufferedReader(folder.resolve("input.ps"), StandardCharsets.UTF_8)) {
            var tokens = LexerFactory.create(source, version);
            var statements = ParserFactory.create(tokens, version);
            var analyzer = new PrintScriptAnalyzer(statements, rules);
            while (analyzer.hasNext()) {
                for (Diagnostic d : analyzer.next()) {
                    lines.add("[" + d.severity() + "] " + d.message());
                }
            }
        }
        return String.join("\n", lines);
    }

    private static AnalyzerRules rulesFor(Path config) throws IOException {
        if (!Files.exists(config)) {
            return AnalyzerRules.defaults();
        }
        try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
            return new AnalyzerRulesLoader().load(reader);
        }
    }

    // En Windows git puede dejar los archivos con \r\n, y los editores agregan un salto al final:
    // se normalizan para comparar solo el contenido.
    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
    }
}
