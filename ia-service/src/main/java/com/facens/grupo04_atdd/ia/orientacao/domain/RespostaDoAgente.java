package com.facens.grupo04_atdd.ia.orientacao.domain;

import java.util.List;

/** Resposta do agente + ações que ele PROPÔS nesta conversa (nenhuma executada). */
public record RespostaDoAgente(String resposta, List<AcaoProposta> acoesPropostas) {
}
