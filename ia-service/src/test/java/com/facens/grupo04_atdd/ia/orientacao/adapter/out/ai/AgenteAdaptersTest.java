package com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.*;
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
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AgenteAdaptersTest {

    private ColaboradorPort colaboradores;
    private BuscaDocumentos busca;
    private CatalogoDeCursos catalogo;
    private RegistroDePropostas registro;
    private FerramentasDoAgente ferramentas;

    @BeforeEach
    void setUp() {
        colaboradores = mock(ColaboradorPort.class);
        busca = mock(BuscaDocumentos.class);
        catalogo = mock(CatalogoDeCursos.class);
        registro = mock(RegistroDePropostas.class);
        ferramentas = new FerramentasDoAgente(2L, colaboradores, busca, catalogo, registro);
        when(colaboradores.obter(2L)).thenReturn(new DadosDoColaborador(2L, "BASICO", 11, 3, null));
    }

    // ------------------------------------------------------------ ferramentas (@Tool)

    @Test
    void ferramentasExpostasAoLlmNaoRecebemIdDoColaborador() {
        ToolCallback[] callbacks = ToolCallbacks.from(ferramentas);

        Set<String> nomes = Arrays.stream(callbacks).map(c -> c.getToolDefinition().name()).collect(Collectors.toSet());
        assertEquals(Set.of("consultarMeuProgresso", "buscarDocumentosInstitucionais", "listarCatalogoDeCursos",
                "proporMatricula", "proporLembrete"), nomes);
        for (ToolCallback c : callbacks) {
            String esquema = c.getToolDefinition().inputSchema().toLowerCase();
            assertFalse(esquema.contains("aluno") || esquema.contains("colaborador"),
                    "RNF03: o LLM não escolhe de quem são os dados — " + c.getToolDefinition().name());
        }
        // ferramentas de ação deixam claro ao LLM que só propõem
        assertTrue(Arrays.stream(callbacks)
                .filter(c -> c.getToolDefinition().name().startsWith("propor"))
                .allMatch(c -> c.getToolDefinition().description().contains("NÃO executa")));
    }

    @Test
    void progressoUsaOColaboradorDaSessaoESemDadosPessoais() {
        String progresso = ferramentas.consultarMeuProgresso();

        verify(colaboradores).obter(2L);
        assertEquals("plano=BASICO, cursosConcluidos=11, creditosCursos=3, nivel=nao-classificado", progresso);
    }

    @Test
    void buscaECatalogoFormatadosParaOLlm() {
        when(busca.buscar("docker", 3)).thenReturn(List.of(
                new TrechoDeDocumento("DOC-05", "DevOps", "f", List.of(3L), "pipelines", 0.9)));
        when(catalogo.listar()).thenReturn(List.of(new CursoDoCatalogo(3L, "CI/CD", "d", "PREMIUM")));

        assertEquals("[DOC-05] DevOps (cursos [3]): pipelines", ferramentas.buscarDocumentosInstitucionais("docker"));
        assertEquals("3 - CI/CD (PREMIUM)", ferramentas.listarCatalogoDeCursos());
        when(busca.buscar("nada", 3)).thenReturn(List.of());
        assertEquals("Nenhum documento encontrado.", ferramentas.buscarDocumentosInstitucionais("nada"));
    }

    @Test
    void ferramentasDeAcaoApenasRegistramProposta() {
        when(registro.registrar(any())).thenReturn("aguardando autorização");

        assertEquals("aguardando autorização", ferramentas.proporMatricula(3L, "DevOps"));
        ferramentas.proporLembrete("Estudar", "2026-12-05 09:00");

        verify(registro).registrar(new PropostaDeAcao(TipoDeAcao.MATRICULAR_EM_CURSO, 3L, null, null, "DevOps"));
        verify(registro).registrar(new PropostaDeAcao(TipoDeAcao.AGENDAR_LEMBRETE, null, "Estudar", "2026-12-05 09:00", null));
    }

    // ------------------------------------------------------------ adapter Spring AI

    private static ChatModel modeloQueResponde(String texto) {
        ChatModel modelo = mock(ChatModel.class);
        when(modelo.getDefaultOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(modelo.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(texto)))));
        return modelo;
    }

    @Test
    void adapterEnviaRegrasEFerramentasAoLlm() {
        ChatModel modelo = modeloQueResponde("Sugiro CI/CD; autorize na tela.");
        SpringAiAgenteAdapter adapter = new SpringAiAgenteAdapter(ChatClient.builder(modelo).build(),
                colaboradores, busca, catalogo);

        assertEquals("Sugiro CI/CD; autorize na tela.", adapter.responder(2L, "quero docker", registro));

        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        verify(modelo).call(captor.capture());
        Prompt prompt = captor.getValue();
        assertTrue(prompt.getContents().contains("Você NÃO executa ações"));
        assertTrue(prompt.getContents().contains("quero docker"));
        ToolCallingChatOptions opcoes = (ToolCallingChatOptions) prompt.getOptions();
        assertEquals(5, opcoes.getToolCallbacks().size());
    }

    @Test
    void falhaDoLlmViraIndisponivel() {
        ChatModel modelo = mock(ChatModel.class);
        when(modelo.getDefaultOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(modelo.call(any(Prompt.class))).thenThrow(new RuntimeException("timeout"));
        SpringAiAgenteAdapter adapter = new SpringAiAgenteAdapter(ChatClient.builder(modelo).build(),
                colaboradores, busca, catalogo);

        assertThrows(ServicoIndisponivelException.class, () -> adapter.responder(2L, "oi", registro));
    }

    @Test
    void semChaveOAgenteResponde503SemChamarNada() {
        ServicoIndisponivelException ex = assertThrows(ServicoIndisponivelException.class,
                () -> new AgenteDesligado().responder(2L, "oi", registro));
        assertTrue(ex.getMessage().contains("OPENAI_API_KEY"));
        verifyNoInteractions(registro);
    }
}
