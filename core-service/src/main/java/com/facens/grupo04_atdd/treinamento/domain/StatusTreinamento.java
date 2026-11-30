package com.facens.grupo04_atdd.treinamento.domain;

/** RF05: ciclo de vida de uma solicitação de treinamento de modelo. */
public enum StatusTreinamento {
    /** Gravada no core; aguardando o worker (fica assim enquanto o ML estiver fora — RNF02). */
    PENDENTE,
    /** O worker pegou a mensagem e está treinando. */
    EM_ANDAMENTO,
    /** Nova versão do modelo gravada e já usada pelo ml-service. */
    CONCLUIDO,
    /** O worker não conseguiu treinar. */
    FALHOU;

    public boolean terminal() {
        return this == CONCLUIDO || this == FALHOU;
    }
}
