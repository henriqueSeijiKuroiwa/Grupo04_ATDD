package com.facens.grupo04_atdd.ia.orientacao.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * RF04 / RNF03 — ação que ALTERA dados, proposta pelo agente de IA.
 * Nasce AGUARDANDO_AUTORIZACAO e só é executada depois que o próprio colaborador autoriza.
 *
 * <pre>
 * AGUARDANDO_AUTORIZACAO ──autorizar──▶ EM_EXECUCAO ──▶ EXECUTADA | FALHOU
 *          │                               │ (executor fora do ar)
 *          └──recusar──▶ RECUSADA          └──────▶ volta para AGUARDANDO_AUTORIZACAO
 * </pre>
 */
public class AcaoProposta {

    private final String id;
    private final Long alunoId;
    private final TipoDeAcao tipo;
    private final Long cursoId;
    private final String texto;
    private final String quando;
    private final String descricao;
    private final Instant criadaEm;
    private StatusDaAcao status;
    private String resultado;
    private Instant decididaEm;
    private final Long versao;

    public AcaoProposta(String id, Long alunoId, TipoDeAcao tipo, Long cursoId, String texto, String quando,
                        String descricao, StatusDaAcao status, String resultado, Instant criadaEm,
                        Instant decididaEm, Long versao) {
        this.id = Objects.requireNonNull(id);
        this.alunoId = Objects.requireNonNull(alunoId);
        this.tipo = Objects.requireNonNull(tipo);
        this.cursoId = cursoId;
        this.texto = texto;
        this.quando = quando;
        this.descricao = descricao;
        this.status = Objects.requireNonNull(status);
        this.resultado = resultado;
        this.criadaEm = Objects.requireNonNull(criadaEm);
        this.decididaEm = decididaEm;
        this.versao = versao;
    }

    public static AcaoProposta matricula(String id, Long alunoId, CursoDoCatalogo curso, String motivo, Instant agora) {
        return new AcaoProposta(id, alunoId, TipoDeAcao.MATRICULAR_EM_CURSO, curso.id(), null, null,
                "Matricular no curso \"" + curso.titulo() + "\"" + complemento(motivo),
                StatusDaAcao.AGUARDANDO_AUTORIZACAO, null, agora, null, null);
    }

    public static AcaoProposta lembrete(String id, Long alunoId, String texto, String quando, Instant agora) {
        if (texto == null || texto.isBlank() || quando == null || quando.isBlank()) {
            throw new IllegalArgumentException("Lembrete precisa de texto e de data/hora");
        }
        return new AcaoProposta(id, alunoId, TipoDeAcao.AGENDAR_LEMBRETE, null, texto.trim(), quando.trim(),
                "Agendar lembrete para " + quando.trim() + ": " + texto.trim(),
                StatusDaAcao.AGUARDANDO_AUTORIZACAO, null, agora, null, null);
    }

    private static String complemento(String motivo) {
        return motivo == null || motivo.isBlank() ? "" : " — " + motivo.trim();
    }

    /** RNF03: cada colaborador só enxerga e decide as próprias ações. */
    public boolean pertenceA(Long colaboradorId) {
        return alunoId.equals(colaboradorId);
    }

    /** Autorização explícita do colaborador: a única porta de entrada para a execução. */
    public void autorizar(Instant agora) {
        exigirAguardando();
        this.status = StatusDaAcao.EM_EXECUCAO;
        this.decididaEm = agora;
    }

    public void recusar(Instant agora) {
        exigirAguardando();
        this.status = StatusDaAcao.RECUSADA;
        this.decididaEm = agora;
    }

    public void concluir(String resultado) {
        exigirEmExecucao();
        this.status = StatusDaAcao.EXECUTADA;
        this.resultado = resultado;
    }

    public void falhar(String motivo) {
        exigirEmExecucao();
        this.status = StatusDaAcao.FALHOU;
        this.resultado = motivo;
    }

    /** O serviço que executa estava fora do ar: nada aconteceu, o colaborador pode tentar de novo. */
    public void devolverParaAutorizacao() {
        exigirEmExecucao();
        this.status = StatusDaAcao.AGUARDANDO_AUTORIZACAO;
        this.decididaEm = null;
    }

    private void exigirAguardando() {
        if (status != StatusDaAcao.AGUARDANDO_AUTORIZACAO) {
            throw new IllegalStateException("Esta ação já foi decidida (" + status + ")");
        }
    }

    private void exigirEmExecucao() {
        if (status != StatusDaAcao.EM_EXECUCAO) {
            throw new IllegalStateException("A ação não está em execução (" + status + ")");
        }
    }

    public String id() { return id; }
    public Long alunoId() { return alunoId; }
    public TipoDeAcao tipo() { return tipo; }
    public Long cursoId() { return cursoId; }
    public String texto() { return texto; }
    public String quando() { return quando; }
    public String descricao() { return descricao; }
    public StatusDaAcao status() { return status; }
    public String resultado() { return resultado; }
    public Instant criadaEm() { return criadaEm; }
    public Instant decididaEm() { return decididaEm; }
    public Long versao() { return versao; }
}
