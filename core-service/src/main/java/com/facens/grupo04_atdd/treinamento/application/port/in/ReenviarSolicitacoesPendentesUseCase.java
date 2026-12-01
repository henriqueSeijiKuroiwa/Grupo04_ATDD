package com.facens.grupo04_atdd.treinamento.application.port.in;

/** RNF02: republica pedidos gravados que não chegaram ao broker (ex.: RabbitMQ fora no momento). */
public interface ReenviarSolicitacoesPendentesUseCase {

    /** @return quantas solicitações foram publicadas nesta rodada */
    int reenviarNaoPublicadas();
}
