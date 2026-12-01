package com.facens.grupo04_atdd.classificacao.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface ClassificacaoJpaRepository extends JpaRepository<ClassificacaoEntity, Long> {

    Optional<ClassificacaoEntity> findFirstByAlunoIdOrderByClassificadoEmDescIdDesc(Long alunoId);
}
