package com.facens.grupo04_atdd.compartilhado.api;

/**
 * Dependência externa (ex.: ml-service) fora do ar ou lenta demais. Vira HTTP 503
 * com mensagem amigável; o restante da API continua funcionando (RNF04).
 */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public ServicoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
