package com.nttdata.accounts_service.client;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.test.StepVerifier;

public class CustomerClientTest {

    // Test para validar que se puede obtener el tipo de cliente
    @Test
    void fallbackGetCustomerShouldReturnUnknownCustomer() {
        CustomerClient client = new CustomerClient(WebClient.builder());

        StepVerifier.create(
                client.fallbackGetCustomer("cust-1", new RuntimeException("customers-service down"))
        )
        .assertNext(response -> {
            org.junit.jupiter.api.Assertions.assertEquals("cust-1", response.getId());
            org.junit.jupiter.api.Assertions.assertEquals("UNKNOWN", response.getType());
            org.junit.jupiter.api.Assertions.assertEquals("UNKNOWN", response.getProfile());
        })
        .verifyComplete();
    }
}
