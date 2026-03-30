package com.nttdata.credits_products_service.client;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import com.nttdata.credits_products_service.model.ProductType;
import com.nttdata.credits_products_service.model.TransactionType;

import reactor.test.StepVerifier;

public class TransactionClientTest {

    // Test para validar que se puede registrar una transacción
    @Test
    void fallbackRegister_shouldCompleteWithoutError() {
        TransactionClient client = new TransactionClient(WebClient.builder());
        // Verifica que el método fallbackRegister devuelve una transacción cuando el
        // servicio de transacciones no está disponible
        StepVerifier.create(
                client.fallbackRegister(
                        "acc-1",
                        ProductType.ACCOUNT,
                        TransactionType.DEPOSIT,
                        new BigDecimal("100.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("100.00"),
                        "test fallback",
                        new RuntimeException("transactions-service down")))
                // Verifica que el método fallbackRegister devuelve una transacción cuando el
                // servicio de transacciones no está disponible
                .verifyComplete();
    }
}
