package com.nttdata.accounts_service.client;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.test.StepVerifier;

public class CreditCardClientTest {

    @Test
    void fallbackHasCreditCardShouldReturnFalse() {
        CreditCardClient client = new CreditCardClient(WebClient.builder());

        StepVerifier.create(
                client.fallbackHasCreditCard("cust-1", new RuntimeException("credits-cards-service down"))
        )
        .expectNext(false)
        .verifyComplete();
    }
}
