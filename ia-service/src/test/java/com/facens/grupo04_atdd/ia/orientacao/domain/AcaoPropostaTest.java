package com.facens.grupo04_atdd.ia.orientacao.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AcaoPropostaTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");
    private static final CursoDoCatalogo CURSO = new CursoDoCatalogo(3L, "CI/CD", "d", "PREMIUM");

    private static AcaoProposta nova() {
        return AcaoProposta.matricula("a1", 2L, CURSO, "  DevOps  ", T0);
    }

    @Test
    void nasceAguardandoAutorizacao() {
        AcaoProposta a = nova();
        assertEquals(StatusDaAcao.AGUARDANDO_AUTORIZACAO, a.status());
        assertEquals("Matricular no curso \"CI/CD\" — DevOps", a.descricao());
        assertEquals(3L, a.cursoId());
        assertNull(a.decididaEm());
        assertTrue(a.pertenceA(2L));
        assertFalse(a.pertenceA(3L));
    }

    @Test
    void matriculaSemMotivo() {
        assertEquals("Matricular no curso \"CI/CD\"", AcaoProposta.matricula("a", 2L, CURSO, null, T0).descricao());
    }

    @Test
    void fluxoAutorizadoExecutado() {
        AcaoProposta a = nova();
        a.autorizar(T0.plusSeconds(5));
        assertEquals(StatusDaAcao.EM_EXECUCAO, a.status());
        a.concluir("ok");
        assertEquals(StatusDaAcao.EXECUTADA, a.status());
        assertEquals("ok", a.resultado());
        assertEquals(T0.plusSeconds(5), a.decididaEm());
    }

    @Test
    void naoPodeConcluirSemAutorizar() {
        assertThrows(IllegalStateException.class, () -> nova().concluir("x"));
        assertThrows(IllegalStateException.class, () -> nova().falhar("x"));
        assertThrows(IllegalStateException.class, () -> nova().devolverParaAutorizacao());
    }

    @Test
    void decisaoEhUnica() {
        AcaoProposta a = nova();
        a.recusar(T0);
        assertEquals(StatusDaAcao.RECUSADA, a.status());
        assertThrows(IllegalStateException.class, () -> a.autorizar(T0));
        assertThrows(IllegalStateException.class, () -> a.recusar(T0));
    }

    @Test
    void devolverParaAutorizacaoLimpaADecisao() {
        AcaoProposta a = nova();
        a.autorizar(T0);
        a.devolverParaAutorizacao();
        assertEquals(StatusDaAcao.AGUARDANDO_AUTORIZACAO, a.status());
        assertNull(a.decididaEm());
    }

    @Test
    void falhaGuardaMotivo() {
        AcaoProposta a = nova();
        a.autorizar(T0);
        a.falhar("sem créditos");
        assertEquals(StatusDaAcao.FALHOU, a.status());
        assertEquals("sem créditos", a.resultado());
    }

    @Test
    void lembreteExigeTextoEData() {
        AcaoProposta l = AcaoProposta.lembrete("l1", 2L, " Estudar ", " 2026-12-05 09:00 ", T0);
        assertEquals("Agendar lembrete para 2026-12-05 09:00: Estudar", l.descricao());
        assertEquals(TipoDeAcao.AGENDAR_LEMBRETE, l.tipo());
        assertThrows(IllegalArgumentException.class, () -> AcaoProposta.lembrete("l", 2L, "", "amanhã", T0));
        assertThrows(IllegalArgumentException.class, () -> AcaoProposta.lembrete("l", 2L, "x", null, T0));
        assertThrows(IllegalArgumentException.class, () -> AcaoProposta.lembrete("l", 2L, null, "amanhã", T0));
    }
}
