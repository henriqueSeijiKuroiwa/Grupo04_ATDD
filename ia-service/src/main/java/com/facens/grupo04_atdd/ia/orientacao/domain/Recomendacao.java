package com.facens.grupo04_atdd.ia.orientacao.domain;

/** Recomendação final: curso existente + justificativa + fonte institucional. */
public record Recomendacao(Long cursoId, String titulo, String justificativa, String documentoId, String fonte) {
}
