package printscript.interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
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
import printscript.common.result.Result;
import printscript.interpreter.runtime.FixedInputSource;
import printscript.interpreter.runtime.InputSource;
import printscript.lexer.LexerFactory;
import printscript.parser.ParserFactory;

// Mismo formato que el TCK: src/test/resources/cases/<versión>/<caso>/ con input.ps, expected.txt
// y, si el programa usa readInput, inputs.txt (un valor por línea).
// expected.txt tiene, en el orden en que ocurren, lo que imprime el programa y los errores
// (como "[ERROR] mensaje"). Cada carpeta es un test, corrido con la versión de su carpeta padre.
class InterpreterCasesTest {

    static Stream<Arguments> cases() throws IOException, URISyntaxException {
        Path root = Path.of(InterpreterCasesTest.class.getResource("/cases").toURI());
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
    void runsAsExpected(String version, String name, Path folder) throws IOException {
        assertEquals(read(folder.resolve("expected.txt")), run(folder, Version.from(version)));
    }

    // Ejecuta el programa y junta lo impreso y los errores en el orden en que ocurren.
    private static String run(Path folder, Version version) throws IOException {
        var printed = new ByteArrayOutputStream();
        var out = new PrintStream(printed, true, StandardCharsets.UTF_8);
        List<String> lines = new ArrayList<>();
        try (Reader source =
                Files.newBufferedReader(folder.resolve("input.ps"), StandardCharsets.UTF_8)) {
            var tokens = LexerFactory.create(source, version);
            var statements = ParserFactory.create(tokens, version);
            var interpreter =
                    InterpreterFactory.create(
                            statements, version, out, inputsFor(folder.resolve("inputs.txt")));
            while (interpreter.hasNext()) {
                Result<Statement> result = interpreter.next();
                lines.addAll(printed.toString(StandardCharsets.UTF_8).lines().toList());
                printed.reset();
                if (result instanceof Failure<Statement> failure) {
                    failure.diagnostics()
                            .forEach(d -> lines.add("[" + d.severity() + "] " + d.message()));
                }
            }
        }
        return String.join("\n", lines);
    }

    private static InputSource inputsFor(Path inputs) throws IOException {
        if (!Files.exists(inputs)) {
            return new FixedInputSource(List.of());
        }
        return new FixedInputSource(Files.readAllLines(inputs, StandardCharsets.UTF_8));
    }

    // En Windows git puede dejar los archivos con \r\n, y los editores agregan un salto al final:
    // se normalizan para comparar solo el contenido.
    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
    }
}
