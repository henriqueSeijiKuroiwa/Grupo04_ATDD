package com.facens.grupo04_atdd.classificacao.application.port.in;

import com.facens.grupo04_atdd.classificacao.domain.Classificacao;

/** Porta de entrada do RF02: classificar o nível de competência do colaborador. */
public interface ClassificarCompetenciaUseCase {

    Classificacao classificar(Comando comando);

    /** Autoavaliação informada pelo colaborador; o resto vem da plataforma. */
    record Comando(Long alunoId, double anosExperiencia, double horasEstudoSemana) {
    }
}
