package com.facens.grupo04_atdd.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Sobe um "core-service" falso (HttpServer do JDK) e verifica que o gateway
 * encaminha as rotas públicas para ele, preservando caminho, método e status.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class GatewayRoutesTest {

    private static final HttpServer CORE_FALSO = iniciarCoreFalso();

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void apontarParaCoreFalso(DynamicPropertyRegistry registry) {
        registry.add("CORE_URL", () -> "http://localhost:" + CORE_FALSO.getAddress().getPort());
    }

    @AfterAll
    static void pararCoreFalso() {
        CORE_FALSO.stop(0);
    }

    @Test
    void deveEncaminharApiParaOCoreService() {
        client.get().uri("/api/alunos/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("core:GET /api/alunos/1");
    }

    @Test
    void devePreservarMetodoEStatusDoServicoDeDestino() {
        client.post().uri("/api/matriculas")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class).isEqualTo("core:POST /api/matriculas");
    }

    @Test
    void deveEncaminharSwaggerParaOCoreService() {
        client.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("core:GET /v3/api-docs");
    }

    @Test
    void deveResponder404ParaCaminhoSemRota() {
        client.get().uri("/rota-inexistente")
                .exchange()
                .expectStatus().isNotFound();
    }

    private static HttpServer iniciarCoreFalso() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                String metodo = exchange.getRequestMethod();
                byte[] corpo = ("core:" + metodo + " " + exchange.getRequestURI().getPath())
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders("POST".equals(metodo) ? 201 : 200, corpo.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(corpo);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível iniciar o core falso", e);
        }
    }
}
