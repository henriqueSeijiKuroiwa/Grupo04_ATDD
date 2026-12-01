package com.facens.grupo04_atdd.ia.orientacao.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface AcaoJpaRepository extends JpaRepository<AcaoPropostaEntity, String> {

    List<AcaoPropostaEntity> findTop30ByAlunoIdOrderByCriadaEmDesc(Long alunoId);
}
