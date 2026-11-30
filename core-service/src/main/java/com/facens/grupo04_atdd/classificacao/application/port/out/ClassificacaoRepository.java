package com.facens.grupo04_atdd.classificacao.application.port.out;

import com.facens.grupo04_atdd.classificacao.domain.Classificacao;

import java.util.Optional;

/** Porta de saída para persistir o histórico de classificações. */
public interface ClassificacaoRepository {

    Classificacao salvar(Classificacao classificacao);

    Optional<Classificacao> ultimaDoAluno(Long alunoId);
}
