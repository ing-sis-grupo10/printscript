package printscript.lexer;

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
import printscript.common.result.Failure;
import printscript.common.result.Result;
import printscript.common.result.Success;
import printscript.common.token.Position;
import printscript.common.token.Token;

// Mismo formato que el TCK: src/test/resources/cases/<versión>/<caso>/ con input.ps y expected.txt.
// expected.txt tiene un token por línea: "fila:columna TIPO valor" (desde 1, como un editor),
// o "fila:columna ERROR mensaje" si el lexer no reconoce algo. Cada carpeta es un test, corrido
// con la versión de su carpeta padre.
class LexerCasesTest {

    static Stream<Arguments> cases() throws IOException, URISyntaxException {
        Path root = Path.of(LexerCasesTest.class.getResource("/cases").toURI());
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
    void tokenizesAsExpected(String version, String name, Path folder) throws IOException {
        assertEquals(read(folder.resolve("expected.txt")), tokenize(folder, Version.from(version)));
    }

    private static String tokenize(Path folder, Version version) throws IOException {
        List<String> lines = new ArrayList<>();
        try (Reader source =
                Files.newBufferedReader(folder.resolve("input.ps"), StandardCharsets.UTF_8)) {
            var lexer = LexerFactory.create(source, version);
            while (lexer.hasNext()) {
                lines.add(describe(lexer.next()));
            }
        }
        return String.join("\n", lines);
    }

    private static String describe(Result<Token> result) {
        return switch (result) {
            case Success<Token> success -> describe(success.value());
            case Failure<Token> failure -> {
                Diagnostic error = failure.diagnostics().get(0);
                yield position(error.span().start()) + " ERROR " + error.message();
            }
        };
    }

    private static String describe(Token token) {
        String value = token.value().isEmpty() ? "" : " " + token.value();
        return position(token.span().start()) + " " + token.type() + value;
    }

    private static String position(Position position) {
        return (position.line() + 1) + ":" + (position.column() + 1);
    }

    // En Windows git puede dejar los archivos con \r\n, y los editores agregan un salto al final:
    // se normalizan para comparar solo el contenido.
    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
    }
}
