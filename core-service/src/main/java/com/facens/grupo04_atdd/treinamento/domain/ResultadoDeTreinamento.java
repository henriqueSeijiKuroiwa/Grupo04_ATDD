package com.facens.grupo04_atdd.treinamento.domain;

/** Atualização de status enviada pelo ml-worker na fila de resultados. */
public record ResultadoDeTreinamento(
        String jobId,
        StatusTreinamento status,
        Integer versaoModelo,
        Double acuracia,
        String mensagem
) {
}
