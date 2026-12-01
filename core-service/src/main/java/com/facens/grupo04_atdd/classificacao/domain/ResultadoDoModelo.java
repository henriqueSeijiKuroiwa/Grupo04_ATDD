package com.facens.grupo04_atdd.classificacao.domain;

/** O que o modelo de ML respondeu para um perfil. */
public record ResultadoDoModelo(NivelCompetencia nivel, double probabilidade, int versaoModelo) {
}
