package com.facens.grupo04_atdd.treinamento.adapter.in.agendamento;

import com.facens.grupo04_atdd.treinamento.application.port.in.ReenviarSolicitacoesPendentesUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Adapter de entrada (agendador): de tempos em tempos reenvia pedidos que não chegaram ao broker. */
@Component
public class ReenvioDePendentesAgendado {

    private final ReenviarSolicitacoesPendentesUseCase reenviar;

    public ReenvioDePendentesAgendado(ReenviarSolicitacoesPendentesUseCase reenviar) {
        this.reenviar = reenviar;
    }

    @Scheduled(initialDelayString = "${treinamento.reenvio.intervalo-ms}",
            fixedDelayString = "${treinamento.reenvio.intervalo-ms}")
    public void executar() {
        reenviar.reenviarNaoPublicadas();
    }
}
