package com.facens.grupo04_atdd.classificacao.application.port.in;

import com.facens.grupo04_atdd.classificacao.domain.Classificacao;

/** Porta de entrada do RF02: consultar a classificação mais recente (não chama o ML). */
public interface ConsultarClassificacaoUseCase {

    Classificacao ultima(Long alunoId);
}
