package com.facens.grupo04_atdd.classificacao.adapter.in.web;

import com.facens.grupo04_atdd.classificacao.application.port.in.ClassificarCompetenciaUseCase;
import com.facens.grupo04_atdd.classificacao.application.port.in.ConsultarClassificacaoUseCase;
import com.facens.grupo04_atdd.classificacao.domain.Classificacao;
import com.facens.grupo04_atdd.classificacao.domain.NivelCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.compartilhado.api.ServicoIndisponivelException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClassificacaoController.class)
class ClassificacaoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClassificarCompetenciaUseCase classificar;

    @MockitoBean
    private ConsultarClassificacaoUseCase consultar;

    private static final Classificacao CLASSIFICACAO = new Classificacao(7L, 2L,
            new PerfilDeCompetencia(3, 6, 11, 8.25), NivelCompetencia.INTERMEDIARIO, 0.81, 1,
            Instant.parse("2026-12-01T10:00:00Z"));

    @Test
    void deveClassificarERetornar201ComNivelEPerfil() throws Exception {
        when(classificar.classificar(new ClassificarCompetenciaUseCase.Comando(2L, 3.0, 6.0))).thenReturn(CLASSIFICACAO);

        mvc.perform(post("/api/alunos/2/classificacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anosExperiencia\":3,\"horasEstudoSemana\":6}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alunoId").value(2))
                .andExpect(jsonPath("$.nivel").value("intermediario"))
                .andExpect(jsonPath("$.probabilidade").value(0.81))
                .andExpect(jsonPath("$.versaoModelo").value(1))
                .andExpect(jsonPath("$.cursosConcluidos").value(11))
                .andExpect(jsonPath("$.mediaNotas").value(8.25));
    }

    @Test
    void deveResponder503AmigavelQuandoOMlEstaFora() throws Exception {
        when(classificar.classificar(any())).thenThrow(new ServicoIndisponivelException("Serviço de classificação indisponível"));

        mvc.perform(post("/api/alunos/2/classificacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anosExperiencia\":3,\"horasEstudoSemana\":6}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.mensagem").value("Serviço de classificação indisponível"));
    }

    @Test
    void deveResponder404ParaColaboradorInexistente() throws Exception {
        when(classificar.classificar(any())).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        mvc.perform(post("/api/alunos/99/classificacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anosExperiencia\":3,\"horasEstudoSemana\":6}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveResponder400ParaAutoavaliacaoInvalidaSemChamarOCasoDeUso() throws Exception {
        mvc.perform(post("/api/alunos/2/classificacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anosExperiencia\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(
                        "anosExperiencia: Anos de experiência não pode ser negativo; "
                                + "horasEstudoSemana: Informe as horas de estudo por semana"));
        verifyNoInteractions(classificar);
    }

    @Test
    void deveConsultarUltimaClassificacao() throws Exception {
        when(consultar.ultima(2L)).thenReturn(CLASSIFICACAO);

        mvc.perform(get("/api/alunos/2/classificacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").value("intermediario"))
                .andExpect(jsonPath("$.classificadoEm").exists());
    }

    @Test
    void deveResponder404QuandoNuncaFoiClassificado() throws Exception {
        when(consultar.ultima(2L)).thenThrow(new RecursoNaoEncontradoException("Colaborador ainda não foi classificado"));

        mvc.perform(get("/api/alunos/2/classificacao"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Colaborador ainda não foi classificado"));
    }
}
