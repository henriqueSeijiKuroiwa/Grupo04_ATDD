package com.facens.grupo04_atdd.aluno.api;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.gamificacao.domain.Badge;

import java.util.List;

/** Visão pública do colaborador (não expõe a entidade JPA). */
public record AlunoResponseDTO(
        Long id,
        String nome,
        String plano,
        int cursosConcluidos,
        int creditosCursos,
        int moedas,
        boolean voucherAtivo,
        int pontosRanking,
        List<String> badges
) {
    public static AlunoResponseDTO de(Aluno aluno) {
        return new AlunoResponseDTO(
                aluno.getId(),
                aluno.getNome(),
                aluno.getPlano(),
                aluno.getCursosConcluidos(),
                aluno.getCreditosCursos(),
                aluno.getMoedas(),
                aluno.isVoucherAtivo(),
                aluno.getPontosRanking(),
                aluno.getBadges().stream().map(Badge::getNome).sorted().toList()
        );
    }
}
