package com.facens.grupo04_atdd.ia.orientacao.adapter.in.web;

import com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.ConversarComAgenteUseCase;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.DecidirAcaoUseCase;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoEmConflitoException;
import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;
import com.facens.grupo04_atdd.ia.orientacao.domain.RespostaDoAgente;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AgenteController.class)
class AgenteControllerTest {

    private static final AcaoProposta ACAO = AcaoProposta.matricula("a1", 2L,
            new CursoDoCatalogo(3L, "CI/CD", "d", "PREMIUM"), null, Instant.parse("2026-12-01T10:00:00Z"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ConversarComAgenteUseCase conversar;

    @MockitoBean
    private DecidirAcaoUseCase decidir;

    @Test
    void conversaDevolveRespostaEAcoesAguardando() throws Exception {
        when(conversar.conversar(2L, "docker")).thenReturn(new RespostaDoAgente("Autorize na tela.", List.of(ACAO)));

        mvc.perform(post("/api/ia/agente/conversas").header("X-Colaborador-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mensagem\":\"docker\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resposta").value("Autorize na tela."))
                .andExpect(jsonPath("$.acoesPropostas[0].id").value("a1"))
                .andExpect(jsonPath("$.acoesPropostas[0].status").value("AGUARDANDO_AUTORIZACAO"))
                .andExpect(jsonPath("$.acoesPropostas[0].tipo").value("MATRICULAR_EM_CURSO"));
    }

    @Test
    void conversaSemChaveResponde503() throws Exception {
        when(conversar.conversar(anyLong(), any())).thenThrow(new ServicoIndisponivelException("Assistente desligado"));

        mvc.perform(post("/api/ia/agente/conversas").header("X-Colaborador-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mensagem\":\"oi\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("Assistente desligado"));
    }

    @Test
    void mensagemVaziaResponde400() throws Exception {
        mvc.perform(post("/api/ia/agente/conversas").header("X-Colaborador-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mensagem\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(conversar);
    }

    @Test
    void listaAcoesDoColaborador() throws Exception {
        when(decidir.listar(2L)).thenReturn(List.of(ACAO));

        mvc.perform(get("/api/ia/agente/acoes").header("X-Colaborador-Id", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descricao").value("Matricular no curso \"CI/CD\""));
    }

    @Test
    void autorizarERecusar() throws Exception {
        when(decidir.autorizar(2L, "a1")).thenReturn(ACAO);
        when(decidir.recusar(2L, "a1")).thenReturn(ACAO);

        mvc.perform(post("/api/ia/agente/acoes/a1/autorizar").header("X-Colaborador-Id", "2"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/ia/agente/acoes/a1/recusar").header("X-Colaborador-Id", "2"))
                .andExpect(status().isOk());
        verify(decidir).autorizar(2L, "a1");
        verify(decidir).recusar(2L, "a1");
    }

    @Test
    void acaoDeOutroColaboradorResponde404() throws Exception {
        when(decidir.autorizar(3L, "a1")).thenThrow(new RecursoNaoEncontradoException("Ação não encontrada"));

        mvc.perform(post("/api/ia/agente/acoes/a1/autorizar").header("X-Colaborador-Id", "3"))
                .andExpect(status().isNotFound());
    }

    @Test
    void acaoJaDecididaResponde422EConcorrenteResponde409() throws Exception {
        when(decidir.autorizar(2L, "a1")).thenThrow(new IllegalStateException("Esta ação já foi decidida (EXECUTADA)"));
        when(decidir.autorizar(2L, "a2")).thenThrow(new AcaoEmConflitoException("já está sendo processada", null));

        mvc.perform(post("/api/ia/agente/acoes/a1/autorizar").header("X-Colaborador-Id", "2"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(post("/api/ia/agente/acoes/a2/autorizar").header("X-Colaborador-Id", "2"))
                .andExpect(status().isConflict());
    }

    @Test
    void semCabecalhoResponde400() throws Exception {
        mvc.perform(get("/api/ia/agente/acoes")).andExpect(status().isBadRequest());
    }
}
