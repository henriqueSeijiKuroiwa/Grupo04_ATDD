package com.facens.grupo04_atdd.ia.orientacao.application.service;

import com.facens.grupo04_atdd.ia.compartilhado.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.ConversarComAgenteUseCase;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.DecidirAcaoUseCase;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.*;
import com.facens.grupo04_atdd.ia.orientacao.domain.*;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * RF04 — agente de orientação com autorização do usuário (RNF03).
 * <ul>
 *   <li>O LLM só LÊ (progresso, documentos, catálogo) e PROPÕE ações; nunca executa.</li>
 *   <li>Ação que altera dados fica AGUARDANDO_AUTORIZACAO até o colaborador decidir.</li>
 *   <li>Cada colaborador só vê e decide as próprias ações (as de outro respondem 404).</li>
 *   <li>Autorizar executa exatamente uma vez (estado EM_EXECUCAO + lock otimista).</li>
 * </ul>
 * Java puro: o bean é montado em OrientacaoConfig.
 */
public class AgenteService implements ConversarComAgenteUseCase, DecidirAcaoUseCase {

    static final int MAXIMO_DE_PROPOSTAS_POR_CONVERSA = 3;

    private final AgenteDeIa agente;
    private final ColaboradorPort colaboradores;
    private final CatalogoDeCursos catalogo;
    private final AcaoRepository acoes;
    private final ExecutorDeAcoes executor;
    private final Supplier<String> geradorDeId;
    private final Clock relogio;

    public AgenteService(AgenteDeIa agente, ColaboradorPort colaboradores, CatalogoDeCursos catalogo,
                         AcaoRepository acoes, ExecutorDeAcoes executor, Supplier<String> geradorDeId, Clock relogio) {
        this.agente = agente;
        this.colaboradores = colaboradores;
        this.catalogo = catalogo;
        this.acoes = acoes;
        this.executor = executor;
        this.geradorDeId = geradorDeId;
        this.relogio = relogio;
    }

    @Override
    public RespostaDoAgente conversar(Long alunoId, String mensagem) {
        if (mensagem == null || mensagem.isBlank()) {
            throw new IllegalArgumentException("Escreva uma mensagem para o assistente");
        }
        colaboradores.obter(alunoId); // 404 antes de gastar uma chamada ao LLM

        List<AcaoProposta> propostas = new ArrayList<>();
        String resposta = agente.responder(alunoId, mensagem.trim(), proposta -> registrar(alunoId, proposta, propostas));
        return new RespostaDoAgente(resposta, List.copyOf(propostas));
    }

    /** Chamado pela ferramenta do LLM. Valida, salva como AGUARDANDO_AUTORIZACAO e NÃO executa. */
    private String registrar(Long alunoId, PropostaDeAcao proposta, List<AcaoProposta> propostas) {
        if (propostas.size() >= MAXIMO_DE_PROPOSTAS_POR_CONVERSA) {
            return "Limite de " + MAXIMO_DE_PROPOSTAS_POR_CONVERSA + " propostas por conversa atingido; nada foi registrado.";
        }
        AcaoProposta acao;
        try {
            acao = switch (proposta.tipo()) {
                case MATRICULAR_EM_CURSO -> {
                    CursoDoCatalogo curso = catalogo.listar().stream()
                            .filter(c -> c.id().equals(proposta.cursoId()))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Curso " + proposta.cursoId() + " não existe no catálogo"));
                    yield AcaoProposta.matricula(geradorDeId.get(), alunoId, curso, proposta.motivo(), relogio.instant());
                }
                case AGENDAR_LEMBRETE -> AcaoProposta.lembrete(geradorDeId.get(), alunoId, proposta.texto(),
                        proposta.quando(), relogio.instant());
            };
        } catch (IllegalArgumentException | ServicoIndisponivelException e) {
            return "Proposta não registrada: " + e.getMessage();
        }
        AcaoProposta salva = acoes.salvar(acao);
        propostas.add(salva);
        return "Ação " + salva.id() + " registrada e AGUARDANDO AUTORIZAÇÃO do colaborador. "
                + "Ela NÃO foi executada; informe que ele precisa autorizar na tela.";
    }

    @Override
    public AcaoProposta autorizar(Long alunoId, String acaoId) {
        AcaoProposta acao = daPropriaConta(alunoId, acaoId);
        acao.autorizar(relogio.instant());       // lança 422 se já foi decidida
        acao = acoes.salvar(acao);                 // EM_EXECUCAO; lock otimista barra o duplo clique

        try {
            acao.concluir(executor.executar(acao));
        } catch (AcaoRejeitadaException e) {
            acao.falhar(e.getMessage());
        } catch (ServicoIndisponivelException e) {
            acao.devolverParaAutorizacao();        // nada foi feito: pode autorizar de novo depois
            acoes.salvar(acao);
            throw e;
        }
        return acoes.salvar(acao);
    }

    @Override
    public AcaoProposta recusar(Long alunoId, String acaoId) {
        AcaoProposta acao = daPropriaConta(alunoId, acaoId);
        acao.recusar(relogio.instant());
        return acoes.salvar(acao);
    }

    @Override
    public List<AcaoProposta> listar(Long alunoId) {
        return acoes.listarPorAluno(alunoId);
    }

    /** Ação de outro colaborador responde igual a inexistente (não revela que existe). */
    private AcaoProposta daPropriaConta(Long alunoId, String acaoId) {
        Optional<AcaoProposta> acao = acoes.buscar(acaoId).filter(a -> a.pertenceA(alunoId));
        return acao.orElseThrow(() -> new RecursoNaoEncontradoException("Ação não encontrada"));
    }
}
