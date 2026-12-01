package com.facens.grupo04_atdd.classificacao.adapter.out.colaborador;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.classificacao.application.port.out.DesempenhoDoColaborador;
import com.facens.grupo04_atdd.classificacao.domain.DesempenhoNaPlataforma;
import com.facens.grupo04_atdd.curso.application.MatriculaService;
import com.facens.grupo04_atdd.curso.domain.Matricula;

import java.util.Objects;

/**
 * Adapter de saída que consulta os módulos aluno e curso pelos seus serviços públicos
 * (nunca pelos repositórios internos deles).
 */
public class DesempenhoDoColaboradorAdapter implements DesempenhoDoColaborador {

    private final AlunoService alunoService;
    private final MatriculaService matriculaService;

    public DesempenhoDoColaboradorAdapter(AlunoService alunoService, MatriculaService matriculaService) {
        this.alunoService = alunoService;
        this.matriculaService = matriculaService;
    }

    @Override
    public DesempenhoNaPlataforma desempenho(Long alunoId) {
        Aluno aluno = alunoService.buscar(alunoId); // 404 se não existir

        double media = matriculaService.listarPorAluno(alunoId).stream()
                .filter(m -> "CONCLUIDO".equals(m.getStatus()))
                .map(Matricula::getNotaFinal)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        return new DesempenhoNaPlataforma(aluno.getCursosConcluidos(), Math.round(media * 100) / 100.0);
    }
}
