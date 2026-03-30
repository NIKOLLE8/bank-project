package com.nttdata.credits_products_service.client;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.test.StepVerifier;

public class CustomerClientTest {

    // Test para validar que se puede obtener el tipo de cliente
    @Test
    void fallbackCustomerType_shouldReturnUnknown() {
        CustomerClient client = new CustomerClient(WebClient.builder());

        // Verifica que el método fallbackCustomerType devuelve UNKNOWN cuando el
        // servicio de clientes no está disponible
        StepVerifier.create(
                client.fallbackCustomerType("cust-1", new RuntimeException("customers-service down")))
                // Verifica que el método fallbackCustomerType devuelve UNKNOWN cuando el
                // servicio de clientes no está disponible
                .expectNext("UNKNOWN")
                // Verifica que el método fallbackCustomerType devuelve UNKNOWN cuando el
                // servicio de clientes no está disponible
                .verifyComplete();
    }
}
