package com.facens.grupo04_atdd.ia.orientacao.adapter.out.persistence;

import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoEmConflitoException;
import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;
import com.facens.grupo04_atdd.ia.orientacao.domain.StatusDaAcao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(AcaoPersistenceAdapter.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED) // cada salvar commita, como em produção
class AcaoPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-12-01T10:00:00Z");
    private static final CursoDoCatalogo CURSO = new CursoDoCatalogo(3L, "CI/CD", "d", "PREMIUM");

    @Autowired
    private AcaoPersistenceAdapter adapter;

    @Test
    void salvaReconstroiEListaPorColaborador() {
        adapter.salvar(AcaoProposta.matricula("p-1", 2L, CURSO, "x", T0));
        adapter.salvar(AcaoProposta.lembrete("p-2", 2L, "Estudar", "amanhã 9h", T0.plusSeconds(1)));
        adapter.salvar(AcaoProposta.matricula("p-3", 7L, CURSO, null, T0));

        AcaoProposta lida = adapter.buscar("p-1").orElseThrow();
        assertEquals(StatusDaAcao.AGUARDANDO_AUTORIZACAO, lida.status());
        assertEquals(3L, lida.cursoId());
        assertNotNull(lida.versao());
        assertEquals(java.util.List.of("p-2", "p-1"),
                adapter.listarPorAluno(2L).stream().map(AcaoProposta::id).toList());
        assertTrue(adapter.buscar("nao-existe").isEmpty());
    }

    /** Duplo clique em Autorizar: duas requisições leem a mesma versão; só a primeira grava. */
    @Test
    void lockOtimistaBarraADecisaoConcorrente() {
        adapter.salvar(AcaoProposta.matricula("c-1", 50L, CURSO, null, T0)); // colaborador próprio: o teste commita de verdade
        AcaoProposta primeiraLeitura = adapter.buscar("c-1").orElseThrow();
        AcaoProposta segundaLeitura = adapter.buscar("c-1").orElseThrow();

        primeiraLeitura.autorizar(T0);
        adapter.salvar(primeiraLeitura);

        segundaLeitura.autorizar(T0);
        assertThrows(AcaoEmConflitoException.class, () -> adapter.salvar(segundaLeitura));
        assertEquals(StatusDaAcao.EM_EXECUCAO, adapter.buscar("c-1").orElseThrow().status());
    }
}
