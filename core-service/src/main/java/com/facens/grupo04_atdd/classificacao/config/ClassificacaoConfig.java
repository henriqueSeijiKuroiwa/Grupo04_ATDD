package com.facens.grupo04_atdd.classificacao.config;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.classificacao.adapter.out.colaborador.DesempenhoDoColaboradorAdapter;
import com.facens.grupo04_atdd.classificacao.adapter.out.ml.FastApiClassificadorAdapter;
import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificacaoRepository;
import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificadorDeCompetencia;
import com.facens.grupo04_atdd.classificacao.application.port.out.DesempenhoDoColaborador;
import com.facens.grupo04_atdd.classificacao.application.service.ClassificacaoService;
import com.facens.grupo04_atdd.curso.application.MatriculaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Duration;

/**
 * Composição do módulo hexagonal: liga as portas aos adapters.
 * É o único lugar que conhece as duas pontas.
 */
@Configuration
public class ClassificacaoConfig {

    /**
     * Cliente do ml-service com o orçamento do RNF01: conexão + leitura ≤ 2 s.
     * Estourou o tempo → ServicoIndisponivelException → HTTP 503 amigável.
     */
    @Bean
    public RestClient mlRestClient(@Value("${ml.url}") String url,
                            @Value("${ml.connect-timeout}") Duration connectTimeout,
                            @Value("${ml.read-timeout}") Duration readTimeout) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(connectTimeout);
        fabrica.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    @Bean
    ClassificadorDeCompetencia classificadorDeCompetencia(RestClient mlRestClient) {
        return new FastApiClassificadorAdapter(mlRestClient);
    }

    @Bean
    DesempenhoDoColaborador desempenhoDoColaborador(AlunoService alunoService, MatriculaService matriculaService) {
        return new DesempenhoDoColaboradorAdapter(alunoService, matriculaService);
    }

    @Bean
    ClassificacaoService classificacaoService(DesempenhoDoColaborador desempenho,
                                              ClassificadorDeCompetencia classificador,
                                              ClassificacaoRepository repositorio) {
        return new ClassificacaoService(desempenho, classificador, repositorio, Clock.systemUTC());
    }
}
