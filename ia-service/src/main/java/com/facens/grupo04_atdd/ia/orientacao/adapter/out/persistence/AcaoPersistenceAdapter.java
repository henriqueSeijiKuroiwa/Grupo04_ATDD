package com.facens.grupo04_atdd.ia.orientacao.adapter.out.persistence;

import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoEmConflitoException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoRepository;
import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Adapter de saída JPA para as ações propostas pelo agente. */
@Component
class AcaoPersistenceAdapter implements AcaoRepository {

    private final AcaoJpaRepository jpa;

    AcaoPersistenceAdapter(AcaoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public AcaoProposta salvar(AcaoProposta acao) {
        try {
            return jpa.saveAndFlush(AcaoPropostaEntity.de(acao)).paraDominio();
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new AcaoEmConflitoException("Esta ação já está sendo processada; atualize a tela.", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AcaoProposta> buscar(String id) {
        return jpa.findById(id).map(AcaoPropostaEntity::paraDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AcaoProposta> listarPorAluno(Long alunoId) {
        return jpa.findTop30ByAlunoIdOrderByCriadaEmDesc(alunoId).stream().map(AcaoPropostaEntity::paraDominio).toList();
    }
}
