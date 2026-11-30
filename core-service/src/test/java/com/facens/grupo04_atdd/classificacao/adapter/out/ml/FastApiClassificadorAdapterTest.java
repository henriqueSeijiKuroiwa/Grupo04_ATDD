package com.facens.grupo04_atdd.classificacao.adapter.out.ml;

import com.facens.grupo04_atdd.classificacao.config.ClassificacaoConfig;
import com.facens.grupo04_atdd.classificacao.domain.NivelCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.ResultadoDoModelo;
import com.facens.grupo04_atdd.compartilhado.api.ServicoIndisponivelException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testa o adapter contra um HTTP real (HttpServer do JDK) usando o MESMO RestClient
 * montado em produção (ClassificacaoConfig), com os timeouts do RNF01.
 */
class FastApiClassificadorAdapterTest {

    private static final PerfilDeCompetencia PERFIL = new PerfilDeCompetencia(3, 6, 11, 8.25);

    private HttpServer mlFalso;
    private final AtomicReference<String> corpoRecebido = new AtomicReference<>();
    private volatile int status;
    private volatile String resposta;
    private volatile long atrasoMs;

    @BeforeEach
    void iniciar() throws IOException {
        mlFalso = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        mlFalso.createContext("/predict", troca -> {
            corpoRecebido.set(new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            try {
                Thread.sleep(atrasoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = resposta.getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = troca.getResponseBody()) {
                out.write(bytes);
            } catch (IOException ignorado) {
                // cliente desistiu (timeout)
            }
        });
        mlFalso.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        mlFalso.start();
        status = 200;
        atrasoMs = 0;
        resposta = "{\"nivel\":\"intermediario\",\"probabilidade\":0.81,"
                + "\"probabilidades\":{\"iniciante\":0.1,\"intermediario\":0.81,\"avancado\":0.09},\"versao_modelo\":2}";
    }

    @AfterEach
    void parar() {
        mlFalso.stop(0);
    }

    private FastApiClassificadorAdapter adapter(String url) {
        return new FastApiClassificadorAdapter(
                new ClassificacaoConfig().mlRestClient(url, Duration.ofMillis(500), Duration.ofMillis(1500)));
    }

    private FastApiClassificadorAdapter adapter() {
        return adapter("http://localhost:" + mlFalso.getAddress().getPort());
    }

    @Test
    void deveEnviarContratoSnakeCaseEConverterResposta() {
        ResultadoDoModelo resultado = adapter().classificar(PERFIL);

        assertEquals(NivelCompetencia.INTERMEDIARIO, resultado.nivel());
        assertEquals(0.81, resultado.probabilidade());
        assertEquals(2, resultado.versaoModelo());
        String corpo = corpoRecebido.get();
        assertTrue(corpo.contains("\"anos_experiencia\":3.0"), corpo);
        assertTrue(corpo.contains("\"horas_estudo_semana\":6.0"), corpo);
        assertTrue(corpo.contains("\"cursos_concluidos\":11"), corpo);
        assertTrue(corpo.contains("\"media_notas\":8.25"), corpo);
    }

    /** RNF01: o ML demora 3 s, mas o core desiste em ~1,5 s e responde 503 (nunca passa de 2 s). */
    @Test
    void deveDesistirDentroDoOrcamentoDeDoisSegundosQuandoOMlEstaLento() {
        atrasoMs = 3000;

        long inicio = System.nanoTime();
        ServicoIndisponivelException ex = assertThrows(ServicoIndisponivelException.class,
                () -> adapter().classificar(PERFIL));
        long decorridoMs = (System.nanoTime() - inicio) / 1_000_000;

        assertTrue(decorridoMs < 2000, "Demorou " + decorridoMs + " ms; o limite do RNF01 é 2000 ms");
        assertEquals(FastApiClassificadorAdapter.MENSAGEM_INDISPONIVEL, ex.getMessage());
    }

    @Test
    void deveResponderIndisponivelQuandoOMlNaoEstaNoAr() throws IOException {
        int portaFechada;
        try (ServerSocket s = new ServerSocket(0)) {
            portaFechada = s.getLocalPort();
        }

        assertThrows(ServicoIndisponivelException.class,
                () -> adapter("http://localhost:" + portaFechada).classificar(PERFIL));
    }

    @Test
    void deveResponderIndisponivelQuandoOMlDevolve500() {
        status = 500;
        resposta = "{\"detail\":\"erro\"}";

        assertThrows(ServicoIndisponivelException.class, () -> adapter().classificar(PERFIL));
    }

    @Test
    void deveTratar4xxComoEntradaRecusada() {
        status = 422;
        resposta = "{\"detail\":[]}";

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> adapter().classificar(PERFIL));
        assertTrue(ex.getMessage().contains("422"));
    }

    @Test
    void deveResponderIndisponivelQuandoONivelEhDesconhecido() {
        resposta = "{\"nivel\":\"guru\",\"probabilidade\":1.0,\"versao_modelo\":1}";

        assertThrows(ServicoIndisponivelException.class, () -> adapter().classificar(PERFIL));
    }

    @Test
    void deveResponderIndisponivelQuandoARespostaVemSemNivel() {
        resposta = "{\"probabilidade\":1.0}";

        assertThrows(ServicoIndisponivelException.class, () -> adapter().classificar(PERFIL));
    }

    @Test
    void deveResponderIndisponivelQuandoOCorpoNaoEhJson() {
        resposta = "isto não é json";

        assertThrows(ServicoIndisponivelException.class, () -> adapter().classificar(PERFIL));
    }
}
