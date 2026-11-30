package com.facens.grupo04_atdd.compartilhado.api;

/** Recurso inexistente (aluno, curso, matrícula...). Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
