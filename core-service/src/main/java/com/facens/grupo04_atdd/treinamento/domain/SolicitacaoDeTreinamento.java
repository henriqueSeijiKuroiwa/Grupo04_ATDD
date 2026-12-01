package com.facens.grupo04_atdd.treinamento.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * RF05: solicitação de treinamento de modelo acompanhada pelo usuário.
 * As regras de transição ficam aqui (e não no listener): mensagens repetidas
 * ou fora de ordem não fazem o status "voltar".
 */
public class SolicitacaoDeTreinamento {

    public static final int AMOSTRAS_MINIMAS = 500;
    public static final int AMOSTRAS_MAXIMAS = 20_000;
    public static final int AMOSTRAS_PADRAO = 3_000;

    private final String id;
    private final Long solicitanteId;
    private final int amostras;
    private final Instant criadoEm;
    private StatusTreinamento status;
    private boolean publicada;
    private Integer versaoModelo;
    private Double acuracia;
    private String mensagem;
    private Instant atualizadoEm;

    public SolicitacaoDeTreinamento(String id, Long solicitanteId, int amostras, StatusTreinamento status,
                                    boolean publicada, Integer versaoModelo, Double acuracia, String mensagem,
                                    Instant criadoEm, Instant atualizadoEm) {
        this.id = Objects.requireNonNull(id);
        this.solicitanteId = Objects.requireNonNull(solicitanteId);
        this.amostras = amostras;
        this.status = Objects.requireNonNull(status);
        this.publicada = publicada;
        this.versaoModelo = versaoModelo;
        this.acuracia = acuracia;
        this.mensagem = mensagem;
        this.criadoEm = Objects.requireNonNull(criadoEm);
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm);
    }

    public static SolicitacaoDeTreinamento nova(String id, Long solicitanteId, int amostras, Instant agora) {
        if (amostras < AMOSTRAS_MINIMAS || amostras > AMOSTRAS_MAXIMAS) {
            throw new IllegalArgumentException(
                    "amostras deve estar entre " + AMOSTRAS_MINIMAS + " e " + AMOSTRAS_MAXIMAS);
        }
        return new SolicitacaoDeTreinamento(id, solicitanteId, amostras, StatusTreinamento.PENDENTE,
                false, null, null, null, agora, agora);
    }

    /** O broker confirmou o recebimento da mensagem. */
    public void marcarPublicada() {
        this.publicada = true;
    }

    /**
     * Aplica uma atualização vinda do worker.
     *
     * @return true se o status mudou; false se a mensagem era repetida ou atrasada (ignorada)
     */
    public boolean aplicar(ResultadoDeTreinamento resultado, Instant agora) {
        if (!id.equals(resultado.jobId())) {
            throw new IllegalArgumentException("Resultado de outro job: " + resultado.jobId());
        }
        StatusTreinamento novo = resultado.status();
        if (novo == null || novo == StatusTreinamento.PENDENTE) {
            throw new IllegalArgumentException("Status inválido vindo do worker: " + novo);
        }
        if (status.terminal() || novo == status) {
            return false; // já terminou, ou mensagem repetida
        }
        // Se o worker respondeu, a mensagem com certeza passou pela fila
        this.publicada = true;
        this.status = novo;
        if (novo == StatusTreinamento.CONCLUIDO) {
            this.versaoModelo = resultado.versaoModelo();
            this.acuracia = resultado.acuracia();
            this.mensagem = null;
        } else if (novo == StatusTreinamento.FALHOU) {
            this.mensagem = resultado.mensagem();
        }
        this.atualizadoEm = agora;
        return true;
    }

    public String id() { return id; }
    public Long solicitanteId() { return solicitanteId; }
    public int amostras() { return amostras; }
    public StatusTreinamento status() { return status; }
    public boolean publicada() { return publicada; }
    public Integer versaoModelo() { return versaoModelo; }
    public Double acuracia() { return acuracia; }
    public String mensagem() { return mensagem; }
    public Instant criadoEm() { return criadoEm; }
    public Instant atualizadoEm() { return atualizadoEm; }
}
