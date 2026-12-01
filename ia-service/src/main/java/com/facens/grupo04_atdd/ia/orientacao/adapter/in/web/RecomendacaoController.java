package com.facens.grupo04_atdd.ia.orientacao.adapter.in.web;

import com.facens.grupo04_atdd.ia.orientacao.application.port.in.RecomendarCursosUseCase;
import com.facens.grupo04_atdd.ia.orientacao.domain.ResultadoDaRecomendacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

/**
 * Adapter de entrada (REST) do RF03. O colaborador vem do cabeçalho X-Colaborador-Id
 * (definido no login do front); sem autenticação real — ver Limitações no README.
 */
@RestController
@RequestMapping("/api/ia/recomendacoes")
public class RecomendacaoController {

    public static final String CABECALHO_COLABORADOR = "X-Colaborador-Id";

    private final RecomendarCursosUseCase recomendar;

    public RecomendacaoController(RecomendarCursosUseCase recomendar) {
        this.recomendar = recomendar;
    }

    @PostMapping
    public ResultadoDaRecomendacao recomendar(@RequestHeader(CABECALHO_COLABORADOR) Long alunoId,
                                              @RequestBody @Valid PedidoRecomendacao pedido) {
        return recomendar.recomendar(alunoId, pedido.objetivo());
    }

    public record PedidoRecomendacao(
            @NotBlank(message = "Descreva o objetivo de aprendizagem")
            @Size(max = 500, message = "O objetivo deve ter no máximo 500 caracteres")
            String objetivo) {
    }
}
