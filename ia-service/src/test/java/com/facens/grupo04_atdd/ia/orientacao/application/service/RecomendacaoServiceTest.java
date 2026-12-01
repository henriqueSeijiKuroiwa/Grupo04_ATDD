package com.facens.grupo04_atdd.ia.orientacao.application.service;

import com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.BuscaDocumentos;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.CatalogoDeCursos;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.ColaboradorPort;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.GeradorDeRecomendacao;
import com.facens.grupo04_atdd.ia.orientacao.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecomendacaoServiceTest {

    @Mock private ColaboradorPort colaboradores;
    @Mock private BuscaDocumentos busca;
    @Mock private CatalogoDeCursos catalogo;
    @Mock private GeradorDeRecomendacao gerador;

    private RecomendacaoService service;

    private static final TrechoDeDocumento DEVOPS =
            new TrechoDeDocumento("DOC-05", "Trilha DevOps", "Catálogo, DevOps", List.of(3L), "pipelines", 0.8);
    private static final TrechoDeDocumento BACKEND =
            new TrechoDeDocumento("DOC-03", "Trilha Back-end", "Catálogo, Back-end", List.of(1L, 3L), "apis", 0.5);
    private static final TrechoDeDocumento NIVEL =
            new TrechoDeDocumento("DOC-02", "Por nível", "Política, seção 4", List.of(2L, 4L, 1L, 3L, 5L), "nivel", 0.3);

    @BeforeEach
    void setUp() {
        service = new RecomendacaoService(colaboradores, busca, catalogo, gerador);
        when(colaboradores.obter(2L)).thenReturn(new DadosDoColaborador(2L, "BASICO", 11, 0, "intermediario"));
        when(busca.buscar(anyString(), anyInt())).thenReturn(List.of(DEVOPS, BACKEND, NIVEL));
        when(catalogo.listar()).thenReturn(List.of(
                new CursoDoCatalogo(1L, "Java Spring Boot Avançado", "d", "PREMIUM"),
                new CursoDoCatalogo(2L, "Vue.js 3", "d", "BASICO"),
                new CursoDoCatalogo(3L, "CI/CD com Jenkins e Docker", "d", "PREMIUM"),
                new CursoDoCatalogo(4L, "Game Design", "d", "BASICO"),
                new CursoDoCatalogo(5L, "Eletrônica", "d", "PREMIUM")));
        when(gerador.disponivel()).thenReturn(true);
    }

    @Test
    void comLlmRecomendaCursosDoCatalogoComFonte() {
        when(gerador.gerar(any(), any(), any(), any())).thenReturn(List.of(
                new SugestaoDoModelo(3L, "Pipelines e Docker.", "DOC-05"),
                new SugestaoDoModelo(1L, "Base de APIs.", "DOC-03")));

        ResultadoDaRecomendacao r = service.recomendar(2L, "quero aprender docker");

        assertEquals(ModoDeRecomendacao.IA, r.modo());
        assertNull(r.aviso());
        assertEquals("intermediario", r.nivel());
        assertEquals(List.of(3L, 1L), r.recomendacoes().stream().map(Recomendacao::cursoId).toList());
        assertEquals("CI/CD com Jenkins e Docker", r.recomendacoes().get(0).titulo());
        assertEquals("Catálogo, DevOps", r.recomendacoes().get(0).fonte());
        assertEquals(3, r.fontesConsultadas().size());
    }

    @Test
    void buscaPeloObjetivoEEnviaONivelAoLlm() {
        when(gerador.gerar(any(), any(), any(), any())).thenReturn(List.of());

        service.recomendar(2L, "  docker  ");

        verify(busca).buscar("docker", RecomendacaoService.TRECHOS_RECUPERADOS);
        verify(gerador).gerar(eq(new DadosDoColaborador(2L, "BASICO", 11, 0, "intermediario")), eq("docker"), any(), any());
    }

    /** Critério do RF03: curso que não existe no catálogo é descartado (LLM alucinou). */
    @Test
    void descartaCursoInexistenteNoCatalogo() {
        when(gerador.gerar(any(), any(), any(), any())).thenReturn(List.of(
                new SugestaoDoModelo(99L, "Curso inventado", "DOC-05"),
                new SugestaoDoModelo(3L, "ok", "DOC-05")));

        assertEquals(List.of(3L), ids(service.recomendar(2L, "docker")));
    }

    @Test
    void descartaCursoQueNenhumDocumentoRecuperadoCita() {
        when(busca.buscar(anyString(), anyInt())).thenReturn(List.of(DEVOPS));
        when(gerador.gerar(any(), any(), any(), any())).thenReturn(List.of(
                new SugestaoDoModelo(5L, "Sem base documental", null),
                new SugestaoDoModelo(3L, "ok", null)));

        ResultadoDaRecomendacao r = service.recomendar(2L, "docker");

        assertEquals(List.of(3L), ids(r));
        assertEquals("DOC-05", r.recomendacoes().get(0).documentoId(), "fonte preenchida pelo primeiro documento que cita");
    }

    @Test
    void corrigeDocumentoQueNaoCitaOCurso() {
        when(gerador.gerar(any(), any(), any(), any())).thenReturn(List.of(new SugestaoDoModelo(1L, "x", "DOC-05")));

        assertEquals("DOC-03", service.recomendar(2L, "apis").recomendacoes().get(0).documentoId());
    }

    @Test
    void limitaATresERemoveRepetidos() {
        when(gerador.gerar(any(), any(), any(), any())).thenReturn(List.of(
                new SugestaoDoModelo(3L, "a", "DOC-05"), new SugestaoDoModelo(3L, "b", "DOC-03"),
                new SugestaoDoModelo(1L, "c", "DOC-03"), new SugestaoDoModelo(2L, "d", "DOC-02"),
                new SugestaoDoModelo(4L, "e", "DOC-02")));

        assertEquals(List.of(3L, 1L, 2L), ids(service.recomendar(2L, "carreira")));
    }

    @Test
    void semDocumentosNaoChamaOLlmENaoRecomenda() {
        when(busca.buscar(anyString(), anyInt())).thenReturn(List.of());

        ResultadoDaRecomendacao r = service.recomendar(2L, "culinária");

        assertTrue(r.recomendacoes().isEmpty());
        assertNotNull(r.aviso());
        verify(gerador, never()).gerar(any(), any(), any(), any());
        verifyNoInteractions(catalogo);
    }

    /** Sem OPENAI_API_KEY: o sistema funciona, só a recuperação decide (sem chamar o LLM). */
    @Test
    void semChaveRecomendaPelaRecuperacaoDocumental() {
        when(gerador.disponivel()).thenReturn(false);

        ResultadoDaRecomendacao r = service.recomendar(2L, "docker");

        assertEquals(ModoDeRecomendacao.SEM_IA, r.modo());
        assertTrue(r.aviso().contains("OPENAI_API_KEY"));
        assertEquals(List.of(3L, 1L, 2L), ids(r), "ordem dos documentos mais relevantes");
        verify(gerador, never()).gerar(any(), any(), any(), any());
    }

    @Test
    void llmForaDoArCaiParaARecuperacao() {
        when(gerador.gerar(any(), any(), any(), any())).thenThrow(new ServicoIndisponivelException("OpenAI fora"));

        ResultadoDaRecomendacao r = service.recomendar(2L, "docker");

        assertEquals(ModoDeRecomendacao.SEM_IA, r.modo());
        assertTrue(r.aviso().contains("indisponível"));
        assertFalse(r.recomendacoes().isEmpty());
    }

    @Test
    void colaboradorInexistenteNemBuscaDocumentos() {
        when(colaboradores.obter(9L)).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.recomendar(9L, "docker"));
        verifyNoInteractions(busca, gerador);
    }

    @Test
    void objetivoVazioEhRejeitado() {
        assertThrows(IllegalArgumentException.class, () -> service.recomendar(2L, " "));
        assertThrows(IllegalArgumentException.class, () -> service.recomendar(2L, null));
        verifyNoInteractions(busca);
    }

    @Test
    void semNivelUsaNaoClassificado() {
        when(colaboradores.obter(1L)).thenReturn(new DadosDoColaborador(1L, "NENHUM", 0, 0, null));
        when(gerador.disponivel()).thenReturn(false);

        assertEquals("nao-classificado", service.recomendar(1L, "web").nivel());
    }

    private static List<Long> ids(ResultadoDaRecomendacao r) {
        return r.recomendacoes().stream().map(Recomendacao::cursoId).toList();
    }
}
