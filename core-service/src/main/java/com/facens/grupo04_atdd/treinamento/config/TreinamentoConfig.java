package com.facens.grupo04_atdd.treinamento.config;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.treinamento.adapter.out.colaborador.VerificadorDeColaboradorAdapter;
import com.facens.grupo04_atdd.treinamento.adapter.out.messaging.RabbitPublicadorDeTreinamento;
import com.facens.grupo04_atdd.treinamento.application.port.out.PublicadorDeTreinamento;
import com.facens.grupo04_atdd.treinamento.application.port.out.TreinamentoRepository;
import com.facens.grupo04_atdd.treinamento.application.port.out.VerificadorDeColaborador;
import com.facens.grupo04_atdd.treinamento.application.service.TreinamentoService;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.util.UUID;

/** Composição do módulo hexagonal de treinamento (RF05). */
@Configuration
@EnableScheduling
public class TreinamentoConfig {

    /** Filas DURÁVEIS: sobrevivem a restart do RabbitMQ (RNF02). Declaradas também pelo worker. */
    @Bean
    Queue filaPedidosDeTreinamento(@Value("${treinamento.fila.pedidos}") String nome) {
        return new Queue(nome, true);
    }

    @Bean
    Queue filaResultadosDeTreinamento(@Value("${treinamento.fila.resultados}") String nome) {
        return new Queue(nome, true);
    }

    @Bean
    PublicadorDeTreinamento publicadorDeTreinamento(RabbitTemplate rabbitTemplate,
                                                    @Value("${treinamento.fila.pedidos}") String fila,
                                                    @Value("${treinamento.confirmacao-timeout-ms}") long timeoutMs) {
        return new RabbitPublicadorDeTreinamento(rabbitTemplate, fila, timeoutMs);
    }

    @Bean
    VerificadorDeColaborador verificadorDeColaborador(AlunoService alunoService) {
        return new VerificadorDeColaboradorAdapter(alunoService);
    }

    @Bean
    TreinamentoService treinamentoService(TreinamentoRepository repositorio,
                                          PublicadorDeTreinamento publicador,
                                          VerificadorDeColaborador colaboradores) {
        return new TreinamentoService(repositorio, publicador, colaboradores,
                () -> UUID.randomUUID().toString(), Clock.systemUTC());
    }
}
