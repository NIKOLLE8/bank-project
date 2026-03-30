package com.nttdata.credits_products_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class CreditsProductsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditsProductsServiceApplication.class, args);
    }

    // Registra una herramienta (RestTemplate) en Spring para que cualquier otra
    // clase
    // pueda usarla sin tener que crearla de nuevo
    @Bean
    public RestTemplate restTemplate() {
        // Crea una instancia de RestTemplate
        return new RestTemplate();
    }

}
