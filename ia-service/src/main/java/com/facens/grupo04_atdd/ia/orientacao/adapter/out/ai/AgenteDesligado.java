package com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AgenteDeIa;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.RegistroDePropostas;

/** Sem OPENAI_API_KEY: a conversa responde 503 amigável; listar/autorizar/recusar continuam funcionando. */
public class AgenteDesligado implements AgenteDeIa {

    static final String MENSAGEM =
            "Assistente de IA desligado: configure OPENAI_API_KEY no .env. O restante do sistema funciona normalmente.";

    @Override
    public String responder(Long alunoId, String mensagem, RegistroDePropostas propostas) {
        throw new ServicoIndisponivelException(MENSAGEM);
    }
}
