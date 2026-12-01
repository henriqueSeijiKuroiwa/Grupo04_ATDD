package com.facens.grupo04_atdd.curso.application;

import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.curso.domain.Curso;
import com.facens.grupo04_atdd.curso.internal.persistence.CursoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CursoServiceTest {

    private CursoRepository cursoRepository;
    private CursoService cursoService;

    @BeforeEach
    void setUp() {
        cursoRepository = Mockito.mock(CursoRepository.class);
        cursoService = new CursoService(cursoRepository);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void deveListarCursosOrdenadosPorId() {
        when(cursoRepository.findAll(Sort.by("id"))).thenReturn(List.of(new Curso("Java", "d", "PREMIUM")));

        assertEquals(1, cursoService.listar().size());
        verify(cursoRepository).findAll(Sort.by("id"));
    }

    @Test
    void deveBuscarCursoExistente() {
        Curso curso = new Curso("Vue", "d", "BASICO");
        when(cursoRepository.findById(2L)).thenReturn(Optional.of(curso));

        assertSame(curso, cursoService.buscar(2L));
    }

    @Test
    void deveLancarRecursoNaoEncontradoParaCursoInexistente() {
        when(cursoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> cursoService.buscar(9L));
    }

    @Test
    void deveCadastrarCursoNormalizandoPlano() {
        Curso curso = cursoService.cadastrar(" Docker ", "Containers", "premium");

        assertEquals("Docker", curso.getTitulo());
        assertEquals("PREMIUM", curso.getPlanoRequerido());
        verify(cursoRepository).save(curso);
    }

    @Test
    void deveAssumirPlanoBasicoQuandoNaoInformado() {
        Curso curso = cursoService.cadastrar("Git", null, null);

        assertEquals("BASICO", curso.getPlanoRequerido());
    }

    @Test
    void deveRejeitarPlanoDeCursoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> cursoService.cadastrar("Git", null, "NENHUM"));
        verify(cursoRepository, never()).save(any());
    }
}
