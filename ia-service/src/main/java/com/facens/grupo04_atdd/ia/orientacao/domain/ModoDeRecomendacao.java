package com.facens.grupo04_atdd.ia.orientacao.domain;

public enum ModoDeRecomendacao {
    /** RAG completo: documentos recuperados + LLM (Spring AI). */
    IA,
    /** Sem LLM (sem chave ou OpenAI fora): só a recuperação documental decide. */
    SEM_IA
}
