package com.facens.grupo04_atdd.treinamento.application.port.out;

/** O broker não confirmou a mensagem. O pedido continua salvo e será reenviado. */
public class FalhaNaPublicacaoException extends RuntimeException {

    public FalhaNaPublicacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
