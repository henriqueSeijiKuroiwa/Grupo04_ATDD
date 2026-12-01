package com.facens.grupo04_atdd.ia.orientacao.application.port.in;

import com.facens.grupo04_atdd.ia.orientacao.domain.RespostaDoAgente;

/** RF04: conversar com o agente de orientação (ele consulta dados e PROPÕE ações). */
public interface ConversarComAgenteUseCase {

    RespostaDoAgente conversar(Long alunoId, String mensagem);
}
