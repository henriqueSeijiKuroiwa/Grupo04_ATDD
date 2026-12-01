package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.PropostaDeAcao;

/**
 * Entregue às ferramentas do agente: a ÚNICA coisa que elas podem fazer com ações
 * é registrar uma proposta. Executar não está ao alcance do LLM.
 */
@FunctionalInterface
public interface RegistroDePropostas {

    /** @return texto devolvido ao LLM (ex.: "ação X aguardando autorização") */
    String registrar(PropostaDeAcao proposta);
}
