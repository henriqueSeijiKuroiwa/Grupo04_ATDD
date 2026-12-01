package com.facens.grupo04_atdd.ia.orientacao.application.port.in;

import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;

import java.util.List;

/** RF04: o colaborador autoriza ou recusa as ações propostas pelo agente. */
public interface DecidirAcaoUseCase {

    AcaoProposta autorizar(Long alunoId, String acaoId);

    AcaoProposta recusar(Long alunoId, String acaoId);

    List<AcaoProposta> listar(Long alunoId);
}
