package com.facens.grupo04_atdd.treinamento.adapter.in.messaging;

import com.facens.grupo04_atdd.treinamento.application.port.in.RegistrarResultadoDeTreinamentoUseCase;
import com.facens.grupo04_atdd.treinamento.domain.ResultadoDeTreinamento;
import com.facens.grupo04_atdd.treinamento.domain.StatusTreinamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ResultadoTreinamentoListenerTest {

    private RegistrarResultadoDeTreinamentoUseCase registrar;
    private ResultadoTreinamentoListener listener;

    @BeforeEach
    void setUp() {
        registrar = mock(RegistrarResultadoDeTreinamentoUseCase.class);
        listener = new ResultadoTreinamentoListener(registrar);
    }

    private static Message json(String corpo) {
        MessageProperties p = new MessageProperties();
        p.setContentType("application/json");
        return new Message(corpo.getBytes(StandardCharsets.UTF_8), p);
    }

    @Test
    void deveRepassarResultadoConcluidoAoCasoDeUso() {
        listener.receber(json("{\"jobId\":\"job-1\",\"status\":\"CONCLUIDO\",\"versaoModelo\":3,\"acuracia\":0.94}"));

        verify(registrar).registrar(new ResultadoDeTreinamento("job-1", StatusTreinamento.CONCLUIDO, 3, 0.94, null));
    }

    @Test
    void deveRepassarFalhaComMensagemEIgnorarCamposExtras() {
        listener.receber(json("{\"jobId\":\"job-1\",\"status\":\"FALHOU\",\"mensagem\":\"sem memória\",\"extra\":1}"));

        verify(registrar).registrar(new ResultadoDeTreinamento("job-1", StatusTreinamento.FALHOU, null, null, "sem memória"));
    }

    /** Mensagem envenenada não volta para a fila em loop: é rejeitada sem requeue. */
    @ParameterizedTest
    @ValueSource(strings = {"não é json", "{\"status\":\"CONCLUIDO\"}", "{\"jobId\":\"j\"}", "{\"jobId\":\"j\",\"status\":\"VOANDO\"}"})
    void mensagemInvalidaEhRejeitadaSemRequeue(String corpo) {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> listener.receber(json(corpo)));
        verifyNoInteractions(registrar);
    }
}
