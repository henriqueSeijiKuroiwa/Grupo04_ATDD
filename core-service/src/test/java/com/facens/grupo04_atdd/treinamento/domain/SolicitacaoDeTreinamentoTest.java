package com.facens.grupo04_atdd.treinamento.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento.*;
import static org.junit.jupiter.api.Assertions.*;

class SolicitacaoDeTreinamentoTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant T1 = T0.plusSeconds(5);

    private static SolicitacaoDeTreinamento nova() {
        return SolicitacaoDeTreinamento.nova("job", 2L, 3000, T0);
    }

    private static ResultadoDeTreinamento r(StatusTreinamento s) {
        return new ResultadoDeTreinamento("job", s, s == CONCLUIDO ? 3 : null, s == CONCLUIDO ? 0.91 : null,
                s == FALHOU ? "erro" : null);
    }

    @Test
    void novaComecaPendenteENaoPublicada() {
        SolicitacaoDeTreinamento s = nova();
        assertEquals(PENDENTE, s.status());
        assertFalse(s.publicada());
        assertEquals(T0, s.criadoEm());
        assertEquals(T0, s.atualizadoEm());
    }

    @Test
    void amostrasForaDaFaixaSaoRejeitadas() {
        assertThrows(IllegalArgumentException.class, () -> SolicitacaoDeTreinamento.nova("j", 1L, 499, T0));
        assertThrows(IllegalArgumentException.class, () -> SolicitacaoDeTreinamento.nova("j", 1L, 20_001, T0));
    }

    @Test
    void fluxoNormalPendenteEmAndamentoConcluido() {
        SolicitacaoDeTreinamento s = nova();

        assertTrue(s.aplicar(r(EM_ANDAMENTO), T1));
        assertEquals(EM_ANDAMENTO, s.status());
        assertTrue(s.publicada(), "se o worker respondeu, a mensagem passou pela fila");

        assertTrue(s.aplicar(r(CONCLUIDO), T1.plusSeconds(10)));
        assertEquals(CONCLUIDO, s.status());
        assertEquals(3, s.versaoModelo());
        assertEquals(0.91, s.acuracia());
        assertEquals(T1.plusSeconds(10), s.atualizadoEm());
    }

    @Test
    void podeConcluirDiretoDePendente() {
        SolicitacaoDeTreinamento s = nova();
        assertTrue(s.aplicar(r(CONCLUIDO), T1));
        assertEquals(CONCLUIDO, s.status());
    }

    @Test
    void falhaGuardaAMensagem() {
        SolicitacaoDeTreinamento s = nova();
        assertTrue(s.aplicar(r(FALHOU), T1));
        assertEquals(FALHOU, s.status());
        assertEquals("erro", s.mensagem());
    }

    @Test
    void mensagemAtrasadaNaoFazOStatusVoltar() {
        SolicitacaoDeTreinamento s = nova();
        s.aplicar(r(CONCLUIDO), T1);

        assertFalse(s.aplicar(r(EM_ANDAMENTO), T1.plusSeconds(1)));
        assertFalse(s.aplicar(r(FALHOU), T1.plusSeconds(1)));
        assertEquals(CONCLUIDO, s.status());
        assertEquals(T1, s.atualizadoEm());
    }

    @Test
    void mensagemRepetidaEhIgnorada() {
        SolicitacaoDeTreinamento s = nova();
        s.aplicar(r(EM_ANDAMENTO), T1);
        assertFalse(s.aplicar(r(EM_ANDAMENTO), T1.plusSeconds(1)));
    }

    @Test
    void workerNaoPodeMandarPendenteNemStatusNulo() {
        SolicitacaoDeTreinamento s = nova();
        assertThrows(IllegalArgumentException.class, () -> s.aplicar(r(PENDENTE), T1));
        assertThrows(IllegalArgumentException.class,
                () -> s.aplicar(new ResultadoDeTreinamento("job", null, null, null, null), T1));
    }

    @Test
    void resultadoDeOutroJobEhRejeitado() {
        assertThrows(IllegalArgumentException.class,
                () -> nova().aplicar(new ResultadoDeTreinamento("outro", CONCLUIDO, 1, 0.9, null), T1));
    }

    @Test
    void marcarPublicada() {
        SolicitacaoDeTreinamento s = nova();
        s.marcarPublicada();
        assertTrue(s.publicada());
        assertEquals(PENDENTE, s.status());
    }

    @Test
    void terminalSoParaConcluidoEFalhou() {
        assertTrue(CONCLUIDO.terminal());
        assertTrue(FALHOU.terminal());
        assertFalse(PENDENTE.terminal());
        assertFalse(EM_ANDAMENTO.terminal());
    }
}
