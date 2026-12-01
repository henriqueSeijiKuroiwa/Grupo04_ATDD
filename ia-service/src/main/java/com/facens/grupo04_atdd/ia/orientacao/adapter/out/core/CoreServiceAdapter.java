package com.facens.grupo04_atdd.ia.orientacao.adapter.out.core;

import com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.CatalogoDeCursos;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.ColaboradorPort;
import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;
import com.facens.grupo04_atdd.ia.orientacao.domain.DadosDoColaborador;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Arrays;
import java.util.List;

/**
 * Adapter de saída REST para o core-service (chamada interna, fora do gateway).
 * RNF03: o JSON do core traz o nome do colaborador, mas este adapter só lê
 * plano e métricas — o nome nem é desserializado.
 */
public class CoreServiceAdapter implements CatalogoDeCursos, ColaboradorPort {

    static final String MENSAGEM_INDISPONIVEL = "core-service indisponível no momento.";

    protected final RestClient core;

    public CoreServiceAdapter(RestClient core) {
        this.core = core;
    }

    @Override
    public List<CursoDoCatalogo> listar() {
        try {
            CursoJson[] cursos = core.get().uri("/api/cursos").retrieve().body(CursoJson[].class);
            return cursos == null ? List.of() : Arrays.stream(cursos)
                    .map(c -> new CursoDoCatalogo(c.id(), c.titulo(), c.descricao(), c.planoRequerido()))
                    .toList();
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        }
    }

    @Override
    public DadosDoColaborador obter(Long alunoId) {
        MetricasJson metricas;
        try {
            metricas = core.get().uri("/api/alunos/{id}", alunoId).retrieve().body(MetricasJson.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RecursoNaoEncontradoException("Aluno não encontrado");
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        }
        if (metricas == null) {
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
        }
        return new DadosDoColaborador(alunoId, metricas.plano(), metricas.cursosConcluidos(),
                metricas.creditosCursos(), nivel(alunoId));
    }

    /** Nível do RF02 é opcional: sem classificação (404) ou com erro, segue sem ele. */
    private String nivel(Long alunoId) {
        try {
            NivelJson n = core.get().uri("/api/alunos/{id}/classificacao", alunoId).retrieve().body(NivelJson.class);
            return n == null ? null : n.nivel();
        } catch (RestClientException e) {
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CursoJson(Long id, String titulo, String descricao, String planoRequerido) {
    }

    /** Propositalmente SEM o campo nome. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MetricasJson(String plano, int cursosConcluidos, int creditosCursos) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record NivelJson(String nivel) {
    }
}
