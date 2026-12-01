package com.facens.grupo04_atdd.ia.orientacao.domain;

/** O que uma ferramenta do agente pediu para propor (ainda não validado nem salvo). */
public record PropostaDeAcao(TipoDeAcao tipo, Long cursoId, String texto, String quando, String motivo) {
}
