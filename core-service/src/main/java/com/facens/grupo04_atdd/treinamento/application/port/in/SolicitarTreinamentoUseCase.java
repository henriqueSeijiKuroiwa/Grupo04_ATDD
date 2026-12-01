package com.facens.grupo04_atdd.treinamento.application.port.in;

import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;

/** RF05/RNF02: aceitar o pedido de treinamento mesmo com o ML fora do ar. */
public interface SolicitarTreinamentoUseCase {

    SolicitacaoDeTreinamento solicitar(Comando comando);

    record Comando(Long solicitanteId, Integer amostras) {
    }
}
