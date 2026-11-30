package com.facens.grupo04_atdd.curso.application;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.aluno.internal.persistence.AlunoRepository;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.curso.domain.Curso;
import com.facens.grupo04_atdd.curso.domain.Matricula;
import com.facens.grupo04_atdd.curso.internal.persistence.CursoRepository;
import com.facens.grupo04_atdd.curso.internal.persistence.MatriculaRepository;
import com.facens.grupo04_atdd.gamificacao.api.CursoConcluidoEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MatriculaServiceTest {

    private MatriculaRepository matriculaRepository;
    private AlunoRepository alunoRepository;
    private CursoRepository cursoRepository;
    private MatriculaService matriculaService;
    private ApplicationEventPublisher eventPublisher;

    @BeforeEach
    void setUp() {
        matriculaRepository = Mockito.mock(MatriculaRepository.class);
        alunoRepository = Mockito.mock(AlunoRepository.class);
        cursoRepository = Mockito.mock(CursoRepository.class);
        eventPublisher = Mockito.mock(ApplicationEventPublisher.class);
        matriculaService = new MatriculaService(cursoRepository, matriculaRepository, alunoRepository, eventPublisher);
        when(matriculaRepository.save(any(Matricula.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Matricula matriculaEmAndamento(Aluno aluno) {
        Matricula matricula = new Matricula();
        matricula.setStatus("EM_ANDAMENTO");
        matricula.setAluno(aluno);
        when(matriculaRepository.findById(1L)).thenReturn(Optional.of(matricula));
        return matricula;
    }

    // ------------------------------------------------------------ finalizar curso

    @Test
    void deveDarTresCursosEUpgradeParaPremiumQuandoNotaMaiorQueSeteEForDecimoSegundoCurso() {
        // Arrange
        Aluno aluno = new Aluno("Henrique");
        aluno.setPlano("BASICO");
        aluno.setCursosConcluidos(11); // Faltava apenas 1
        aluno.setCreditosCursos(0);
        aluno.setMoedas(0);
        Matricula matricula = matriculaEmAndamento(aluno);

        // Act
        matriculaService.finalizarCurso(1L, 8.5);

        // Assert
        assertEquals("CONCLUIDO", matricula.getStatus());
        assertEquals(12, aluno.getCursosConcluidos());
        assertEquals(3, aluno.getCreditosCursos(), "Deveria ganhar 3 créditos por nota >= 7");
        assertEquals("PREMIUM", aluno.getPlano(), "Deveria fazer upgrade para Premium");
        assertEquals(3, aluno.getMoedas(), "Deveria ganhar 3 moedas pelo Premium");
        assertTrue(aluno.isVoucherAtivo());

        verify(alunoRepository).save(aluno);
        verify(eventPublisher).publishEvent(any(CursoConcluidoEvent.class));
    }

    /** BDD da AC1: "Dada uma média MAIOR OU IGUAL a sete ... receber acesso a mais 3 cursos". */
    @ParameterizedTest(name = "nota {0} -> {1} créditos")
    @CsvSource({"7.0, 3", "6.99, 0", "10.0, 3", "0.0, 0"})
    void deveBonificarSomenteComMediaMaiorOuIgualASete(double nota, int creditosEsperados) {
        Aluno aluno = new Aluno("Giulia");
        aluno.setCreditosCursos(0);
        matriculaEmAndamento(aluno);

        matriculaService.finalizarCurso(1L, nota);

        assertEquals(creditosEsperados, aluno.getCreditosCursos());
    }

    @Test
    void naoDeveRepetirBonusPremiumParaQuemJaEPremium() {
        Aluno aluno = new Aluno("Ana");
        aluno.setPlano("PREMIUM");
        aluno.setCursosConcluidos(15);
        aluno.setMoedas(5);
        matriculaEmAndamento(aluno);

        matriculaService.finalizarCurso(1L, 5.0);

        assertEquals(5, aluno.getMoedas(), "Moedas do upgrade só são dadas uma vez");
    }

    @Test
    void deveSalvarAntesDePublicarOEventoDeCursoConcluido() {
        Aluno aluno = new Aluno("Luiz");
        Matricula matricula = matriculaEmAndamento(aluno);

        matriculaService.finalizarCurso(1L, 9.0);

        InOrder ordem = inOrder(alunoRepository, matriculaRepository, eventPublisher);
        ordem.verify(alunoRepository).save(aluno);
        ordem.verify(matriculaRepository).save(matricula);
        ordem.verify(eventPublisher).publishEvent(new CursoConcluidoEvent(aluno.getId(), 9.0, 1));
    }

    @Test
    void naoDeveFinalizarCursoJaConcluido() {
        Aluno aluno = new Aluno("Luiz");
        Matricula matricula = matriculaEmAndamento(aluno);
        matricula.setStatus("CONCLUIDO");

        assertThrows(IllegalStateException.class, () -> matriculaService.finalizarCurso(1L, 9.0));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void deveLancarRecursoNaoEncontradoParaMatriculaInexistente() {
        when(matriculaRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> matriculaService.finalizarCurso(9L, 8.0));
    }

    // ------------------------------------------------------------ matricular

    private Aluno alunoComPlano(String plano, int creditos) {
        Aluno aluno = new Aluno("Maria");
        aluno.setPlano(plano);
        aluno.setCreditosCursos(creditos);
        when(alunoRepository.findById(2L)).thenReturn(Optional.of(aluno));
        return aluno;
    }

    private Curso curso(String plano) {
        Curso curso = new Curso("Curso", "d", plano);
        when(cursoRepository.findById(5L)).thenReturn(Optional.of(curso));
        return curso;
    }

    @Test
    void deveMatricularEmCursoPremiumDebitandoUmCredito() {
        Aluno aluno = alunoComPlano("BASICO", 2);
        Curso curso = curso("PREMIUM");

        Matricula matricula = matriculaService.matricular(2L, 5L);

        assertEquals(1, aluno.getCreditosCursos());
        assertEquals("EM_ANDAMENTO", matricula.getStatus());
        assertSame(curso, matricula.getCurso());
        assertSame(aluno, matricula.getAluno());
    }

    @Test
    void deveMatricularEmCursoBasicoSemDebitarCredito() {
        Aluno aluno = alunoComPlano("BASICO", 0);
        curso("BASICO");

        matriculaService.matricular(2L, 5L);

        assertEquals(0, aluno.getCreditosCursos());
    }

    @Test
    void deveBloquearMatriculaPremiumSemCreditos() {
        alunoComPlano("BASICO", 0);
        curso("PREMIUM");

        assertThrows(IllegalStateException.class, () -> matriculaService.matricular(2L, 5L));
        verify(matriculaRepository, never()).save(any());
    }

    /** BDD da AC1: sem assinatura ativa, não há acesso aos cursos. */
    @Test
    void deveBloquearMatriculaDeQuemNaoTemAssinatura() {
        alunoComPlano("NENHUM", 3);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> matriculaService.matricular(2L, 5L));
        assertEquals("Você precisa de uma assinatura para se matricular.", ex.getMessage());
        verifyNoInteractions(cursoRepository);
    }

    @Test
    void deveLancarRecursoNaoEncontradoParaAlunoOuCursoInexistente() {
        when(alunoRepository.findById(2L)).thenReturn(Optional.empty());
        assertThrows(RecursoNaoEncontradoException.class, () -> matriculaService.matricular(2L, 5L));

        alunoComPlano("BASICO", 1);
        when(cursoRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(RecursoNaoEncontradoException.class, () -> matriculaService.matricular(2L, 5L));
    }

    @Test
    void deveListarMatriculasDoAluno() {
        when(matriculaRepository.findByAlunoIdOrderByIdAsc(2L)).thenReturn(List.of(new Matricula()));

        assertEquals(1, matriculaService.listarPorAluno(2L).size());
    }
}
