package com.facens.grupo04_atdd.curso.api;

import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.curso.application.CursoService;
import com.facens.grupo04_atdd.curso.domain.Curso;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CursoController.class)
class CursoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CursoService cursoService;

    private static Curso curso(long id, String titulo, String plano) {
        Curso curso = new Curso(titulo, "desc", plano);
        curso.setId(id);
        return curso;
    }

    @Test
    void deveListarCatalogo() throws Exception {
        when(cursoService.listar()).thenReturn(List.of(curso(1, "Java", "PREMIUM"), curso(2, "Vue", "BASICO")));

        mvc.perform(get("/api/cursos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Java"))
                .andExpect(jsonPath("$[1].planoRequerido").value("BASICO"));
    }

    @Test
    void deveBuscarCursoPorId() throws Exception {
        when(cursoService.buscar(2L)).thenReturn(curso(2, "Vue", "BASICO"));

        mvc.perform(get("/api/cursos/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void deveResponder404ParaCursoInexistente() throws Exception {
        when(cursoService.buscar(9L)).thenThrow(new RecursoNaoEncontradoException("Curso não encontrado"));

        mvc.perform(get("/api/cursos/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Curso não encontrado"));
    }

    @Test
    void deveCadastrarCurso() throws Exception {
        when(cursoService.cadastrar("Docker", "Containers", "PREMIUM")).thenReturn(curso(6, "Docker", "PREMIUM"));

        mvc.perform(post("/api/cursos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Docker\",\"descricao\":\"Containers\",\"planoRequerido\":\"PREMIUM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(6));
    }

    @Test
    void deveResponder400SemTitulo() throws Exception {
        mvc.perform(post("/api/cursos").contentType(MediaType.APPLICATION_JSON).content("{\"descricao\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("titulo: O título é obrigatório"));
        verifyNoInteractions(cursoService);
    }
}
