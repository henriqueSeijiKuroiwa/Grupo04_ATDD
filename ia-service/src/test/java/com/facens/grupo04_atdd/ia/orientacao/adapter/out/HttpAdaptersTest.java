package com.facens.grupo04_atdd.ia.orientacao.adapter.out;

import com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.core.CoreServiceAdapter;
import com.facens.grupo04_atdd.ia.orientacao.adapter.out.knowledge.KnowledgeHttpAdapter;
import com.facens.grupo04_atdd.ia.orientacao.domain.DadosDoColaborador;
import com.facens.grupo04_atdd.ia.orientacao.domain.TrechoDeDocumento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

/** Adapters REST contra um servidor simulado (MockRestServiceServer). */
class HttpAdaptersTest {

    private MockRestServiceServer servidor;
    private RestClient cliente;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://servico");
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = builder.build();
    }

    // ------------------------------------------------------------ knowledge-service

    @Test
    void knowledgeEnviaConsultaEConverteResultados() {
        servidor.expect(requestTo("http://servico/search")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"consulta\":\"docker\",\"k\":4}"))
                .andRespond(withSuccess("""
                        {"consulta":"docker","resultados":[{"id":"DOC-05","titulo":"DevOps","fonte":"Catálogo",
                         "cursos":[3],"trecho":"pipelines","score":0.8,"extra":true}]}""", MediaType.APPLICATION_JSON));

        List<TrechoDeDocumento> trechos = new KnowledgeHttpAdapter(cliente).buscar("docker", 4);

        assertEquals(List.of(new TrechoDeDocumento("DOC-05", "DevOps", "Catálogo", List.of(3L), "pipelines", 0.8)), trechos);
        servidor.verify();
    }

    @Test
    void knowledgeSemResultadosOuForaDoAr() {
        servidor.expect(requestTo("http://servico/search")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertTrue(new KnowledgeHttpAdapter(cliente).buscar("x", 3).isEmpty());

        servidor.reset();
        servidor.expect(requestTo("http://servico/search")).andRespond(withServerError());
        assertThrows(ServicoIndisponivelException.class, () -> new KnowledgeHttpAdapter(cliente).buscar("x", 3));
    }

    // ------------------------------------------------------------ core-service

    @Test
    void coreDevolveSoMetricasENivelSemONome() {
        servidor.expect(requestTo("http://servico/api/alunos/2")).andRespond(withSuccess(
                "{\"id\":2,\"nome\":\"Maria Souza\",\"plano\":\"BASICO\",\"cursosConcluidos\":11,\"creditosCursos\":2}",
                MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("http://servico/api/alunos/2/classificacao")).andRespond(withSuccess(
                "{\"nivel\":\"intermediario\",\"probabilidade\":0.8}", MediaType.APPLICATION_JSON));

        DadosDoColaborador dados = new CoreServiceAdapter(cliente).obter(2L);

        assertEquals(new DadosDoColaborador(2L, "BASICO", 11, 2, "intermediario"), dados);
        assertFalse(dados.toString().contains("Maria"), "RNF03: o nome não sai do adapter");
    }

    @Test
    void coreSemClassificacaoSegueSemNivel() {
        servidor.expect(requestTo("http://servico/api/alunos/1")).andRespond(withSuccess(
                "{\"plano\":\"NENHUM\",\"cursosConcluidos\":0,\"creditosCursos\":0}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("http://servico/api/alunos/1/classificacao")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertNull(new CoreServiceAdapter(cliente).obter(1L).nivel());
    }

    @Test
    void coreColaboradorInexistenteOuForaDoAr() {
        servidor.expect(requestTo("http://servico/api/alunos/9")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThrows(RecursoNaoEncontradoException.class, () -> new CoreServiceAdapter(cliente).obter(9L));

        servidor.reset();
        servidor.expect(requestTo("http://servico/api/alunos/9")).andRespond(withServerError());
        assertThrows(ServicoIndisponivelException.class, () -> new CoreServiceAdapter(cliente).obter(9L));
    }

    @Test
    void coreListaCatalogo() {
        servidor.expect(requestTo("http://servico/api/cursos")).andRespond(withSuccess(
                "[{\"id\":3,\"titulo\":\"CI/CD\",\"descricao\":\"d\",\"planoRequerido\":\"PREMIUM\"}]", MediaType.APPLICATION_JSON));

        assertEquals("CI/CD", new CoreServiceAdapter(cliente).listar().get(0).titulo());

        servidor.reset();
        servidor.expect(requestTo("http://servico/api/cursos")).andRespond(withServerError());
        assertThrows(ServicoIndisponivelException.class, () -> new CoreServiceAdapter(cliente).listar());
    }
}
