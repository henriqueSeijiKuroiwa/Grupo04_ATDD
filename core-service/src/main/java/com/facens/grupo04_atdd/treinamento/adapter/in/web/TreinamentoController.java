package com.facens.grupo04_atdd.treinamento.adapter.in.web;

import com.facens.grupo04_atdd.treinamento.application.port.in.ConsultarTreinamentosUseCase;
import com.facens.grupo04_atdd.treinamento.application.port.in.SolicitarTreinamentoUseCase;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.List;

/** Adapter de entrada (REST) do RF05. */
@RestController
@RequestMapping("/api/treinamentos")
public class TreinamentoController {

    private final SolicitarTreinamentoUseCase solicitar;
    private final ConsultarTreinamentosUseCase consultar;

    public TreinamentoController(SolicitarTreinamentoUseCase solicitar, ConsultarTreinamentosUseCase consultar) {
        this.solicitar = solicitar;
        this.consultar = consultar;
    }

    /**
     * 202 Accepted: o pedido foi aceito e gravado, mas o treino acontece depois, no worker.
     * Responde na hora mesmo com o ML parado (RNF02).
     */
    @PostMapping
    public ResponseEntity<TreinamentoResponse> solicitar(@RequestBody @Valid SolicitacaoRequest request) {
        SolicitacaoDeTreinamento s = solicitar.solicitar(
                new SolicitarTreinamentoUseCase.Comando(request.solicitanteId(), request.amostras()));
        return ResponseEntity.accepted()
                .location(URI.create("/api/treinamentos/" + s.id()))
                .body(TreinamentoResponse.de(s));
    }

    @GetMapping("/{id}")
    public TreinamentoResponse buscar(@PathVariable String id) {
        return TreinamentoResponse.de(consultar.buscar(id));
    }

    @GetMapping
    public List<TreinamentoResponse> listar() {
        return consultar.listarRecentes().stream().map(TreinamentoResponse::de).toList();
    }

    public record SolicitacaoRequest(
            @NotNull(message = "Informe o colaborador que está solicitando") Long solicitanteId,
            @Min(value = SolicitacaoDeTreinamento.AMOSTRAS_MINIMAS, message = "Mínimo de 500 amostras")
            @Max(value = SolicitacaoDeTreinamento.AMOSTRAS_MAXIMAS, message = "Máximo de 20000 amostras")
            Integer amostras) {
    }

    public record TreinamentoResponse(
            String id,
            Long solicitanteId,
            int amostras,
            String status,
            boolean publicada,
            Integer versaoModelo,
            Double acuracia,
            String mensagem,
            Instant criadoEm,
            Instant atualizadoEm) {

        static TreinamentoResponse de(SolicitacaoDeTreinamento s) {
            return new TreinamentoResponse(s.id(), s.solicitanteId(), s.amostras(), s.status().name(), s.publicada(),
                    s.versaoModelo(), s.acuracia(), s.mensagem(), s.criadoEm(), s.atualizadoEm());
        }
    }
}
