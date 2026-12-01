package com.facens.grupo04_atdd.ia.orientacao.config;

import com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai.AgenteDesligado;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai.GeradorDesligado;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai.SpringAiAgenteAdapter;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai.SpringAiGeradorDeRecomendacao;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.core.CoreServiceAdapter;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.core.ExecutorDeAcoesAdapter;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AcaoRepository;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.AgenteDeIa;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.ExecutorDeAcoes;
import com.facens.grupo04_atdd.ia.orientacao.application.service.AgenteService;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.knowledge.KnowledgeHttpAdapter;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.BuscaDocumentos;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.GeradorDeRecomendacao;
import com.facens.grupo04_atdd.ia.orientacao.application.service.RecomendacaoService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.Set;

/** Composição do módulo hexagonal de orientação: liga portas e adapters. */
@Configuration
public class OrientacaoConfig {

    /** Valores que significam "sem chave" (o compose usa sem-chave quando OPENAI_API_KEY está vazia). */
    static final Set<String> SEM_CHAVE = Set.of("", "sem-chave", "placeholder", "insira_sua_chave_aqui");

    public static boolean chaveConfigurada(String chave) {
        return chave != null && !SEM_CHAVE.contains(chave.trim());
    }

    public static RestClient cliente(RestClient.Builder builder, String url, Duration leitura) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(leitura);
        return builder.clone().baseUrl(url).requestFactory(fabrica).build();
    }

    @Bean
    CoreServiceAdapter coreServiceAdapter(RestClient.Builder builder, @Value("${core.url}") String url) {
        return new CoreServiceAdapter(cliente(builder, url, Duration.ofSeconds(5)));
    }

    @Bean
    BuscaDocumentos buscaDocumentos(RestClient.Builder builder, @Value("${knowledge.url}") String url) {
        return new KnowledgeHttpAdapter(cliente(builder, url, Duration.ofSeconds(5)));
    }

    /** Sem OPENAI_API_KEY o sistema sobe normalmente e a IA generativa fica desligada. */
    @Bean
    GeradorDeRecomendacao geradorDeRecomendacao(@Value("${spring.ai.openai.api-key:}") String chave,
                                                ObjectProvider<ChatClient.Builder> chatClient) {
        return chaveConfigurada(chave)
                ? new SpringAiGeradorDeRecomendacao(chatClient.getObject().build())
                : new GeradorDesligado();
    }

    @Bean
    RecomendacaoService recomendacaoService(CoreServiceAdapter core, BuscaDocumentos busca,
                                            GeradorDeRecomendacao gerador) {
        return new RecomendacaoService(core, busca, core, gerador);
    }

    // ------------------------------------------------------------ RF04: agente com autorização

    @Bean
    ExecutorDeAcoes executorDeAcoes(RestClient.Builder builder, @Value("${core.url}") String url) {
        return new ExecutorDeAcoesAdapter(cliente(builder, url, Duration.ofSeconds(5)));
    }

    @Bean
    AgenteDeIa agenteDeIa(@Value("${spring.ai.openai.api-key:}") String chave,
                          ObjectProvider<ChatClient.Builder> chatClient,
                          CoreServiceAdapter core, BuscaDocumentos busca) {
        return chaveConfigurada(chave)
                ? new SpringAiAgenteAdapter(chatClient.getObject().build(), core, busca, core)
                : new AgenteDesligado();
    }

    @Bean
    AgenteService agenteService(AgenteDeIa agente, CoreServiceAdapter core, AcaoRepository acoes,
                                ExecutorDeAcoes executor) {
        return new AgenteService(agente, core, core, acoes, executor,
                () -> UUID.randomUUID().toString(), Clock.systemUTC());
    }
}
