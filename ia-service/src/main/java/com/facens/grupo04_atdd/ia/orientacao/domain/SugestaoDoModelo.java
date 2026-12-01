package com.facens.grupo04_atdd.ia.orientacao.domain;

/** O que o LLM sugeriu (ainda não validado contra catálogo e documentos). */
public record SugestaoDoModelo(Long cursoId, String justificativa, String documentoId) {
}
