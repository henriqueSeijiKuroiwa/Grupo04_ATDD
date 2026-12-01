package com.facens.grupo04_atdd.ia.compartilhado;

/** Recurso inexistente (ou de outro colaborador). Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
