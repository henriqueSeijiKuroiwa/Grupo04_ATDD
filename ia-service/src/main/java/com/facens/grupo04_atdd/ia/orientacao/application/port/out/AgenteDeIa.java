package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

/** Porta de saída para o LLM com ferramentas (Spring AI tool calling). */
public interface AgenteDeIa {

    /**
     * As ferramentas ficam presas ao alunoId informado aqui (o LLM não escolhe de quem são os dados).
     *
     * @throws com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException sem chave ou LLM fora
     */
    String responder(Long alunoId, String mensagem, RegistroDePropostas propostas);
}
