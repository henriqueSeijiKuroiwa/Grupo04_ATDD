package com.facens.grupo04_atdd.ia.orientacao.adapter.out.core;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoRejeitadaException;
import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ExecutorDeAcoesAdapterTest {

    private static final AcaoProposta MATRICULA = AcaoProposta.matricula("a1", 2L,
            new CursoDoCatalogo(3L, "CI/CD", "d", "PREMIUM"), null, Instant.parse("2026-12-01T10:00:00Z"));

    private MockRestServiceServer core;
    private ExecutorDeAcoesAdapter executor;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://core");
        core = MockRestServiceServer.bindTo(builder).build();
        executor = new ExecutorDeAcoesAdapter(builder.build());
    }

    @Test
    void matriculaUsaAApiDoCore() {
        core.expect(requestTo("http://core/api/matriculas")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"alunoId\":2,\"cursoId\":3}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":9,\"alunoId\":2,\"cursoId\":3,\"status\":\"EM_ANDAMENTO\"}"));

        assertEquals("Matrícula #9 criada no curso 3.", executor.executar(MATRICULA));
        core.verify();
    }

    @Test
    void regraDoCoreViraAcaoRejeitadaComAMensagemDele() {
        core.expect(requestTo("http://core/api/matriculas")).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"status\":422,\"mensagem\":\"Você não possui créditos suficientes para este curso Premium.\"}"));

        AcaoRejeitadaException ex = assertThrows(AcaoRejeitadaException.class, () -> executor.executar(MATRICULA));
        assertEquals("Você não possui créditos suficientes para este curso Premium.", ex.getMessage());
    }

    @Test
    void erroSemCorpoAindaViraAcaoRejeitada() {
        core.expect(requestTo("http://core/api/matriculas")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertTrue(assertThrows(AcaoRejeitadaException.class, () -> executor.executar(MATRICULA))
                .getMessage().contains("404"));
    }

    @Test
    void coreForaDoArViraIndisponivel() {
        core.expect(requestTo("http://core/api/matriculas")).andRespond(withServerError());

        assertThrows(ServicoIndisponivelException.class, () -> executor.executar(MATRICULA));
    }

    @Test
    void lembreteNaoChamaOCore() {
        AcaoProposta lembrete = AcaoProposta.lembrete("l1", 2L, "Estudar", "2026-12-05 09:00", Instant.now());

        assertEquals("Lembrete agendado para 2026-12-05 09:00: Estudar", executor.executar(lembrete));
        core.verify(); // nenhuma requisição esperada
    }
}
