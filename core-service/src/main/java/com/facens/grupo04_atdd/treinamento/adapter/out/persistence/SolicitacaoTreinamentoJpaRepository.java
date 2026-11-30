package com.facens.grupo04_atdd.treinamento.adapter.out.persistence;

import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

interface SolicitacaoTreinamentoJpaRepository extends JpaRepository<SolicitacaoTreinamentoEntity, String> {

    List<SolicitacaoTreinamentoEntity> findAllByOrderByCriadoEmDesc(Pageable pagina);

    List<SolicitacaoTreinamentoEntity> findByPublicadaFalseAndStatusOrderByCriadoEmAsc(StatusTreinamento status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SolicitacaoTreinamentoEntity s set s.publicada = true where s.id = :id")
    int marcarPublicada(@Param("id") String id);
}
