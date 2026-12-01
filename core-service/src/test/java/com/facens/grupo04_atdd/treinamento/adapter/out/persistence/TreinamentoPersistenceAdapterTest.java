package com.facens.grupo04_atdd.treinamento.adapter.out.persistence;

import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(TreinamentoPersistenceAdapter.class)
class TreinamentoPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private TreinamentoPersistenceAdapter adapter;

    private SolicitacaoDeTreinamento salvarNova(String id, int segundos) {
        return adapter.salvar(SolicitacaoDeTreinamento.nova(id, 2L, 1000, T0.plusSeconds(segundos)));
    }

    @Test
    void deveSalvarEReconstruirODominio() {
        SolicitacaoDeTreinamento s = SolicitacaoDeTreinamento.nova("job-1", 2L, 1500, T0);
        s.aplicar(new ResultadoDeTreinamento("job-1", StatusTreinamento.CONCLUIDO, 4, 0.92, null), T0.plusSeconds(8));
        adapter.salvar(s);

        SolicitacaoDeTreinamento lida = adapter.buscar("job-1").orElseThrow();
        assertEquals(StatusTreinamento.CONCLUIDO, lida.status());
        assertEquals(4, lida.versaoModelo());
        assertEquals(0.92, lida.acuracia());
        assertEquals(1500, lida.amostras());
        assertTrue(lida.publicada());
        assertEquals(T0.plusSeconds(8), lida.atualizadoEm());
        assertTrue(adapter.buscar("inexistente").isEmpty());
    }

    /**
     * Corrida real: o worker responde EM_ANDAMENTO antes de o core marcar a flag "publicada".
     * marcarPublicada não pode sobrescrever o status que já foi gravado.
     */
    @Test
    void marcarPublicadaNaoSobrescreveStatusGravadoPeloWorker() {
        // estado gravado pelo listener enquanto o core ainda não tinha marcado a flag
        adapter.salvar(new SolicitacaoDeTreinamento("job-1", 2L, 1000, StatusTreinamento.EM_ANDAMENTO, false,
                null, null, null, T0, T0.plusSeconds(1)));

        adapter.marcarPublicada("job-1");

        SolicitacaoDeTreinamento lida = adapter.buscar("job-1").orElseThrow();
        assertEquals(StatusTreinamento.EM_ANDAMENTO, lida.status());
        assertTrue(lida.publicada());
    }

    @Test
    void naoPublicadasSaoAsPendentesSemFlagDaMaisAntigaParaAMaisNova() {
        salvarNova("nova", 20);
        salvarNova("antiga", 10);
        salvarNova("ja-publicada", 5);
        adapter.marcarPublicada("ja-publicada");
        SolicitacaoDeTreinamento falhou = SolicitacaoDeTreinamento.nova("falhou", 2L, 1000, T0);
        falhou.aplicar(new ResultadoDeTreinamento("falhou", StatusTreinamento.FALHOU, null, null, "x"), T0);
        adapter.salvar(falhou);

        assertEquals(List.of("antiga", "nova"), adapter.naoPublicadas().stream().map(SolicitacaoDeTreinamento::id).toList());
    }

    @Test
    void listarRecentesOrdenaDaMaisNovaERespeitaOLimite() {
        salvarNova("a", 1);
        salvarNova("c", 3);
        salvarNova("b", 2);

        assertEquals(List.of("c", "b"), adapter.listarRecentes(2).stream().map(SolicitacaoDeTreinamento::id).toList());
    }
}
