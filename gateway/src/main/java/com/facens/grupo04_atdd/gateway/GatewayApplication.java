package com.facens.grupo04_atdd.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto único de entrada da API. As rotas ficam em application.yml:
 * o front (Nginx) só conhece o gateway, e o gateway encaminha para cada serviço.
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
