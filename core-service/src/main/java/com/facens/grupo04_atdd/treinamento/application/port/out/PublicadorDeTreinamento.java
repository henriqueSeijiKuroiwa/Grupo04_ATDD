package com.facens.grupo04_atdd.treinamento.application.port.out;

import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;

/** Porta de saída para a fila ml.training.requests. */
public interface PublicadorDeTreinamento {

    /**
     * Publica de forma durável e só retorna quando o broker confirmar.
     *
     * @throws FalhaNaPublicacaoException se o broker estiver indisponível
     */
    void publicar(SolicitacaoDeTreinamento solicitacao);
}
