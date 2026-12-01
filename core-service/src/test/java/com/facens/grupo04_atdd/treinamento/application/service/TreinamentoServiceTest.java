package com.facens.grupo04_atdd.treinamento.application.service;

import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.treinamento.application.port.in.SolicitarTreinamentoUseCase.Comando;
import com.facens.grupo04_atdd.treinamento.application.port.out.FalhaNaPublicacaoException;
import com.facens.grupo04_atdd.treinamento.application.port.out.PublicadorDeTreinamento;
import com.facens.grupo04_atdd.treinamento.application.port.out.TreinamentoRepository;
import com.facens.grupo04_atdd.treinamento.application.port.out.VerificadorDeColaborador;
import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TreinamentoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private TreinamentoRepository repositorio;
    @Mock
    private PublicadorDeTreinamento publicador;
    @Mock
    private VerificadorDeColaborador colaboradores;

    private TreinamentoService service;

    @BeforeEach
    void setUp() {
        service = new TreinamentoService(repositorio, publicador, colaboradores, () -> "job-1",
                Clock.fixed(AGORA, ZoneOffset.UTC));
        when(colaboradores.existe(2L)).thenReturn(true);
        when(repositorio.salvar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static SolicitacaoDeTreinamento pendente(String id) {
        return SolicitacaoDeTreinamento.nova(id, 2L, 3000, AGORA);
    }

    // ------------------------------------------------------------ solicitar (RNF02)

    /** Mesma lição do Ex_A3: GRAVAR antes de PUBLICAR. Se o publish vier antes e o banco falhar, o worker treina um job fantasma. */
    @Test
    void deveSalvarAntesDePublicarEMarcarComoPublicadaDepois() {
        SolicitacaoDeTreinamento s = service.solicitar(new Comando(2L, 1000));

        InOrder ordem = inOrder(repositorio, publicador);
        ordem.verify(repositorio).salvar(any(SolicitacaoDeTreinamento.class));
        ordem.verify(publicador).publicar(s);
        ordem.verify(repositorio).marcarPublicada("job-1");
        ordem.verifyNoMoreInteractions();

        assertEquals("job-1", s.id());
        assertEquals(StatusTreinamento.PENDENTE, s.status());
        assertEquals(1000, s.amostras());
        assertTrue(s.publicada());
    }

    @Test
    void deveAceitarOPedidoMesmoComOBrokerFora() {
        doThrow(new FalhaNaPublicacaoException("broker fora", null)).when(publicador).publicar(any());

        SolicitacaoDeTreinamento s = service.solicitar(new Comando(2L, null));

        assertEquals(StatusTreinamento.PENDENTE, s.status());
        assertFalse(s.publicada(), "Fica marcada para o agendador reenviar");
        verify(repositorio).salvar(any());
        verify(repositorio, never()).marcarPublicada(any());
    }

    @Test
    void deveUsarQuantidadePadraoDeAmostras() {
        assertEquals(SolicitacaoDeTreinamento.AMOSTRAS_PADRAO, service.solicitar(new Comando(2L, null)).amostras());
    }

    @Test
    void naoDeveGravarNemPublicarParaColaboradorInexistente() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.solicitar(new Comando(99L, 1000)));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.solicitar(new Comando(null, 1000)));
        verifyNoInteractions(repositorio, publicador);
    }

    @Test
    void naoDeveGravarNemPublicarComAmostrasForaDaFaixa() {
        assertThrows(IllegalArgumentException.class, () -> service.solicitar(new Comando(2L, 10)));
        verifyNoInteractions(repositorio, publicador);
    }

    // ------------------------------------------------------------ consultar

    @Test
    void deveBuscarPorIdOuLancar404() {
        SolicitacaoDeTreinamento s = pendente("job-1");
        when(repositorio.buscar("job-1")).thenReturn(Optional.of(s));
        when(repositorio.buscar("x")).thenReturn(Optional.empty());

        assertSame(s, service.buscar("job-1"));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar("x"));
    }

    @Test
    void deveListarAsVinteMaisRecentes() {
        when(repositorio.listarRecentes(20)).thenReturn(List.of(pendente("a"), pendente("b")));

        assertEquals(2, service.listarRecentes().size());
        verify(repositorio).listarRecentes(TreinamentoService.LIMITE_LISTAGEM);
    }

    // ------------------------------------------------------------ resultados do worker

    @Test
    void deveRegistrarConclusaoComVersaoEAcuracia() {
        SolicitacaoDeTreinamento s = pendente("job-1");
        when(repositorio.buscar("job-1")).thenReturn(Optional.of(s));

        service.registrar(new ResultadoDeTreinamento("job-1", StatusTreinamento.CONCLUIDO, 2, 0.93, null));

        verify(repositorio).salvar(s);
        assertEquals(StatusTreinamento.CONCLUIDO, s.status());
        assertEquals(2, s.versaoModelo());
        assertEquals(0.93, s.acuracia());
    }

    @Test
    void naoDeveRegravarQuandoAMensagemEhRepetida() {
        SolicitacaoDeTreinamento s = pendente("job-1");
        s.aplicar(new ResultadoDeTreinamento("job-1", StatusTreinamento.CONCLUIDO, 2, 0.9, null), AGORA);
        when(repositorio.buscar("job-1")).thenReturn(Optional.of(s));

        service.registrar(new ResultadoDeTreinamento("job-1", StatusTreinamento.EM_ANDAMENTO, null, null, null));

        verify(repositorio, never()).salvar(any());
        assertEquals(StatusTreinamento.CONCLUIDO, s.status());
    }

    @Test
    void deveIgnorarResultadoDeJobDesconhecido() {
        when(repositorio.buscar("fantasma")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.registrar(
                new ResultadoDeTreinamento("fantasma", StatusTreinamento.CONCLUIDO, 1, 0.9, null)));
        verify(repositorio, never()).salvar(any());
    }

    // ------------------------------------------------------------ reenvio

    @Test
    void deveReenviarTodasAsNaoPublicadas() {
        when(repositorio.naoPublicadas()).thenReturn(List.of(pendente("a"), pendente("b")));

        assertEquals(2, service.reenviarNaoPublicadas());
        verify(repositorio).marcarPublicada("a");
        verify(repositorio).marcarPublicada("b");
    }

    @Test
    void devePararOReenvioNaPrimeiraFalhaDoBroker() {
        SolicitacaoDeTreinamento a = pendente("a");
        SolicitacaoDeTreinamento b = pendente("b");
        when(repositorio.naoPublicadas()).thenReturn(List.of(a, b));
        doThrow(new FalhaNaPublicacaoException("fora", null)).when(publicador).publicar(a);

        assertEquals(0, service.reenviarNaoPublicadas());
        verify(publicador, never()).publicar(b);
        verify(repositorio, never()).marcarPublicada(any());
    }

    @Test
    void reenvioSemPendentesNaoPublicaNada() {
        when(repositorio.naoPublicadas()).thenReturn(List.of());

        assertEquals(0, service.reenviarNaoPublicadas());
        verifyNoInteractions(publicador);
    }
}
