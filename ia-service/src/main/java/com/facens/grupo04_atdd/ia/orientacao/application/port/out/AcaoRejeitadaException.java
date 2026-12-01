package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

/** O sistema que executaria a ação recusou (ex.: core respondeu 422 sem créditos). */
public class AcaoRejeitadaException extends RuntimeException {

    public AcaoRejeitadaException(String mensagem) {
        super(mensagem);
    }
}
