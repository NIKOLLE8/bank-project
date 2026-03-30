package com.nttdata.credits_cards_service.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.nttdata.credits_cards_service.model.ProductType;
import com.nttdata.credits_cards_service.model.TransactionType;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Cliente HTTP reactivo para registrar transacciones de tarjetas de crédito
 * en el microservicio {@code transactions-service}.
 *
 * <p>Utiliza {@link WebClient} con load balancing a través de Eureka y
 * Resilience4j para proteger el flujo mediante un circuit breaker.
 *
 * <p>La URL base se inyecta desde {@code clients.transactions.base-url}
 * en {@code application.yml}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionClient {

    /**
     * Builder de {@link WebClient} preconfigurado con load balancing y timeout.
     */
    private final WebClient.Builder webClientBuilder;

    /**
     * URL base del {@code transactions-service}, inyectada desde {@code application.yml}.
     */
    @Value("${clients.transactions.base-url}")
    private String transactionsBaseUrl;

    /**
     * DTO de solicitud para registrar una transacción en el {@code transactions-service}.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionRequest {
        /** Identificador del producto (tarjeta de crédito). */
        private String productId;
        /** Tipo de producto bancario ({@code CREDIT_CARD}). */
        private ProductType productType;
        /** Tipo de operación ({@code CARD_CHARGE} o {@code CARD_PAYMENT}). */
        private TransactionType type;
        /** Crédito disponible antes de la operación. */
        private BigDecimal previousBalance;
        /** Crédito disponible después de la operación. */
        private BigDecimal afterBalance;
        /** Monto de la transacción. */
        private BigDecimal amountTransaction;
        /** Descripción o concepto de la operación. */
        private String description;
        /** Fecha y hora de la transacción. */
        private LocalDateTime transactionDate;
    }

    /**
     * DTO de respuesta del {@code transactions-service} tras registrar
     * una transacción.
     */
    @Data
    public static class TransactionResponse {
        /** Identificador único de la transacción creada. */
        private String id;
    }

    /**
     * Registra una transacción de tarjeta de crédito en el {@code transactions-service}.
     *
     * <p>Construye el payload y realiza una petición POST reactiva. Retorna
     * un {@link Mono} vacío al completar. Protegido por circuit breaker
     * {@code transactionService}.
     *
     * @param id              identificador de la tarjeta de crédito
     * @param productType     tipo de producto ({@code CREDIT_CARD})
     * @param transactionType tipo de operación ({@code CARD_CHARGE} o {@code CARD_PAYMENT})
     * @param amount          monto de la operación
     * @param previousBalance crédito disponible antes de la operación
     * @param afterBalance    crédito disponible después de la operación
     * @param description     concepto o descripción de la operación
     * @return {@link Mono} vacío que completa cuando la transacción es registrada,
     *         o vacío si activa el fallback
     */
    @CircuitBreaker(name = "transactionService", fallbackMethod = "fallbackRegister")
    public Mono<Void> register(String id,
            ProductType productType,
            TransactionType transactionType,
            BigDecimal amount,
            BigDecimal previousBalance,
            BigDecimal afterBalance,
            String description) {

        TransactionRequest request = TransactionRequest.builder()
                .productId(id)
                .productType(productType)
                .type(transactionType)
                .amountTransaction(amount)
                .previousBalance(previousBalance)
                .afterBalance(afterBalance)
                .description(description)
                .transactionDate(LocalDateTime.now())
                .build();

        return webClientBuilder.build()
                .post()
                .uri(transactionsBaseUrl + "/api/transactions")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(TransactionResponse.class)
                .doOnSuccess(response -> log.info(
                        "Transaction registered: {} {} amount: {}", transactionType, id, amount))
                .then();
    }

    /**
     * Fallback activado cuando el circuit breaker {@code transactionService} abre.
     *
     * @param id              identificador del producto
     * @param productType     tipo de producto
     * @param transactionType tipo de operación
     * @param amount          monto fallido
     * @param previousBalance crédito disponible anterior
     * @param afterBalance    crédito disponible posterior
     * @param description     descripción de la operación
     * @param ex              excepción que causó el fallback
     * @return {@link Mono} vacío
     */
    public Mono<Void> fallbackRegister(String id,
            ProductType productType,
            TransactionType transactionType,
            BigDecimal amount,
            BigDecimal previousBalance,
            BigDecimal afterBalance,
            String description,
            Throwable ex) {

        log.error("Fallback activated for transaction registration. productId: {}, type: {}, error: {}",
                id, transactionType, ex.getMessage());
        return Mono.empty();
    }
}
