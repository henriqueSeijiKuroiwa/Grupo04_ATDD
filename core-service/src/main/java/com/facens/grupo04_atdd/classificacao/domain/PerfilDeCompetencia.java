package com.facens.grupo04_atdd.classificacao.domain;

/**
 * Entrada do modelo: autoavaliação do colaborador (experiência e dedicação)
 * combinada com o desempenho real dele na plataforma (cursos e notas).
 */
public record PerfilDeCompetencia(
        double anosExperiencia,
        double horasEstudoSemana,
        int cursosConcluidos,
        double mediaNotas
) {
    public PerfilDeCompetencia {
        exigirFaixa("anosExperiencia", anosExperiencia, 0, 60);
        exigirFaixa("horasEstudoSemana", horasEstudoSemana, 0, 100);
        exigirFaixa("cursosConcluidos", cursosConcluidos, 0, 1000);
        exigirFaixa("mediaNotas", mediaNotas, 0, 10);
    }

    private static void exigirFaixa(String campo, double valor, double minimo, double maximo) {
        if (Double.isNaN(valor) || valor < minimo || valor > maximo) {
            throw new IllegalArgumentException(campo + " deve estar entre " + minimo + " e " + maximo);
        }
    }
}
