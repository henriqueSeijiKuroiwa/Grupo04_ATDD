package com.facens.grupo04_atdd.curso.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record FinalizarCursoRequestDTO(
        @NotNull(message = "A nota final é obrigatória")
        @PositiveOrZero(message = "A nota não pode ser negativa")
        @DecimalMax(value = "10.0", message = "A nota máxima é 10")
        Double notaFinal
) {}
