package com.facens.grupo04_atdd.classificacao.domain;

/** Dados que a plataforma já conhece sobre o colaborador (vindos dos módulos aluno e curso). */
public record DesempenhoNaPlataforma(int cursosConcluidos, double mediaNotas) {
}
