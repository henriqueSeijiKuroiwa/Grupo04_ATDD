package com.facens.grupo04_atdd.aluno.internal.persistence;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.gamificacao.domain.Badge;
import com.facens.grupo04_atdd.gamificacao.internal.persistence.BadgeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class AlunoRepositoryTest {

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private BadgeRepository badgeRepository;

    private Aluno salvar(String nome, int pontos) {
        Aluno aluno = new Aluno(nome);
        aluno.setPontosRanking(pontos);
        return alunoRepository.save(aluno);
    }

    @Test
    void deveOrdenarRankingPorPontosDecrescenteERespeitarOLimite() {
        salvar("Ana", 50);
        salvar("Bia", 130);
        salvar("Caio", 80);

        List<Aluno> top2 = alunoRepository.findTopRanking(PageRequest.of(0, 2));

        assertEquals(List.of("Bia", "Caio"), top2.stream().map(Aluno::getNome).toList());
    }

    @Test
    void devePersistirValoresPadraoDoColaboradorEGerarId() {
        Aluno salvo = alunoRepository.save(new Aluno("Luiz"));

        Aluno lido = alunoRepository.findById(salvo.getId()).orElseThrow();
        assertNotNull(lido.getId());
        assertEquals("BASICO", lido.getPlano());
        assertEquals(3, lido.getCreditosCursos());
        assertEquals(0, lido.getMoedas());
        assertFalse(lido.isVoucherAtivo());
    }

    @Test
    void devePersistirBadgesDoColaborador() {
        Badge ouro = badgeRepository.save(new Badge("Aluno Ouro", "*", "Nota >= 9"));
        Aluno aluno = new Aluno("Giulia");
        aluno.adicionarBadge(ouro);
        Long id = alunoRepository.saveAndFlush(aluno).getId();

        Aluno lido = alunoRepository.findById(id).orElseThrow();
        assertEquals(1, lido.getBadges().size());
        assertTrue(badgeRepository.findByNome("Aluno Ouro").isPresent());
        assertTrue(badgeRepository.findByNome("Inexistente").isEmpty());
    }
}
