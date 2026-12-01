package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;

import java.util.List;
import java.util.Optional;

public interface AcaoRepository {

    /** @throws AcaoEmConflitoException se outra requisição alterou a ação ao mesmo tempo */
    AcaoProposta salvar(AcaoProposta acao);

    Optional<AcaoProposta> buscar(String id);

    List<AcaoProposta> listarPorAluno(Long alunoId);
}
