package com.facens.grupo04_atdd.treinamento.adapter.out.colaborador;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.treinamento.application.port.out.VerificadorDeColaborador;

/** Adapter de saída: consulta o módulo aluno pelo serviço público dele. */
public class VerificadorDeColaboradorAdapter implements VerificadorDeColaborador {

    private final AlunoService alunoService;

    public VerificadorDeColaboradorAdapter(AlunoService alunoService) {
        this.alunoService = alunoService;
    }

    @Override
    public boolean existe(Long alunoId) {
        return alunoService.existe(alunoId);
    }
}
