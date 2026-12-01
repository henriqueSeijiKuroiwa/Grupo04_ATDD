package com.facens.grupo04_atdd.treinamento.application.port.out;

import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;

import java.util.List;
import java.util.Optional;

public interface TreinamentoRepository {

    SolicitacaoDeTreinamento salvar(SolicitacaoDeTreinamento solicitacao);

    /**
     * Marca só a flag "publicada", sem regravar o status: o worker pode já ter
     * respondido EM_ANDAMENTO entre a publicação e esta chamada.
     */
    void marcarPublicada(String id);

    Optional<SolicitacaoDeTreinamento> buscar(String id);

    List<SolicitacaoDeTreinamento> listarRecentes(int limite);

    /** Pendentes que ainda não chegaram ao broker, da mais antiga para a mais nova. */
    List<SolicitacaoDeTreinamento> naoPublicadas();
}
