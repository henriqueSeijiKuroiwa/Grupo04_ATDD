package com.facens.grupo04_atdd.ia.orientacao.adapter.out.persistence;

import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import com.facens.grupo04_atdd.ia.orientacao.domain.StatusDaAcao;
import com.facens.grupo04_atdd.ia.orientacao.domain.TipoDeAcao;
import jakarta.persistence.*;

import java.time.Instant;

/** Tabela própria do ia-service (prefixo ia_): o core-service não a lê nem escreve. */
@Entity
@Table(name = "ia_acao_proposta", indexes = @Index(name = "ix_ia_acao_aluno", columnList = "aluno_id, criada_em"))
public class AcaoPropostaEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "aluno_id", nullable = false)
    private Long alunoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoDeAcao tipo;

    @Column(name = "curso_id")
    private Long cursoId;

    @Column(length = 300)
    private String texto;

    @Column(length = 60)
    private String quando;

    @Column(length = 500)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusDaAcao status;

    @Column(length = 500)
    private String resultado;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "decidida_em")
    private Instant decididaEm;

    /** Lock otimista: duas autorizações simultâneas da mesma ação → a segunda falha. */
    @Version
    private Long versao;

    protected AcaoPropostaEntity() {
    }

    static AcaoPropostaEntity de(AcaoProposta a) {
        AcaoPropostaEntity e = new AcaoPropostaEntity();
        e.id = a.id();
        e.alunoId = a.alunoId();
        e.tipo = a.tipo();
        e.cursoId = a.cursoId();
        e.texto = cortar(a.texto(), 300);
        e.quando = cortar(a.quando(), 60);
        e.descricao = cortar(a.descricao(), 500);
        e.status = a.status();
        e.resultado = cortar(a.resultado(), 500);
        e.criadaEm = a.criadaEm();
        e.decididaEm = a.decididaEm();
        e.versao = a.versao();
        return e;
    }

    AcaoProposta paraDominio() {
        return new AcaoProposta(id, alunoId, tipo, cursoId, texto, quando, descricao, status, resultado,
                criadaEm, decididaEm, versao);
    }

    private static String cortar(String valor, int maximo) {
        return valor == null || valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }
}
