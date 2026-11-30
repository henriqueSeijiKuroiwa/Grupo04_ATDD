package com.facens.grupo04_atdd.classificacao.adapter.out.colaborador;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.classificacao.domain.DesempenhoNaPlataforma;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.curso.application.MatriculaService;
import com.facens.grupo04_atdd.curso.domain.Matricula;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DesempenhoDoColaboradorAdapterTest {

    private AlunoService alunoService;
    private MatriculaService matriculaService;
    private DesempenhoDoColaboradorAdapter adapter;

    @BeforeEach
    void setUp() {
        alunoService = mock(AlunoService.class);
        matriculaService = mock(MatriculaService.class);
        adapter = new DesempenhoDoColaboradorAdapter(alunoService, matriculaService);
    }

    private static Matricula matricula(String status, Double nota) {
        Matricula m = new Matricula();
        m.setStatus(status);
        m.setNotaFinal(nota);
        return m;
    }

    @Test
    void deveCalcularMediaSomenteDasMatriculasConcluidas() {
        Aluno aluno = new Aluno("Maria");
        aluno.setCursosConcluidos(11);
        when(alunoService.buscar(2L)).thenReturn(aluno);
        when(matriculaService.listarPorAluno(2L)).thenReturn(List.of(
                matricula("CONCLUIDO", 7.0),
                matricula("CONCLUIDO", 8.333),
                matricula("EM_ANDAMENTO", null),
                matricula("CONCLUIDO", null)));

        DesempenhoNaPlataforma desempenho = adapter.desempenho(2L);

        assertEquals(11, desempenho.cursosConcluidos());
        assertEquals(7.67, desempenho.mediaNotas(), "média de 7,0 e 8,333 arredondada em 2 casas");
    }

    @Test
    void mediaEhZeroSemCursosConcluidos() {
        when(alunoService.buscar(1L)).thenReturn(new Aluno("João"));
        when(matriculaService.listarPorAluno(1L)).thenReturn(List.of(matricula("EM_ANDAMENTO", null)));

        assertEquals(0.0, adapter.desempenho(1L).mediaNotas());
    }

    @Test
    void propagaNaoEncontradoSemConsultarMatriculas() {
        when(alunoService.buscar(99L)).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        assertThrows(RecursoNaoEncontradoException.class, () -> adapter.desempenho(99L));
        verifyNoInteractions(matriculaService);
    }
}
