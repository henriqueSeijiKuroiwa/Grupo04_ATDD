package com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Usa o ChatClient real do Spring AI sobre um ChatModel falso (nenhuma chamada à OpenAI). */
class SpringAiGeradorDeRecomendacaoTest {

    private static final DadosDoColaborador COLABORADOR = new DadosDoColaborador(2L, "BASICO", 11, 0, "intermediario");
    private static final List<TrechoDeDocumento> TRECHOS = List.of(
            new TrechoDeDocumento("DOC-05", "Trilha DevOps", "Catálogo", List.of(3L), "pipelines docker", 0.8));
    private static final List<CursoDoCatalogo> CATALOGO = List.of(new CursoDoCatalogo(3L, "CI/CD", "d", "PREMIUM"));

    private ChatModel modelo;
    private SpringAiGeradorDeRecomendacao gerador;

    @BeforeEach
    void setUp() {
        modelo = mock(ChatModel.class);
        gerador = new SpringAiGeradorDeRecomendacao(ChatClient.builder(modelo).build());
    }

    private void responder(String texto) {
        when(modelo.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(texto)))));
    }

    @Test
    void converteRespostaEstruturadaDoLlm() {
        responder("{\"recomendacoes\":[{\"cursoId\":3,\"justificativa\":\"Docker na prática.\",\"documentoId\":\"DOC-05\"}]}");

        List<SugestaoDoModelo> sugestoes = gerador.gerar(COLABORADOR, "docker", TRECHOS, CATALOGO);

        assertEquals(List.of(new SugestaoDoModelo(3L, "Docker na prática.", "DOC-05")), sugestoes);
        assertTrue(gerador.disponivel());
    }

    @Test
    void promptTrazRegrasDocumentosDelimitadosECatalogoMasNaoDadosPessoais() {
        responder("{\"recomendacoes\":[]}");

        gerador.gerar(COLABORADOR, "docker", TRECHOS, CATALOGO);

        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        verify(modelo).call(captor.capture());
        String prompt = captor.getValue().getContents();
        assertTrue(prompt.contains("SOMENTE os documentos"), prompt);
        assertTrue(prompt.contains("<documentos>") && prompt.contains("[DOC-05]"), prompt);
        assertTrue(prompt.contains("3 - CI/CD (PREMIUM)"), prompt);
        assertTrue(prompt.contains("id=2, nível=intermediario"), prompt);
        assertFalse(prompt.toLowerCase().contains("nome"), "RNF03: nenhum dado pessoal vai ao LLM");
    }

    @Test
    void respostaVaziaViraListaVazia() {
        responder("{}");

        assertTrue(gerador.gerar(COLABORADOR, "docker", TRECHOS, CATALOGO).isEmpty());
    }

    @Test
    void falhaDoLlmViraServicoIndisponivel() {
        when(modelo.call(any(Prompt.class))).thenThrow(new RuntimeException("401 Unauthorized"));

        assertThrows(ServicoIndisponivelException.class, () -> gerador.gerar(COLABORADOR, "docker", TRECHOS, CATALOGO));
    }

    @Test
    void geradorDesligadoNaoChamaNada() {
        GeradorDesligado desligado = new GeradorDesligado();

        assertFalse(desligado.disponivel());
        assertThrows(ServicoIndisponivelException.class, () -> desligado.gerar(COLABORADOR, "x", TRECHOS, CATALOGO));
    }
}
