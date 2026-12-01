package com.facens.grupo04_atdd.treinamento.application.port.in;

import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;

import java.util.List;

/** RF05: o usuário acompanha o andamento das solicitações. */
public interface ConsultarTreinamentosUseCase {

    SolicitacaoDeTreinamento buscar(String id);

    List<SolicitacaoDeTreinamento> listarRecentes();
}
