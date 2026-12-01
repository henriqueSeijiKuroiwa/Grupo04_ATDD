package com.facens.grupo04_atdd.classificacao.domain;

import java.time.Instant;

/** RF02: classificação registrada para o colaborador (histórico; a mais recente vale). */
public record Classificacao(
        Long id,
        Long alunoId,
        PerfilDeCompetencia perfil,
        NivelCompetencia nivel,
        double probabilidade,
        int versaoModelo,
        Instant classificadoEm
) {
    public static Classificacao nova(Long alunoId, PerfilDeCompetencia perfil, ResultadoDoModelo resultado, Instant agora) {
        return new Classificacao(null, alunoId, perfil, resultado.nivel(), resultado.probabilidade(),
                resultado.versaoModelo(), agora);
    }
}
