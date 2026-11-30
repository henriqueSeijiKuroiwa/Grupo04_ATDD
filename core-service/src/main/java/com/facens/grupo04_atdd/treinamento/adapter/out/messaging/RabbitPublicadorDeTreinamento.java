package com.facens.grupo04_atdd.treinamento.adapter.out.messaging;

import com.facens.grupo04_atdd.treinamento.application.port.out.FalhaNaPublicacaoException;
import com.facens.grupo04_atdd.treinamento.application.port.out.PublicadorDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import tools.jackson.databind.json.JsonMapper;

/**
 * Adapter de saída AMQP: publica o pedido em {@code ml.training.requests}.
 * <ul>
 *   <li>mensagem persistente (delivery_mode=2) numa fila durável: sobrevive a restart do broker;</li>
 *   <li>publisher confirm: só retorna depois que o RabbitMQ confirmar o recebimento.</li>
 * </ul>
 */
public class RabbitPublicadorDeTreinamento implements PublicadorDeTreinamento {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RabbitOperations rabbit;
    private final String fila;
    private final long timeoutConfirmacaoMs;

    public RabbitPublicadorDeTreinamento(RabbitOperations rabbit, String fila, long timeoutConfirmacaoMs) {
        this.rabbit = rabbit;
        this.fila = fila;
        this.timeoutConfirmacaoMs = timeoutConfirmacaoMs;
    }

    @Override
    public void publicar(SolicitacaoDeTreinamento solicitacao) {
        Message mensagem = montarMensagem(solicitacao);
        try {
            rabbit.invoke(operacoes -> {
                operacoes.send("", fila, mensagem); // exchange padrão → fila com o mesmo nome
                operacoes.waitForConfirmsOrDie(timeoutConfirmacaoMs);
                return Boolean.TRUE;
            });
        } catch (RuntimeException e) {
            throw new FalhaNaPublicacaoException("RabbitMQ não confirmou a publicação: " + e.getMessage(), e);
        }
    }

    Message montarMensagem(SolicitacaoDeTreinamento s) {
        byte[] corpo = JSON.writeValueAsBytes(new PedidoDeTreinamento(
                s.id(), s.solicitanteId(), s.amostras(), s.criadoEm().toString()));
        MessageProperties propriedades = new MessageProperties();
        propriedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        propriedades.setContentEncoding("utf-8");
        propriedades.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        propriedades.setMessageId(s.id());
        return new Message(corpo, propriedades);
    }

    /** Contrato da fila ml.training.requests (lido pelo ml-worker em Python). */
    record PedidoDeTreinamento(String jobId, Long solicitanteId, int amostras, String solicitadoEm) {
    }
}
