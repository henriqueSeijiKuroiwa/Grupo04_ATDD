package com.facens.grupo04_atdd.classificacao.adapter.out.persistence;

import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificacaoRepository;
import com.facens.grupo04_atdd.classificacao.domain.Classificacao;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Adapter de saída: implementa a porta de persistência com Spring Data JPA. */
@Component
class ClassificacaoPersistenceAdapter implements ClassificacaoRepository {

    private final ClassificacaoJpaRepository jpa;

    ClassificacaoPersistenceAdapter(ClassificacaoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public Classificacao salvar(Classificacao classificacao) {
        return jpa.save(ClassificacaoEntity.de(classificacao)).paraDominio();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Classificacao> ultimaDoAluno(Long alunoId) {
        return jpa.findFirstByAlunoIdOrderByClassificadoEmDescIdDesc(alunoId).map(ClassificacaoEntity::paraDominio);
    }
}
