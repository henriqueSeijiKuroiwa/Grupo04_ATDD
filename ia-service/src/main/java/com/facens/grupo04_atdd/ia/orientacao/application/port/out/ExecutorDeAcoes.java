package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;

/** Porta de saída que de fato altera dados (ex.: matrícula no core-service). Só chamada após autorização. */
public interface ExecutorDeAcoes {

    /**
     * @return descrição do que foi feito
     * @throws AcaoRejeitadaException regra de negócio impediu (ex.: sem créditos)
     * @throws com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException serviço fora do ar
     */
    String executar(AcaoProposta acao);
}
