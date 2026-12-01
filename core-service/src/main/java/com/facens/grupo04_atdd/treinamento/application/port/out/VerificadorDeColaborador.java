package com.facens.grupo04_atdd.treinamento.application.port.out;

/** Porta de saída para o módulo aluno: o solicitante precisa existir. */
public interface VerificadorDeColaborador {

    boolean existe(Long alunoId);
}
