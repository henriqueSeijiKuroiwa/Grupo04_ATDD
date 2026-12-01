package com.facens.grupo04_atdd.ia.orientacao.adapter.in.web;

import com.facens.grupo04_atdd.ia.orientacao.application.port.in.ConversarComAgenteUseCase;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.DecidirAcaoUseCase;
import com.facens.grupo04_atdd.ia.orientacao.domain.AcaoProposta;
import com.facens.grupo04_atdd.ia.orientacao.domain.RespostaDoAgente;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

import static com.facens.grupo04_atdd.ia.orientacao.adapter.in.web.RecomendacaoController.CABECALHO_COLABORADOR;

/** Adapter de entrada (REST) do RF04. Toda rota é escopada ao colaborador do cabeçalho. */
@RestController
@RequestMapping("/api/ia/agente")
public class AgenteController {

    private final ConversarComAgenteUseCase conversar;
    private final DecidirAcaoUseCase decidir;

    public AgenteController(ConversarComAgenteUseCase conversar, DecidirAcaoUseCase decidir) {
        this.conversar = conversar;
        this.decidir = decidir;
    }

    @PostMapping("/conversas")
    public ConversaResponse conversar(@RequestHeader(CABECALHO_COLABORADOR) Long alunoId,
                                      @RequestBody @Valid MensagemRequest request) {
        RespostaDoAgente resposta = conversar.conversar(alunoId, request.mensagem());
        return new ConversaResponse(resposta.resposta(),
                resposta.acoesPropostas().stream().map(AcaoResponse::de).toList());
    }

    @GetMapping("/acoes")
    public List<AcaoResponse> listar(@RequestHeader(CABECALHO_COLABORADOR) Long alunoId) {
        return decidir.listar(alunoId).stream().map(AcaoResponse::de).toList();
    }

    /** Única forma de executar uma ação proposta pelo agente (RF04 "com autorização do usuário"). */
    @PostMapping("/acoes/{id}/autorizar")
    public AcaoResponse autorizar(@RequestHeader(CABECALHO_COLABORADOR) Long alunoId, @PathVariable String id) {
        return AcaoResponse.de(decidir.autorizar(alunoId, id));
    }

    @PostMapping("/acoes/{id}/recusar")
    public AcaoResponse recusar(@RequestHeader(CABECALHO_COLABORADOR) Long alunoId, @PathVariable String id) {
        return AcaoResponse.de(decidir.recusar(alunoId, id));
    }

    public record MensagemRequest(
            @NotBlank(message = "Escreva uma mensagem para o assistente")
            @Size(max = 1000, message = "A mensagem deve ter no máximo 1000 caracteres")
            String mensagem) {
    }

    public record ConversaResponse(String resposta, List<AcaoResponse> acoesPropostas) {
    }

    public record AcaoResponse(String id, String tipo, String descricao, String status, String resultado,
                               Instant criadaEm, Instant decididaEm) {
        static AcaoResponse de(AcaoProposta a) {
            return new AcaoResponse(a.id(), a.tipo().name(), a.descricao(), a.status().name(), a.resultado(),
                    a.criadaEm(), a.decididaEm());
        }
    }
}
