package com.facens.grupo04_atdd.classificacao.adapter.out.ml;

import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificadorDeCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.NivelCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.ResultadoDoModelo;
import com.facens.grupo04_atdd.compartilhado.api.ServicoIndisponivelException;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Adapter de saída: chama {@code POST /predict} do ml-service (FastAPI) por REST síncrono.
 * O RestClient recebido já vem com os timeouts do RNF01 (ver ClassificacaoConfig).
 */
public class FastApiClassificadorAdapter implements ClassificadorDeCompetencia {

    static final String MENSAGEM_INDISPONIVEL =
            "Serviço de classificação indisponível no momento. Tente novamente em instantes; "
                    + "o cadastro e a consulta continuam funcionando.";

    private final RestClient mlClient;

    public FastApiClassificadorAdapter(RestClient mlClient) {
        this.mlClient = mlClient;
    }

    @Override
    public ResultadoDoModelo classificar(PerfilDeCompetencia perfil) {
        PredictResponse resposta;
        try {
            resposta = mlClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(PredictRequest.de(perfil))
                    .retrieve()
                    .body(PredictResponse.class);
        } catch (HttpClientErrorException e) {
            // 4xx: o ml-service recusou a entrada (contrato divergente) — não adianta tentar de novo
            throw new IllegalArgumentException("Perfil recusado pelo modelo: " + e.getStatusCode(), e);
        } catch (RestClientException e) {
            // timeout, conexão recusada, 5xx ou corpo ilegível
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        }

        if (resposta == null || resposta.nivel() == null) {
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
        }
        try {
            return new ResultadoDoModelo(NivelCompetencia.doCodigo(resposta.nivel()),
                    resposta.probabilidade(), resposta.versaoModelo());
        } catch (IllegalArgumentException e) {
            throw new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        }
    }

    /** Contrato JSON do ml-service (snake_case, como no FastAPI). */
    record PredictRequest(
            @JsonProperty("anos_experiencia") double anosExperiencia,
            @JsonProperty("horas_estudo_semana") double horasEstudoSemana,
            @JsonProperty("cursos_concluidos") int cursosConcluidos,
            @JsonProperty("media_notas") double mediaNotas) {

        static PredictRequest de(PerfilDeCompetencia p) {
            return new PredictRequest(p.anosExperiencia(), p.horasEstudoSemana(), p.cursosConcluidos(), p.mediaNotas());
        }
    }

    record PredictResponse(
            String nivel,
            double probabilidade,
            Map<String, Double> probabilidades,
            @JsonProperty("versao_modelo") int versaoModelo) {
    }
}
