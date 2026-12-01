package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

/** Duas decisões simultâneas sobre a mesma ação (ex.: duplo clique em Autorizar). */
public class AcaoEmConflitoException extends RuntimeException {

    public AcaoEmConflitoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
