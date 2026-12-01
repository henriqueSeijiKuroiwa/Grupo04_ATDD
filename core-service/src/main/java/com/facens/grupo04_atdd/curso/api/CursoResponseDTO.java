package com.facens.grupo04_atdd.curso.api;

import com.facens.grupo04_atdd.curso.domain.Curso;

public record CursoResponseDTO(Long id, String titulo, String descricao, String planoRequerido) {

    public static CursoResponseDTO de(Curso curso) {
        return new CursoResponseDTO(curso.getId(), curso.getTitulo(), curso.getDescricao(), curso.getPlanoRequerido());
    }
}
