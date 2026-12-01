package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.DadosDoColaborador;

/** Porta de saída para os dados NÃO pessoais do colaborador (core-service). */
public interface ColaboradorPort {

    /** @throws com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException se não existir */
    DadosDoColaborador obter(Long alunoId);
}
