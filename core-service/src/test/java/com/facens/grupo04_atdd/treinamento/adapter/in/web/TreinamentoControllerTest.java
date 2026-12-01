package com.facens.grupo04_atdd.treinamento.adapter.in.web;

import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.treinamento.application.port.in.ConsultarTreinamentosUseCase;
import com.facens.grupo04_atdd.treinamento.application.port.in.SolicitarTreinamentoUseCase;
import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TreinamentoController.class)
class TreinamentoControllerTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SolicitarTreinamentoUseCase solicitar;

    @MockitoBean
    private ConsultarTreinamentosUseCase consultar;

    @Test
    void deveAceitarComStatus202ELocation() throws Exception {
        when(solicitar.solicitar(new SolicitarTreinamentoUseCase.Comando(2L, 1000)))
                .thenReturn(SolicitacaoDeTreinamento.nova("job-1", 2L, 1000, T0));

        mvc.perform(post("/api/treinamentos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitanteId\":2,\"amostras\":1000}"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "/api/treinamentos/job-1"))
                .andExpect(jsonPath("$.id").value("job-1"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.publicada").value(false));
    }

    @Test
    void amostrasSaoOpcionais() throws Exception {
        when(solicitar.solicitar(new SolicitarTreinamentoUseCase.Comando(2L, null)))
                .thenReturn(SolicitacaoDeTreinamento.nova("job-2", 2L, 3000, T0));

        mvc.perform(post("/api/treinamentos").contentType(MediaType.APPLICATION_JSON).content("{\"solicitanteId\":2}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.amostras").value(3000));
    }

    @Test
    void deveResponder400ComEntradaInvalida() throws Exception {
        mvc.perform(post("/api/treinamentos").contentType(MediaType.APPLICATION_JSON).content("{\"amostras\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(
                        "amostras: Mínimo de 500 amostras; solicitanteId: Informe o colaborador que está solicitando"));
        verifyNoInteractions(solicitar);
    }

    @Test
    void deveResponder404ParaSolicitanteInexistente() throws Exception {
        when(solicitar.solicitar(any())).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        mvc.perform(post("/api/treinamentos").contentType(MediaType.APPLICATION_JSON).content("{\"solicitanteId\":99}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveConsultarStatusConcluidoComVersao() throws Exception {
        SolicitacaoDeTreinamento s = SolicitacaoDeTreinamento.nova("job-1", 2L, 1000, T0);
        s.aplicar(new ResultadoDeTreinamento("job-1", StatusTreinamento.CONCLUIDO, 2, 0.93, null), T0.plusSeconds(9));
        when(consultar.buscar("job-1")).thenReturn(s);

        mvc.perform(get("/api/treinamentos/job-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.versaoModelo").value(2))
                .andExpect(jsonPath("$.acuracia").value(0.93))
                .andExpect(jsonPath("$.publicada").value(true));
    }

    @Test
    void deveResponder404ParaJobInexistente() throws Exception {
        when(consultar.buscar("x")).thenThrow(new RecursoNaoEncontradoException("Solicitação de treinamento não encontrada"));

        mvc.perform(get("/api/treinamentos/x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Solicitação de treinamento não encontrada"));
    }

    @Test
    void deveListarRecentes() throws Exception {
        when(consultar.listarRecentes()).thenReturn(List.of(
                SolicitacaoDeTreinamento.nova("b", 2L, 1000, T0.plusSeconds(1)),
                SolicitacaoDeTreinamento.nova("a", 2L, 1000, T0)));

        mvc.perform(get("/api/treinamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("b"));
    }
}
