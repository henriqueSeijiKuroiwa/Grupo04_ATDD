package com.facens.grupo04_atdd;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guarda a regra da arquitetura hexagonal nos módulos novos da AF:
 * {@code domain} e {@code application} não conhecem framework, HTTP, JPA nem mensageria.
 * Só os {@code adapter} (e o {@code config}, que liga tudo) podem importar essas tecnologias.
 */
class ArquiteturaHexagonalTest {

    private static final Path RAIZ = Path.of("src/main/java/com/facens/grupo04_atdd");

    /** Módulos organizados em ports & adapters. */
    private static final List<String> MODULOS_HEXAGONAIS = List.of("classificacao", "treinamento");

    private static final List<String> IMPORTS_PROIBIDOS = List.of(
            "import org.springframework",
            "import jakarta.persistence",
            "import com.fasterxml.jackson",
            "import org.springframework.web.client.RestClient",
            "import org.springframework.amqp");

    @Test
    void dominioEAplicacaoNaoDependemDeFrameworks() {
        List<String> violacoes = MODULOS_HEXAGONAIS.stream()
                .flatMap(modulo -> Stream.of(RAIZ.resolve(modulo).resolve("domain"), RAIZ.resolve(modulo).resolve("application")))
                .flatMap(ArquiteturaHexagonalTest::arquivosJava)
                .flatMap(arquivo -> linhas(arquivo)
                        .filter(linha -> IMPORTS_PROIBIDOS.stream().anyMatch(linha::startsWith))
                        .map(linha -> RAIZ.relativize(arquivo) + " -> " + linha))
                .toList();

        assertTrue(violacoes.isEmpty(), "Domínio/aplicação acoplados a tecnologia:\n" + String.join("\n", violacoes));
    }

    @Test
    void cadaModuloHexagonalTemPortasEAdapters() {
        for (String modulo : MODULOS_HEXAGONAIS) {
            Path base = RAIZ.resolve(modulo);
            for (String pasta : List.of("domain", "application/port/in", "application/port/out", "application/service",
                    "adapter/in/web", "adapter/out")) {
                assertTrue(Files.isDirectory(base.resolve(pasta)), modulo + " deveria ter " + pasta);
            }
        }
    }

    private static Stream<Path> arquivosJava(Path pasta) {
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
