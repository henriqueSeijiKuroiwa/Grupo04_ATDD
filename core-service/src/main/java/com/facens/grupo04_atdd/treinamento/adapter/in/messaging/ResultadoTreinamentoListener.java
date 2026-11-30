package com.facens.grupo04_atdd.treinamento.adapter.in.messaging;

import com.facens.grupo04_atdd.treinamento.application.port.in.RegistrarResultadoDeTreinamentoUseCase;
import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Adapter de entrada AMQP: consumidor Java de {@code ml.training.results}
 * (fecha a lacuna do slide 29: a V5.1 não tinha quem lesse os resultados).
 * ACK automático só depois de processar; mensagem malformada é descartada sem reentrega infinita.
 */
@Component
public class ResultadoTreinamentoListener {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RegistrarResultadoDeTreinamentoUseCase registrar;

    public ResultadoTreinamentoListener(RegistrarResultadoDeTreinamentoUseCase registrar) {
        this.registrar = registrar;
    }

    @RabbitListener(queues = "${treinamento.fila.resultados}")
    public void receber(Message mensagem) {
        registrar.registrar(converter(mensagem.getBody()));
    }

    static ResultadoDeTreinamento converter(byte[] corpo) {
        try {
            ResultadoMensagem m = JSON.readValue(corpo, ResultadoMensagem.class);
            if (m.jobId() == null || m.status() == null) {
                throw new IllegalArgumentException("jobId e status são obrigatórios");
            }
            return new ResultadoDeTreinamento(m.jobId(), StatusTreinamento.valueOf(m.status()),
                    m.versaoModelo(), m.acuracia(), m.mensagem());
        } catch (JacksonException | IllegalArgumentException e) {
            throw new AmqpRejectAndDontRequeueException("Resultado de treinamento inválido: " + e.getMessage(), e);
        }
    }

    /** Contrato da fila ml.training.results (publicado pelo ml-worker). */
    record ResultadoMensagem(String jobId, String status, Integer versaoModelo, Double acuracia, String mensagem) {
    }
}
