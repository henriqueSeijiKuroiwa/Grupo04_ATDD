package com.facens.grupo04_atdd.aluno.application;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.aluno.internal.persistence.AlunoRepository;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AlunoServiceTest {

    private AlunoRepository alunoRepository;
    private AlunoService alunoService;

    @BeforeEach
    void setUp() {
        alunoRepository = Mockito.mock(AlunoRepository.class);
        alunoService = new AlunoService(alunoRepository);
        when(alunoRepository.save(any(Aluno.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void deveTrocarMoedaPorCursoComSucessoQuandoTiverSaldo() {
        // Arrange
        Aluno aluno = new Aluno("Henrique");
        aluno.setMoedas(3);
        aluno.setCreditosCursos(0);

        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));

        // Act
        alunoService.trocarMoedasPorCurso(1L);

        // Assert
        assertEquals(2, aluno.getMoedas(), "Deveria ter descontado 1 moeda");
        assertEquals(1, aluno.getCreditosCursos(), "Deveria ter adicionado 1 crédito de curso");
        verify(alunoRepository).save(aluno);
    }

    @Test
    void deveLancarExcecaoQuandoNaoTiverMoedasSuficientes() {
        // Arrange
        Aluno aluno = new Aluno("Henrique");
        aluno.setMoedas(0); // Sem saldo

        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            alunoService.trocarMoedasPorCurso(1L);
        });

        assertEquals("Moedas insuficientes para trocar por um novo curso.", exception.getMessage());
        verify(alunoRepository, never()).save(any());
    }

    @Test
    void deveListarTodosOsAlunos() {
        when(alunoRepository.findAll()).thenReturn(List.of(new Aluno("Ana"), new Aluno("Bia")));

        assertEquals(2, alunoService.listar().size());
    }

    @Test
    void deveLancarRecursoNaoEncontradoQuandoAlunoNaoExiste() {
        when(alunoRepository.findById(99L)).thenReturn(Optional.empty());

        RecursoNaoEncontradoException ex = assertThrows(RecursoNaoEncontradoException.class,
                () -> alunoService.buscar(99L));
        assertEquals("Aluno não encontrado", ex.getMessage());
    }

    @Test
    void deveCadastrarColaboradorNoPlanoBasicoComCreditosIniciais() {
        Aluno salvo = alunoService.cadastrar("  Luiz Occa  ");

        ArgumentCaptor<Aluno> captor = ArgumentCaptor.forClass(Aluno.class);
        verify(alunoRepository).save(captor.capture());
        assertSame(salvo, captor.getValue());
        assertEquals("Luiz Occa", salvo.getNome(), "Deveria remover espaços das pontas");
        assertEquals("BASICO", salvo.getPlano());
        assertEquals(3, salvo.getCreditosCursos());
    }

    @Test
    void deveDarCreditosIniciaisAoAssinarBasicoPelaPrimeiraVez() {
        Aluno aluno = new Aluno("João");
        aluno.setPlano("NENHUM");
        aluno.setCreditosCursos(0);
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));

        Aluno atualizado = alunoService.assinarPlano(1L, "basico");

        assertEquals("BASICO", atualizado.getPlano());
        assertEquals(3, atualizado.getCreditosCursos());
    }

    @Test
    void naoDeveDarCreditosIniciaisDeNovoSeAlunoJaTemCreditos() {
        Aluno aluno = new Aluno("Maria");
        aluno.setCreditosCursos(2);
        when(alunoRepository.findById(2L)).thenReturn(Optional.of(aluno));

        alunoService.assinarPlano(2L, "BASICO");

        assertEquals(2, aluno.getCreditosCursos());
    }

    @Test
    void naoDeveDarCreditosAoAssinarPlanoPremium() {
        Aluno aluno = new Aluno("Maria");
        aluno.setCreditosCursos(0);
        when(alunoRepository.findById(2L)).thenReturn(Optional.of(aluno));

        alunoService.assinarPlano(2L, "PREMIUM");

        assertEquals("PREMIUM", aluno.getPlano());
        assertEquals(0, aluno.getCreditosCursos());
    }

    @Test
    void deveRejeitarPlanoInvalido() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> alunoService.assinarPlano(1L, "OURO"));

        assertTrue(ex.getMessage().contains("Plano inválido"));
        verifyNoInteractions(alunoRepository);
    }

    @Test
    void deveRejeitarPlanoNulo() {
        assertThrows(IllegalArgumentException.class, () -> alunoService.assinarPlano(1L, null));
    }

    @Test
    void deveInformarSeColaboradorExiste() {
        when(alunoRepository.existsById(2L)).thenReturn(true);

        assertTrue(alunoService.existe(2L));
        assertFalse(alunoService.existe(3L));
        assertFalse(alunoService.existe(null));
    }
}
