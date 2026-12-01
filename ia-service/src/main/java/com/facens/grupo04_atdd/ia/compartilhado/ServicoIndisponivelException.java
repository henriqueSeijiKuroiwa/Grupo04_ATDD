package com.facens.grupo04_atdd.ia.compartilhado;

/** Dependência fora do ar (LLM sem chave, knowledge-service, core-service). Vira HTTP 503 amigável. */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public ServicoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
