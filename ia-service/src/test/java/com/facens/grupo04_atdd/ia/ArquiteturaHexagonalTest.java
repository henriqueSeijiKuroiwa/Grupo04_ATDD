package com.facens.grupo04_atdd.ia;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra da arquitetura hexagonal no ia-service: domain e application não importam
 * Spring, Spring AI (ChatClient), HTTP, JPA nem Jackson. Só adapters e config.
 */
class ArquiteturaHexagonalTest {

    private static final Path MODULO = Path.of("src/main/java/com/facens/grupo04_atdd/ia/orientacao");

    private static final List<String> IMPORTS_PROIBIDOS = List.of(
            "import org.springframework", "import jakarta.persistence", "import com.fasterxml.jackson");

    @Test
    void dominioEAplicacaoNaoDependemDeFrameworks() throws IOException {
        List<String> violacoes;
        try (Stream<Path> arquivos = Stream.of(MODULO.resolve("domain"), MODULO.resolve("application"))
                .flatMap(ArquiteturaHexagonalTest::java)) {
            violacoes = arquivos.flatMap(a -> linhas(a)
                            .filter(l -> IMPORTS_PROIBIDOS.stream().anyMatch(l::startsWith))
                            .map(l -> MODULO.relativize(a) + " -> " + l))
                    .toList();
        }
        assertTrue(violacoes.isEmpty(), String.join("\n", violacoes));
    }

    private static Stream<Path> java(Path pasta) {
        try {
            return Files.walk(pasta).filter(p -> p.toString().endsWith(".java")).toList().stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Stream<String> linhas(Path arquivo) {
        try {
            return Files.readAllLines(arquivo).stream().map(String::trim);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
