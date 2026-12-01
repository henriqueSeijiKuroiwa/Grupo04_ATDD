package com.facens.grupo04_atdd.classificacao.application.port.out;

import com.facens.grupo04_atdd.classificacao.domain.DesempenhoNaPlataforma;

/**
 * Porta de saída para os dados que outros módulos (aluno, curso) têm do colaborador.
 *
 * @throws com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException se o colaborador não existir
 */
public interface DesempenhoDoColaborador {

    DesempenhoNaPlataforma desempenho(Long alunoId);
}
