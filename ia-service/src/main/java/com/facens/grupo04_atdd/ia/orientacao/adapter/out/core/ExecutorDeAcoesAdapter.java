package com.facens.grupo04_atdd.ia.orientacao.adapter.out.core;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoRejeitadaException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.ExecutorDeAcoes;
import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Executa ações JÁ AUTORIZADAS. A matrícula reaproveita a regra de negócio do core
 * (POST /api/matriculas: assinatura, créditos), em vez de duplicá-la aqui.
 */
public class ExecutorDeAcoesAdapter implements ExecutorDeAcoes {

    private final RestClient core;

    public ExecutorDeAcoesAdapter(RestClient core) {
        this.core = core;
    }

    @Override
    public String executar(AcaoProposta acao) {
        return switch (acao.tipo()) {
            case MATRICULAR_EM_CURSO -> matricular(acao);
            case AGENDAR_LEMBRETE -> "Lembrete agendado para " + acao.quando() + ": " + acao.texto();
        };
    }

    private String matricular(AcaoProposta acao) {
        try {
            MatriculaJson m = core.post().uri("/api/matriculas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PedidoMatricula(acao.alunoId(), acao.cursoId()))
                    .retrieve()
                    .body(MatriculaJson.class);
            return "Matrícula #" + (m == null ? "?" : m.id()) + " criada no curso " + acao.cursoId() + ".";
        } catch (HttpClientErrorException e) {
            ErroJson erro = e.getResponseBodyAs(ErroJson.class);
            throw new AcaoRejeitadaException(erro != null && erro.mensagem() != null
                    ? erro.mensagem() : "Matrícula recusada pelo core-service (" + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException("core-service indisponível; a ação continua aguardando autorização.", e);
        }
    }

    record PedidoMatricula(Long alunoId, Long cursoId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MatriculaJson(Long id) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ErroJson(String mensagem) {
    }
}
