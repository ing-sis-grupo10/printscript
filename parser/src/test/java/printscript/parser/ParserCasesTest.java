package printscript.parser;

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
import printscript.ast.Statement;
import printscript.common.Version;
import printscript.common.result.Failure;
import printscript.common.result.Success;
import printscript.lexer.LexerFactory;

// Mismo formato que el TCK: src/test/resources/cases/<versión>/<caso>/ con input.ps y expected.txt.
// expected.txt tiene, en orden, el árbol de cada sentencia (dibujado por AstPrinter) o
// "[ERROR] mensaje" si la sentencia no se pudo parsear. Cada carpeta es un test, corrido con la
// versión de su carpeta padre.
class ParserCasesTest {

    static Stream<Arguments> cases() throws IOException, URISyntaxException {
        Path root = Path.of(ParserCasesTest.class.getResource("/cases").toURI());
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
    void parsesAsExpected(String version, String name, Path folder) throws IOException {
        assertEquals(read(folder.resolve("expected.txt")), parse(folder, Version.from(version)));
    }

    private static String parse(Path folder, Version version) throws IOException {
        List<String> lines = new ArrayList<>();
        try (Reader source =
                Files.newBufferedReader(folder.resolve("input.ps"), StandardCharsets.UTF_8)) {
            var tokens = LexerFactory.create(source, version);
            var parser = ParserFactory.create(tokens, version);
            while (parser.hasNext()) {
                switch (parser.next()) {
                    case Success<Statement> success ->
                            lines.addAll(AstPrinter.print(success.value()));
                    case Failure<Statement> failure ->
                            failure.diagnostics().forEach(d -> lines.add("[ERROR] " + d.message()));
                }
            }
        }
        return String.join("\n", lines);
    }

    // En Windows git puede dejar los archivos con \r\n, y los editores agregan un salto al final:
    // se normalizan para comparar solo el contenido.
    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
    }
}
