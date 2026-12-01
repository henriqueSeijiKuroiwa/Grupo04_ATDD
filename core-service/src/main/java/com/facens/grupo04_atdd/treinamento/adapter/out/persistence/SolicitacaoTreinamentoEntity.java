package com.facens.grupo04_atdd.treinamento.adapter.out.persistence;

import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "tb_solicitacao_treinamento",
        indexes = @Index(name = "ix_treinamento_publicada", columnList = "publicada, status"))
public class SolicitacaoTreinamentoEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "solicitante_id", nullable = false)
    private Long solicitanteId;

    @Column(nullable = false)
    private int amostras;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusTreinamento status;

    @Column(nullable = false)
    private boolean publicada;

    @Column(name = "versao_modelo")
    private Integer versaoModelo;

    private Double acuracia;

    @Column(length = 500)
    private String mensagem;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected SolicitacaoTreinamentoEntity() {
    }

    static SolicitacaoTreinamentoEntity de(SolicitacaoDeTreinamento s) {
        SolicitacaoTreinamentoEntity e = new SolicitacaoTreinamentoEntity();
        e.id = s.id();
        e.solicitanteId = s.solicitanteId();
        e.amostras = s.amostras();
        e.status = s.status();
        e.publicada = s.publicada();
        e.versaoModelo = s.versaoModelo();
        e.acuracia = s.acuracia();
        e.mensagem = s.mensagem() == null ? null : s.mensagem().substring(0, Math.min(500, s.mensagem().length()));
        e.criadoEm = s.criadoEm();
        e.atualizadoEm = s.atualizadoEm();
        return e;
    }

    SolicitacaoDeTreinamento paraDominio() {
        return new SolicitacaoDeTreinamento(id, solicitanteId, amostras, status, publicada, versaoModelo,
                acuracia, mensagem, criadoEm, atualizadoEm);
    }
}
