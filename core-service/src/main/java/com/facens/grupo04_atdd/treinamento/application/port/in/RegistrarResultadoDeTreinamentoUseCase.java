package com.facens.grupo04_atdd.treinamento.application.port.in;

import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;

/** RF05: atualiza o status a partir do que o worker publicou em ml.training.results. */
public interface RegistrarResultadoDeTreinamentoUseCase {

    void registrar(ResultadoDeTreinamento resultado);
}
