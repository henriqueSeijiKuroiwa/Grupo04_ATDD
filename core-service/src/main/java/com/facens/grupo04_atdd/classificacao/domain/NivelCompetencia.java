package com.facens.grupo04_atdd.classificacao.domain;

import java.util.Arrays;
import java.util.Locale;

/** RF02: nível de competência do colaborador. */
public enum NivelCompetencia {
    INICIANTE("iniciante"),
    INTERMEDIARIO("intermediario"),
    AVANCADO("avancado");

    private final String codigo;

    NivelCompetencia(String codigo) {
        this.codigo = codigo;
    }

    public String codigo() {
        return codigo;
    }

    /** Converte o rótulo devolvido pelo modelo ("intermediario") no enum. */
    public static NivelCompetencia doCodigo(String codigo) {
        String normalizado = codigo == null ? "" : codigo.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(n -> n.codigo.equals(normalizado))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Nível de competência desconhecido: " + codigo));
    }
}
