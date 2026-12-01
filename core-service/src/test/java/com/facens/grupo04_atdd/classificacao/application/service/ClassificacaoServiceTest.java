package com.facens.grupo04_atdd.classificacao.application.service;

import com.facens.grupo04_atdd.classificacao.application.port.in.ClassificarCompetenciaUseCase.Comando;
import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificacaoRepository;
import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificadorDeCompetencia;
import com.facens.grupo04_atdd.classificacao.application.port.out.DesempenhoDoColaborador;
import com.facens.grupo04_atdd.classificacao.domain.*;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.compartilhado.api.ServicoIndisponivelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClassificacaoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private DesempenhoDoColaborador desempenhoDoColaborador;
    @Mock
    private ClassificadorDeCompetencia classificador;
    @Mock
    private ClassificacaoRepository repositorio;

    private ClassificacaoService service;

    @BeforeEach
    void setUp() {
        service = new ClassificacaoService(desempenhoDoColaborador, classificador, repositorio,
                Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    void deveMontarPerfilComDadosDaPlataformaClassificarESalvar() {
        when(desempenhoDoColaborador.desempenho(2L)).thenReturn(new DesempenhoNaPlataforma(11, 8.25));
        when(classificador.classificar(any())).thenReturn(new ResultadoDoModelo(NivelCompetencia.INTERMEDIARIO, 0.81, 1));
        when(repositorio.salvar(any())).thenAnswer(i -> i.getArgument(0));

        Classificacao resultado = service.classificar(new Comando(2L, 3, 6));

        PerfilDeCompetencia esperado = new PerfilDeCompetencia(3, 6, 11, 8.25);
        verify(classificador).classificar(esperado);
        assertEquals(NivelCompetencia.INTERMEDIARIO, resultado.nivel());
        assertEquals(0.81, resultado.probabilidade());
        assertEquals(1, resultado.versaoModelo());
        assertEquals(2L, resultado.alunoId());
        assertEquals(esperado, resultado.perfil());
        assertEquals(AGORA, resultado.classificadoEm());
    }

    @Test
    void deveConsultarPlataformaChamarOModeloESoDepoisSalvar() {
        when(desempenhoDoColaborador.desempenho(2L)).thenReturn(new DesempenhoNaPlataforma(1, 7));
        when(classificador.classificar(any())).thenReturn(new ResultadoDoModelo(NivelCompetencia.INICIANTE, 0.9, 1));
        when(repositorio.salvar(any())).thenAnswer(i -> i.getArgument(0));

        service.classificar(new Comando(2L, 0, 1));

        InOrder ordem = inOrder(desempenhoDoColaborador, classificador, repositorio);
        ordem.verify(desempenhoDoColaborador).desempenho(2L);
        ordem.verify(classificador).classificar(any());
        ordem.verify(repositorio).salvar(any());
    }

    @Test
    void naoDeveChamarOModeloParaColaboradorInexistente() {
        when(desempenhoDoColaborador.desempenho(99L)).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.classificar(new Comando(99L, 1, 1)));
        verifyNoInteractions(classificador, repositorio);
    }

    @Test
    void naoDeveSalvarNadaQuandoOModeloEstaIndisponivel() {
        when(desempenhoDoColaborador.desempenho(2L)).thenReturn(new DesempenhoNaPlataforma(1, 7));
        when(classificador.classificar(any())).thenThrow(new ServicoIndisponivelException("ML fora do ar"));

        assertThrows(ServicoIndisponivelException.class, () -> service.classificar(new Comando(2L, 1, 1)));
        verify(repositorio, never()).salvar(any());
    }

    @Test
    void deveRejeitarAutoavaliacaoForaDaFaixaSemChamarOModelo() {
        when(desempenhoDoColaborador.desempenho(2L)).thenReturn(new DesempenhoNaPlataforma(1, 7));

        assertThrows(IllegalArgumentException.class, () -> service.classificar(new Comando(2L, 61, 1)));
        verifyNoInteractions(classificador, repositorio);
    }

    @Test
    void deveRetornarUltimaClassificacao() {
        Classificacao salva = new Classificacao(5L, 2L, new PerfilDeCompetencia(1, 1, 1, 7),
                NivelCompetencia.AVANCADO, 0.7, 2, AGORA);
        when(repositorio.ultimaDoAluno(2L)).thenReturn(Optional.of(salva));

        assertSame(salva, service.ultima(2L));
        verifyNoInteractions(classificador);
    }

    @Test
    void deveLancar404QuandoColaboradorNuncaFoiClassificado() {
        when(repositorio.ultimaDoAluno(2L)).thenReturn(Optional.empty());

        RecursoNaoEncontradoException ex = assertThrows(RecursoNaoEncontradoException.class, () -> service.ultima(2L));
        assertEquals("Colaborador ainda não foi classificado", ex.getMessage());
    }

    @Test
    void novaClassificacaoNaoTemIdAteSerSalva() {
        when(desempenhoDoColaborador.desempenho(2L)).thenReturn(new DesempenhoNaPlataforma(1, 7));
        when(classificador.classificar(any())).thenReturn(new ResultadoDoModelo(NivelCompetencia.INICIANTE, 0.9, 1));
        when(repositorio.salvar(any())).thenAnswer(i -> i.getArgument(0));

        service.classificar(new Comando(2L, 0, 1));

        ArgumentCaptor<Classificacao> captor = ArgumentCaptor.forClass(Classificacao.class);
        verify(repositorio).salvar(captor.capture());
        assertNull(captor.getValue().id());
    }
}
