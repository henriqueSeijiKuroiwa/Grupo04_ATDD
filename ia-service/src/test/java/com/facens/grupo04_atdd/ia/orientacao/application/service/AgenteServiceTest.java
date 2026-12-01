package com.facens.grupo04_atdd.ia.orientacao.application.service;

import com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.*;
import com.facens.grupo04_atdd.ia.orientacao.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Critérios do RF04 / RNF03:
 * ação não autorizada nunca executa; autorizada executa uma vez; ação de outro colaborador é inacessível.
 */
class AgenteServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T10:00:00Z");

    /** Repositório em memória: guarda cópias, como um banco faria. */
    static class AcoesEmMemoria implements AcaoRepository {
        final Map<String, AcaoProposta> dados = new LinkedHashMap<>();

        @Override
        public AcaoProposta salvar(AcaoProposta a) {
            AcaoProposta copia = new AcaoProposta(a.id(), a.alunoId(), a.tipo(), a.cursoId(), a.texto(), a.quando(),
                    a.descricao(), a.status(), a.resultado(), a.criadaEm(), a.decididaEm(),
                    a.versao() == null ? 0L : a.versao() + 1);
            dados.put(a.id(), copia);
            return copia;
        }

        @Override
        public Optional<AcaoProposta> buscar(String id) {
            return Optional.ofNullable(dados.get(id)).map(this::salvarSemAlterar);
        }

        private AcaoProposta salvarSemAlterar(AcaoProposta a) {
            return new AcaoProposta(a.id(), a.alunoId(), a.tipo(), a.cursoId(), a.texto(), a.quando(), a.descricao(),
                    a.status(), a.resultado(), a.criadaEm(), a.decididaEm(), a.versao());
        }

        @Override
        public List<AcaoProposta> listarPorAluno(Long alunoId) {
            return dados.values().stream().filter(a -> a.pertenceA(alunoId)).toList();
        }
    }

    private AgenteDeIa agente;
    private ColaboradorPort colaboradores;
    private CatalogoDeCursos catalogo;
    private ExecutorDeAcoes executor;
    private AcoesEmMemoria acoes;
    private AgenteService service;

    @BeforeEach
    void setUp() {
        agente = mock(AgenteDeIa.class);
        colaboradores = mock(ColaboradorPort.class);
        catalogo = mock(CatalogoDeCursos.class);
        executor = mock(ExecutorDeAcoes.class);
        acoes = spy(new AcoesEmMemoria());
        AtomicInteger seq = new AtomicInteger();
        service = new AgenteService(agente, colaboradores, catalogo, acoes, executor,
                () -> "acao-" + seq.incrementAndGet(), Clock.fixed(AGORA, ZoneOffset.UTC));
        when(colaboradores.obter(2L)).thenReturn(new DadosDoColaborador(2L, "BASICO", 11, 3, "intermediario"));
        when(catalogo.listar()).thenReturn(List.of(new CursoDoCatalogo(3L, "CI/CD com Jenkins e Docker", "d", "PREMIUM")));
        when(executor.executar(any())).thenReturn("Matrícula #9 criada no curso 3.");
    }

    /** Simula o LLM chamando a ferramenta proporMatricula/proporLembrete durante a conversa. */
    private void llmPropoe(PropostaDeAcao... propostas) {
        when(agente.responder(anyLong(), anyString(), any())).thenAnswer(inv -> {
            RegistroDePropostas registro = inv.getArgument(2);
            StringBuilder retorno = new StringBuilder();
            for (PropostaDeAcao p : propostas) {
                retorno.append(registro.registrar(p)).append('\n');
            }
            return "Sugeri ações; autorize na tela. " + retorno;
        });
    }

    private static PropostaDeAcao matricula(long cursoId) {
        return new PropostaDeAcao(TipoDeAcao.MATRICULAR_EM_CURSO, cursoId, null, null, "trilha DevOps");
    }

    // ------------------------------------------------------------ conversa: só propõe

    @Test
    void agentePropoeMatriculaQueFicaAguardandoESemExecutar() {
        llmPropoe(matricula(3));

        RespostaDoAgente resposta = service.conversar(2L, "quero aprender docker");

        assertEquals(1, resposta.acoesPropostas().size());
        AcaoProposta acao = resposta.acoesPropostas().get(0);
        assertEquals(StatusDaAcao.AGUARDANDO_AUTORIZACAO, acao.status());
        assertEquals(2L, acao.alunoId());
        assertTrue(acao.descricao().contains("CI/CD com Jenkins e Docker"));
        assertTrue(resposta.resposta().contains("AGUARDANDO AUTORIZAÇÃO"));
        verify(executor, never()).executar(any());
    }

    @Test
    void agentePropoeLembrete() {
        llmPropoe(new PropostaDeAcao(TipoDeAcao.AGENDAR_LEMBRETE, null, "Estudar Docker", "2026-12-05 09:00", null));

        AcaoProposta acao = service.conversar(2L, "me lembra").acoesPropostas().get(0);

        assertEquals(TipoDeAcao.AGENDAR_LEMBRETE, acao.tipo());
        assertEquals("2026-12-05 09:00", acao.quando());
        verify(executor, never()).executar(any());
    }

    @Test
    void propostaDeCursoInexistenteOuLembreteIncompletoNaoEhRegistrada() {
        llmPropoe(matricula(99), new PropostaDeAcao(TipoDeAcao.AGENDAR_LEMBRETE, null, "sem data", " ", null));

        RespostaDoAgente resposta = service.conversar(2L, "matricula no curso 99");

        assertTrue(resposta.acoesPropostas().isEmpty());
        assertTrue(resposta.resposta().contains("Curso 99 não existe"));
        assertTrue(acoes.dados.isEmpty());
    }

    @Test
    void limitaTresPropostasPorConversa() {
        llmPropoe(matricula(3), matricula(3), matricula(3), matricula(3));

        assertEquals(3, service.conversar(2L, "tudo").acoesPropostas().size());
    }

    @Test
    void colaboradorInexistenteNemChamaOLlm() {
        when(colaboradores.obter(9L)).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.conversar(9L, "oi"));
        verifyNoInteractions(agente);
    }

    @Test
    void mensagemVaziaEhRejeitada() {
        assertThrows(IllegalArgumentException.class, () -> service.conversar(2L, " "));
        verifyNoInteractions(agente);
    }

    // ------------------------------------------------------------ autorização

    private String proporUmaMatricula() {
        llmPropoe(matricula(3));
        return service.conversar(2L, "docker").acoesPropostas().get(0).id();
    }

    @Test
    void autorizadaExecutaExatamenteUmaVez() {
        String id = proporUmaMatricula();

        AcaoProposta executada = service.autorizar(2L, id);

        assertEquals(StatusDaAcao.EXECUTADA, executada.status());
        assertEquals("Matrícula #9 criada no curso 3.", executada.resultado());
        assertEquals(AGORA, executada.decididaEm());

        // segundo clique em "Autorizar": 422 e o executor continua com UMA chamada
        assertThrows(IllegalStateException.class, () -> service.autorizar(2L, id));
        verify(executor, times(1)).executar(any());
    }

    @Test
    void gravaEmExecucaoAntesDeExecutar() {
        String id = proporUmaMatricula();
        clearInvocations(acoes);

        service.autorizar(2L, id);

        InOrder ordem = inOrder(acoes, executor);
        ordem.verify(acoes).salvar(argThat(a -> a.status() == StatusDaAcao.EM_EXECUCAO));
        ordem.verify(executor).executar(any());
        ordem.verify(acoes).salvar(argThat(a -> a.status() == StatusDaAcao.EXECUTADA));
    }

    @Test
    void recusadaNuncaExecuta() {
        String id = proporUmaMatricula();

        assertEquals(StatusDaAcao.RECUSADA, service.recusar(2L, id).status());
        assertThrows(IllegalStateException.class, () -> service.autorizar(2L, id));
        verify(executor, never()).executar(any());
    }

    @Test
    void colaboradorNaoAcessaAcaoDeOutro() {
        String id = proporUmaMatricula(); // ação do colaborador 2

        assertThrows(RecursoNaoEncontradoException.class, () -> service.autorizar(3L, id));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.recusar(3L, id));
        assertTrue(service.listar(3L).isEmpty());
        assertEquals(1, service.listar(2L).size());
        verify(executor, never()).executar(any());
    }

    @Test
    void acaoInexistenteResponde404() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.autorizar(2L, "nao-existe"));
    }

    @Test
    void regraDeNegocioDoCoreMarcaFalhou() {
        String id = proporUmaMatricula();
        when(executor.executar(any())).thenThrow(new AcaoRejeitadaException("Você não possui créditos suficientes"));

        AcaoProposta acao = service.autorizar(2L, id);

        assertEquals(StatusDaAcao.FALHOU, acao.status());
        assertEquals("Você não possui créditos suficientes", acao.resultado());
    }

    @Test
    void coreForaDoArDevolveParaAutorizacaoEPermiteTentarDeNovo() {
        String id = proporUmaMatricula();
        when(executor.executar(any())).thenThrow(new ServicoIndisponivelException("core fora"));

        assertThrows(ServicoIndisponivelException.class, () -> service.autorizar(2L, id));
        assertEquals(StatusDaAcao.AGUARDANDO_AUTORIZACAO, acoes.dados.get(id).status());

        reset(executor);
        when(executor.executar(any())).thenReturn("ok");
        assertEquals(StatusDaAcao.EXECUTADA, service.autorizar(2L, id).status());
    }
}
