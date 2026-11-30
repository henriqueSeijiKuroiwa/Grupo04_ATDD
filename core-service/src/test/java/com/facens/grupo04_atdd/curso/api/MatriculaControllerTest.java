package com.facens.grupo04_atdd.curso.api;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.curso.application.MatriculaService;
import com.facens.grupo04_atdd.curso.domain.Curso;
import com.facens.grupo04_atdd.curso.domain.Matricula;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatriculaController.class)
class MatriculaControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MatriculaService matriculaService;

    private static Matricula matricula(long id, String status, Double nota) {
        Aluno aluno = new Aluno("Maria");
        aluno.setId(2L);
        Curso curso = new Curso("Java", "d", "PREMIUM");
        curso.setId(1L);
        Matricula matricula = new Matricula();
        matricula.setId(id);
        matricula.setAluno(aluno);
        matricula.setCurso(curso);
        matricula.setStatus(status);
        matricula.setNotaFinal(nota);
        return matricula;
    }

    @Test
    void deveMatricularERetornar201() throws Exception {
        when(matriculaService.matricular(2L, 1L)).thenReturn(matricula(3, "EM_ANDAMENTO", null));

        mvc.perform(post("/api/matriculas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunoId\":2,\"cursoId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.alunoId").value(2))
                .andExpect(jsonPath("$.cursoId").value(1))
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
    }

    @Test
    void deveResponder422QuandoSemCreditos() throws Exception {
        when(matriculaService.matricular(2L, 1L))
                .thenThrow(new IllegalStateException("Você não possui créditos suficientes para este curso Premium."));

        mvc.perform(post("/api/matriculas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunoId\":2,\"cursoId\":1}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem").value("Você não possui créditos suficientes para este curso Premium."));
    }

    @Test
    void deveResponder400SemCursoId() throws Exception {
        mvc.perform(post("/api/matriculas").contentType(MediaType.APPLICATION_JSON).content("{\"alunoId\":2}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(matriculaService);
    }

    @Test
    void deveFinalizarCurso() throws Exception {
        when(matriculaService.finalizarCurso(1L, 7.0)).thenReturn(matricula(1, "CONCLUIDO", 7.0));

        mvc.perform(post("/api/matriculas/1/finalizar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notaFinal\":7.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.notaFinal").value(7.0));
    }

    @Test
    void deveResponder400ParaNotaAcimaDeDez() throws Exception {
        mvc.perform(post("/api/matriculas/1/finalizar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notaFinal\":11}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("notaFinal: A nota máxima é 10"));
        verify(matriculaService, never()).finalizarCurso(anyLong(), anyDouble());
    }

    @Test
    void deveListarMatriculasDoColaborador() throws Exception {
        when(matriculaService.listarPorAluno(2L)).thenReturn(List.of(matricula(1, "EM_ANDAMENTO", null)));

        mvc.perform(get("/api/matriculas").param("alunoId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
