package com.facens.grupo04_atdd.classificacao.adapter.in.web;

import com.facens.grupo04_atdd.classificacao.application.port.in.ClassificarCompetenciaUseCase;
import com.facens.grupo04_atdd.classificacao.application.port.in.ConsultarClassificacaoUseCase;
import com.facens.grupo04_atdd.classificacao.domain.Classificacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/** Adapter de entrada (REST) do RF02. */
@RestController
@RequestMapping("/api/alunos/{alunoId}/classificacao")
public class ClassificacaoController {

    private final ClassificarCompetenciaUseCase classificar;
    private final ConsultarClassificacaoUseCase consultar;

    public ClassificacaoController(ClassificarCompetenciaUseCase classificar, ConsultarClassificacaoUseCase consultar) {
        this.classificar = classificar;
        this.consultar = consultar;
    }

    /** Classifica agora (chama o ml-service; 503 se ele estiver fora ou lento). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClassificacaoResponse classificar(@PathVariable Long alunoId, @RequestBody @Valid AutoavaliacaoRequest request) {
        return ClassificacaoResponse.de(classificar.classificar(
                new ClassificarCompetenciaUseCase.Comando(alunoId, request.anosExperiencia(), request.horasEstudoSemana())));
    }

    /** Última classificação salva (funciona mesmo com o ML fora do ar). */
    @GetMapping
    public ClassificacaoResponse ultima(@PathVariable Long alunoId) {
        return ClassificacaoResponse.de(consultar.ultima(alunoId));
    }

    public record AutoavaliacaoRequest(
            @NotNull(message = "Informe os anos de experiência")
            @DecimalMin(value = "0", message = "Anos de experiência não pode ser negativo")
            @DecimalMax(value = "60", message = "Anos de experiência deve ser no máximo 60")
            Double anosExperiencia,
            @NotNull(message = "Informe as horas de estudo por semana")
            @DecimalMin(value = "0", message = "Horas de estudo não pode ser negativo")
            @DecimalMax(value = "100", message = "Horas de estudo deve ser no máximo 100")
            Double horasEstudoSemana) {
    }

    public record ClassificacaoResponse(
            Long alunoId,
            String nivel,
            double probabilidade,
            int versaoModelo,
            Instant classificadoEm,
            double anosExperiencia,
            double horasEstudoSemana,
            int cursosConcluidos,
            double mediaNotas) {

        static ClassificacaoResponse de(Classificacao c) {
            return new ClassificacaoResponse(c.alunoId(), c.nivel().codigo(), c.probabilidade(), c.versaoModelo(),
                    c.classificadoEm(), c.perfil().anosExperiencia(), c.perfil().horasEstudoSemana(),
                    c.perfil().cursosConcluidos(), c.perfil().mediaNotas());
        }
    }
}
