package com.facens.grupo04_atdd.treinamento.application.service;

import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.treinamento.application.port.in.ConsultarTreinamentosUseCase;
import com.facens.grupo04_atdd.treinamento.application.port.in.ReenviarSolicitacoesPendentesUseCase;
import com.facens.grupo04_atdd.treinamento.application.port.in.RegistrarResultadoDeTreinamentoUseCase;
import com.facens.grupo04_atdd.treinamento.application.port.in.SolicitarTreinamentoUseCase;
import com.facens.grupo04_atdd.treinamento.application.port.out.FalhaNaPublicacaoException;
import com.facens.grupo04_atdd.treinamento.application.port.out.PublicadorDeTreinamento;
import com.facens.grupo04_atdd.treinamento.application.port.out.TreinamentoRepository;
import com.facens.grupo04_atdd.treinamento.application.port.out.VerificadorDeColaborador;
import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Casos de uso do RF05 (Java puro; o bean é montado em TreinamentoConfig).
 *
 * <p>Ponto-chave do RNF02: quem publica é o CORE, e ele <b>grava antes de publicar</b>.
 * Se o ml-service/worker estiver parado, a mensagem fica na fila durável; se até o
 * RabbitMQ estiver fora, o pedido fica salvo como "não publicado" e o agendador reenvia.
 */
public class TreinamentoService implements SolicitarTreinamentoUseCase, ConsultarTreinamentosUseCase,
        RegistrarResultadoDeTreinamentoUseCase, ReenviarSolicitacoesPendentesUseCase {

    static final int LIMITE_LISTAGEM = 20;
    private static final System.Logger LOG = System.getLogger(TreinamentoService.class.getName());

    private final TreinamentoRepository repositorio;
    private final PublicadorDeTreinamento publicador;
    private final VerificadorDeColaborador colaboradores;
    private final Supplier<String> geradorDeId;
    private final Clock relogio;

    public TreinamentoService(TreinamentoRepository repositorio, PublicadorDeTreinamento publicador,
                              VerificadorDeColaborador colaboradores, Supplier<String> geradorDeId, Clock relogio) {
        this.repositorio = repositorio;
        this.publicador = publicador;
        this.colaboradores = colaboradores;
        this.geradorDeId = geradorDeId;
        this.relogio = relogio;
    }

    @Override
    public SolicitacaoDeTreinamento solicitar(Comando comando) {
        if (comando.solicitanteId() == null || !colaboradores.existe(comando.solicitanteId())) {
            throw new RecursoNaoEncontradoException("Aluno não encontrado");
        }
        int amostras = comando.amostras() == null ? SolicitacaoDeTreinamento.AMOSTRAS_PADRAO : comando.amostras();
        SolicitacaoDeTreinamento solicitacao = SolicitacaoDeTreinamento.nova(
                geradorDeId.get(), comando.solicitanteId(), amostras, relogio.instant());

        // 1º GRAVA (PENDENTE): o pedido existe mesmo que nada mais dê certo
        SolicitacaoDeTreinamento salva = repositorio.salvar(solicitacao);

        // 2º PUBLICA: se o broker falhar, o pedido continua aceito e será reenviado
        tentarPublicar(salva);
        return salva;
    }

    @Override
    public SolicitacaoDeTreinamento buscar(String id) {
        return repositorio.buscar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação de treinamento não encontrada"));
    }

    @Override
    public List<SolicitacaoDeTreinamento> listarRecentes() {
        return repositorio.listarRecentes(LIMITE_LISTAGEM);
    }

    @Override
    public void registrar(ResultadoDeTreinamento resultado) {
        Optional<SolicitacaoDeTreinamento> encontrada = repositorio.buscar(resultado.jobId());
        if (encontrada.isEmpty()) {
            // Ex.: banco recriado com mensagens antigas na fila. Não há o que atualizar.
            LOG.log(System.Logger.Level.WARNING, "Resultado ignorado: job {0} não existe", resultado.jobId());
            return;
        }
        SolicitacaoDeTreinamento solicitacao = encontrada.get();
        if (solicitacao.aplicar(resultado, relogio.instant())) {
            repositorio.salvar(solicitacao);
        }
    }

    @Override
    public int reenviarNaoPublicadas() {
        int publicadas = 0;
        for (SolicitacaoDeTreinamento pendente : repositorio.naoPublicadas()) {
            if (!tentarPublicar(pendente)) {
                break; // broker ainda fora: tenta de novo na próxima rodada
            }
            publicadas++;
        }
        return publicadas;
    }

    private boolean tentarPublicar(SolicitacaoDeTreinamento solicitacao) {
        try {
            publicador.publicar(solicitacao);
        } catch (FalhaNaPublicacaoException e) {
            LOG.log(System.Logger.Level.WARNING,
                    "Broker indisponível; solicitação {0} fica PENDENTE para reenvio: {1}",
                    solicitacao.id(), e.getMessage());
            return false;
        }
        repositorio.marcarPublicada(solicitacao.id());
        solicitacao.marcarPublicada();
        return true;
    }
}
