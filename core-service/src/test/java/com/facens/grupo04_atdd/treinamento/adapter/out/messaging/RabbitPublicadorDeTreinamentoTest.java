package com.facens.grupo04_atdd.treinamento.adapter.out.messaging;

import com.facens.grupo04_atdd.treinamento.application.port.out.FalhaNaPublicacaoException;
import com.facens.grupo04_atdd.treinamento.domain.SolicitacaoDeTreinamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.AmqpTimeoutException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitOperations;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RabbitPublicadorDeTreinamentoTest {

    private static final SolicitacaoDeTreinamento SOLICITACAO =
            SolicitacaoDeTreinamento.nova("job-42", 2L, 1500, Instant.parse("2026-12-01T10:00:00Z"));

    private RabbitOperations rabbit;
    private RabbitOperations canal;
    private RabbitPublicadorDeTreinamento publicador;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        rabbit = mock(RabbitOperations.class);
        canal = mock(RabbitOperations.class);
        // invoke() executa o callback num "canal" dedicado: simulamos isso com um segundo mock
        when(rabbit.invoke(any(RabbitOperations.OperationsCallback.class)))
                .thenAnswer(i -> ((RabbitOperations.OperationsCallback<Object>) i.getArgument(0)).doInRabbit(canal));
        publicador = new RabbitPublicadorDeTreinamento(rabbit, "ml.training.requests", 5000);
    }

    @Test
    void devePublicarNaFilaDePedidosEEsperarAConfirmacaoDoBroker() {
        publicador.publicar(SOLICITACAO);

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        var ordem = inOrder(canal);
        ordem.verify(canal).send(eq(""), eq("ml.training.requests"), captor.capture());
        ordem.verify(canal).waitForConfirmsOrDie(5000);

        Message msg = captor.getValue();
        assertEquals(MessageDeliveryMode.PERSISTENT, msg.getMessageProperties().getDeliveryMode(), "delivery_mode=2");
        assertEquals("application/json", msg.getMessageProperties().getContentType());
        assertEquals("job-42", msg.getMessageProperties().getMessageId());
        String corpo = new String(msg.getBody(), StandardCharsets.UTF_8);
        assertTrue(corpo.contains("\"jobId\":\"job-42\""), corpo);
        assertTrue(corpo.contains("\"solicitanteId\":2"), corpo);
        assertTrue(corpo.contains("\"amostras\":1500"), corpo);
        assertTrue(corpo.contains("\"solicitadoEm\":\"2026-12-01T10:00:00Z\""), corpo);
    }

    @Test
    void brokerForaDoArViraFalhaNaPublicacao() {
        when(rabbit.invoke(any(RabbitOperations.OperationsCallback.class)))
                .thenThrow(new AmqpConnectException(new ConnectException("Connection refused")));

        FalhaNaPublicacaoException ex = assertThrows(FalhaNaPublicacaoException.class,
                () -> publicador.publicar(SOLICITACAO));
        assertTrue(ex.getMessage().contains("Connection refused"));
    }

    @Test
    void semConfirmacaoNoPrazoViraFalhaNaPublicacao() {
        doThrow(new AmqpTimeoutException("sem confirm")).when(canal).waitForConfirmsOrDie(anyLong());

        assertThrows(FalhaNaPublicacaoException.class, () -> publicador.publicar(SOLICITACAO));
    }
}
