package com.facens.grupo04_atdd.ia.orientacao.adapter.out.knowledge;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.BuscaDocumentos;
import com.facens.grupo04_atdd.ia.orientacao.domain.TrechoDeDocumento;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/** Adapter de saída REST para o knowledge-service (FastAPI, POST /search). */
public class KnowledgeHttpAdapter implements BuscaDocumentos {

    static final String MENSAGEM_INDISPONIVEL = "Serviço de documentos institucionais indisponível no momento.";

    private final RestClient knowledge;

    public KnowledgeHttpAdapter(RestClient knowledge) {
        this.knowledge = knowledge;
    }

    @Override
    public List<TrechoDeDocumento> buscar(String consulta, int quantidade) {
        try {
            RespostaBusca resposta = knowledge.post().uri("/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PedidoBusca(consulta, quantidade))
                    .retrieve()
                    .body(RespostaBusca.class);
            if (resposta == null || resposta.resultados() == null) {
                return List.of();
            }
            return resposta.resultados().stream()
                    .map(r -> new TrechoDeDocumento(r.id(), r.titulo(), r.fonte(), r.cursos(), r.trecho(), r.score()))
                    .toList();
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        }
    }

    record PedidoBusca(String consulta, int k) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespostaBusca(List<Resultado> resultados) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resultado(String id, String titulo, String fonte, List<Long> cursos, String trecho, double score) {
    }
}
