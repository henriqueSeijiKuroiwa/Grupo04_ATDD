package com.facens.grupo04_atdd.compartilhado.api;

import java.time.OffsetDateTime;

/** Corpo padrão de erro da API (o front lê o campo {@code mensagem}). */
public record ErroResponse(int status, String erro, String mensagem, OffsetDateTime timestamp) {

    public static ErroResponse de(int status, String erro, String mensagem) {
        return new ErroResponse(status, erro, mensagem, OffsetDateTime.now());
    }
}
