package com.facens.grupo04_atdd.ia.orientacao.domain;

import java.util.List;

/** Trecho de documento institucional recuperado pelo knowledge-service. */
public record TrechoDeDocumento(String id, String titulo, String fonte, List<Long> cursos, String trecho, double score) {

    public TrechoDeDocumento {
        cursos = cursos == null ? List.of() : List.copyOf(cursos);
    }

    public boolean cita(Long cursoId) {
        return cursos.contains(cursoId);
    }
}
