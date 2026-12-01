package com.facens.grupo04_atdd.treinamento.adapter.out.persistence;

import com.facens.grupo04_atdd.treinamento.application.port.out.TreinamentoRepository;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Adapter de saída JPA. Cada método é uma transação curta: o "salvar" é commitado ANTES da publicação. */
@Component
class TreinamentoPersistenceAdapter implements TreinamentoRepository {

    private final SolicitacaoTreinamentoJpaRepository jpa;

    TreinamentoPersistenceAdapter(SolicitacaoTreinamentoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public SolicitacaoDeTreinamento salvar(SolicitacaoDeTreinamento solicitacao) {
        return jpa.save(SolicitacaoTreinamentoEntity.de(solicitacao)).paraDominio();
    }

    @Override
    @Transactional
    public void marcarPublicada(String id) {
        jpa.marcarPublicada(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitacaoDeTreinamento> buscar(String id) {
        return jpa.findById(id).map(SolicitacaoTreinamentoEntity::paraDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoDeTreinamento> listarRecentes(int limite) {
        return jpa.findAllByOrderByCriadoEmDesc(PageRequest.of(0, limite)).stream()
                .map(SolicitacaoTreinamentoEntity::paraDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoDeTreinamento> naoPublicadas() {
        return jpa.findByPublicadaFalseAndStatusOrderByCriadoEmAsc(StatusTreinamento.PENDENTE).stream()
                .map(SolicitacaoTreinamentoEntity::paraDominio).toList();
    }
}
