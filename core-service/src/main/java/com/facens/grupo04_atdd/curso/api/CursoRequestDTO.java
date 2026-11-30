package com.facens.grupo04_atdd.curso.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CursoRequestDTO(
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 150, message = "O título deve ter no máximo 150 caracteres")
        String titulo,
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres")
        String descricao,
        /* BASICO ou PREMIUM; se vier vazio, assume BASICO */
        String planoRequerido
) {}
