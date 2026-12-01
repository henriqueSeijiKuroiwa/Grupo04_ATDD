package com.facens.grupo04_atdd.ia;

import com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai.GeradorDesligado;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.GeradorDeRecomendacao;
import com.facens.grupo04_atdd.ia.orientacao.config.OrientacaoConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/** Requisito do projeto: o ia-service SOBE sem OPENAI_API_KEY e desliga só a IA generativa. */
@SpringBootTest(properties = "spring.ai.openai.api-key=sem-chave")
@org.springframework.test.context.ActiveProfiles("test")
class IaServiceSemChaveTest {

    @Autowired
    private GeradorDeRecomendacao gerador;

    @Test
    void contextoSobeComGeradorDesligado() {
        assertInstanceOf(GeradorDesligado.class, gerador);
    }

    @Test
    void reconheceValoresQueSignificamSemChave() {
        assertFalse(OrientacaoConfig.chaveConfigurada(null));
        assertFalse(OrientacaoConfig.chaveConfigurada(" "));
        assertFalse(OrientacaoConfig.chaveConfigurada("sem-chave"));
        assertFalse(OrientacaoConfig.chaveConfigurada("insira_sua_chave_aqui"));
        assertTrue(OrientacaoConfig.chaveConfigurada("sk-teste"));
    }
}
