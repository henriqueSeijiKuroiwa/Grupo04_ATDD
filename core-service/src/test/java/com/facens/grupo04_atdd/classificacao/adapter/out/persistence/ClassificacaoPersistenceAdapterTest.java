package com.facens.grupo04_atdd.classificacao.adapter.out.persistence;

import com.facens.grupo04_atdd.classificacao.domain.Classificacao;
import com.facens.grupo04_atdd.classificacao.domain.NivelCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(ClassificacaoPersistenceAdapter.class)
class ClassificacaoPersistenceAdapterTest {

    @Autowired
    private ClassificacaoPersistenceAdapter adapter;

    private static Classificacao classificacao(long alunoId, NivelCompetencia nivel, String quando) {
        return new Classificacao(null, alunoId, new PerfilDeCompetencia(2, 5, 3, 7.5), nivel, 0.7, 1,
                Instant.parse(quando));
    }

    @Test
    void deveSalvarEReconstruirODominioCompleto() {
        Classificacao salva = adapter.salvar(classificacao(2, NivelCompetencia.AVANCADO, "2026-12-01T10:00:00Z"));

        assertNotNull(salva.id());
        Classificacao lida = adapter.ultimaDoAluno(2L).orElseThrow();
        assertEquals(salva, lida);
        assertEquals(new PerfilDeCompetencia(2, 5, 3, 7.5), lida.perfil());
    }

    @Test
    void deveRetornarAMaisRecenteDoColaborador() {
        adapter.salvar(classificacao(2, NivelCompetencia.INICIANTE, "2026-11-01T10:00:00Z"));
        adapter.salvar(classificacao(2, NivelCompetencia.INTERMEDIARIO, "2026-12-01T10:00:00Z"));
        adapter.salvar(classificacao(3, NivelCompetencia.AVANCADO, "2026-12-02T10:00:00Z"));

        assertEquals(NivelCompetencia.INTERMEDIARIO, adapter.ultimaDoAluno(2L).orElseThrow().nivel());
    }

    @Test
    void deveRetornarVazioParaQuemNuncaFoiClassificado() {
        assertTrue(adapter.ultimaDoAluno(42L).isEmpty());
    }
}
