package com.facens.grupo04_atdd.classificacao.adapter.out.persistence;

import com.facens.grupo04_atdd.classificacao.domain.Classificacao;
import com.facens.grupo04_atdd.classificacao.domain.NivelCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import jakarta.persistence.*;

import java.time.Instant;

/** Modelo de persistência (JPA) — separado do domínio, que não conhece anotações JPA. */
@Entity
@Table(name = "tb_classificacao_competencia",
        indexes = @Index(name = "ix_classificacao_aluno", columnList = "aluno_id, classificado_em"))
public class ClassificacaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aluno_id", nullable = false)
    private Long alunoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelCompetencia nivel;

    @Column(nullable = false)
    private double probabilidade;

    @Column(name = "versao_modelo", nullable = false)
    private int versaoModelo;

    @Column(name = "anos_experiencia", nullable = false)
    private double anosExperiencia;

    @Column(name = "horas_estudo_semana", nullable = false)
    private double horasEstudoSemana;

    @Column(name = "cursos_concluidos", nullable = false)
    private int cursosConcluidos;

    @Column(name = "media_notas", nullable = false)
    private double mediaNotas;

    @Column(name = "classificado_em", nullable = false)
    private Instant classificadoEm;

    protected ClassificacaoEntity() {
    }

    static ClassificacaoEntity de(Classificacao c) {
        ClassificacaoEntity e = new ClassificacaoEntity();
        e.id = c.id();
        e.alunoId = c.alunoId();
        e.nivel = c.nivel();
        e.probabilidade = c.probabilidade();
        e.versaoModelo = c.versaoModelo();
        e.anosExperiencia = c.perfil().anosExperiencia();
        e.horasEstudoSemana = c.perfil().horasEstudoSemana();
        e.cursosConcluidos = c.perfil().cursosConcluidos();
        e.mediaNotas = c.perfil().mediaNotas();
        e.classificadoEm = c.classificadoEm();
        return e;
    }

    Classificacao paraDominio() {
        return new Classificacao(id, alunoId,
                new PerfilDeCompetencia(anosExperiencia, horasEstudoSemana, cursosConcluidos, mediaNotas),
                nivel, probabilidade, versaoModelo, classificadoEm);
    }
}
