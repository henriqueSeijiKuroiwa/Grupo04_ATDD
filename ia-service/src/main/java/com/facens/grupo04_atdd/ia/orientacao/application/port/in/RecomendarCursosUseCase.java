package com.facens.grupo04_atdd.ia.orientacao.application.port.in;

import com.facens.grupo04_atdd.ia.orientacao.domain.ResultadoDaRecomendacao;

/** RF03: recomendar até 3 cursos do catálogo com base em documentos institucionais (RAG). */
public interface RecomendarCursosUseCase {

    int MAXIMO_DE_RECOMENDACOES = 3;

    ResultadoDaRecomendacao recomendar(Long alunoId, String objetivo);
}
