package com.facens.grupo04_atdd.ia.orientacao.adapter.in.web;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.RecomendarCursosUseCase;
import com.facens.grupo04_atdd.ia.orientacao.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecomendacaoController.class)
class RecomendacaoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RecomendarCursosUseCase recomendar;

    @Test
    void deveRecomendarParaOColaboradorDoCabecalho() throws Exception {
        when(recomendar.recomendar(2L, "docker")).thenReturn(new ResultadoDaRecomendacao(ModoDeRecomendacao.IA,
                "intermediario", List.of(new Recomendacao(3L, "CI/CD", "Docker.", "DOC-05", "Catálogo, DevOps")),
                List.of(), null));

        mvc.perform(post("/api/ia/recomendacoes").header("X-Colaborador-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\"docker\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("IA"))
                .andExpect(jsonPath("$.recomendacoes[0].cursoId").value(3))
                .andExpect(jsonPath("$.recomendacoes[0].fonte").value("Catálogo, DevOps"));
    }

    @Test
    void semCabecalhoDoColaboradorResponde400() throws Exception {
        mvc.perform(post("/api/ia/recomendacoes").contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Informe o colaborador no cabeçalho X-Colaborador-Id"));
        verifyNoInteractions(recomendar);
    }

    @Test
    void objetivoEmBrancoResponde400() throws Exception {
        mvc.perform(post("/api/ia/recomendacoes").header("X-Colaborador-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("objetivo: Descreva o objetivo de aprendizagem"));
    }

    @Test
    void knowledgeForaDoArResponde503() throws Exception {
        when(recomendar.recomendar(anyLong(), any())).thenThrow(new ServicoIndisponivelException("documentos indisponíveis"));

        mvc.perform(post("/api/ia/recomendacoes").header("X-Colaborador-Id", "2")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\"x\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("documentos indisponíveis"));
    }
}
