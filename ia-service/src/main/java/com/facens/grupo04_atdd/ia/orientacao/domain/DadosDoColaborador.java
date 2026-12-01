package com.facens.grupo04_atdd.ia.orientacao.domain;

/**
 * O que a IA pode saber do colaborador (RNF03): só ID e métricas.
 * Nome, e-mail e demais dados pessoais NÃO entram aqui e nunca chegam ao LLM.
 */
public record DadosDoColaborador(Long alunoId, String plano, int cursosConcluidos, int creditosCursos, String nivel) {

    /** Nível do RF02, ou "nao-classificado" se o colaborador ainda não fez a avaliação. */
    public String nivelOuPadrao() {
        return nivel == null || nivel.isBlank() ? "nao-classificado" : nivel;
    }
}
