package com.nttdata.credits_products_service.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.nttdata.credits_products_service.model.ProductType;
import com.nttdata.credits_products_service.model.TransactionType;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Cliente HTTP reactivo para registrar transacciones en el microservicio
 * de transacciones ({@code transactions-service}).
 *
 * <p>Utiliza {@link WebClient} con load balancing a través de Eureka y
 * Resilience4j para proteger el flujo mediante un circuit breaker ante
 * fallos en el servicio remoto.
 *
 * <p>La URL base se inyecta desde la propiedad {@code clients.transactions.base-url}
 * del archivo {@code application.yml}.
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
     *
     * <p>Construido mediante el patrón Builder antes de enviarse en el cuerpo
     * de la petición POST.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionRequest {
        /** Identificador del producto bancario sobre el que se realiza la transacción. */
        private String productId;
        /** Tipo de producto bancario (ACCOUNT, CREDIT, CREDIT_CARD). */
        private ProductType productType;
        /** Tipo de operación (DEPOSIT, WITHDRAWAL, CREDIT_PAYMENT, etc.). */
        private TransactionType type;
        /** Saldo del producto antes de la transacción. */
        private BigDecimal previousBalance;
        /** Saldo del producto después de la transacción. */
        private BigDecimal afterBalance;
        /** Monto de la transacción. */
        private BigDecimal amountTransaction;
        /** Descripción o concepto de la transacción. */
        private String description;
        /** Fecha y hora en que se realizó la transacción. */
        private LocalDateTime transactionDate;
    }

    /**
     * DTO de respuesta recibido del {@code transactions-service} tras registrar
     * una transacción.
     */
    @Data
    public static class TransactionResponse {
        /** Identificador único de la transacción registrada. */
        private String id;
    }

    /**
     * Registra una transacción en el {@code transactions-service} de forma reactiva.
     *
     * <p>Construye el {@link TransactionRequest} con los parámetros recibidos,
     * realiza una petición POST y retorna un {@link Mono} vacío al completar.
     * Protegido por circuit breaker con nombre {@code transactionService}.
     *
     * @param id              identificador del producto bancario
     * @param productType     tipo de producto bancario
     * @param transactionType tipo de operación realizada
     * @param amount          monto de la transacción
     * @param previousBalance saldo anterior al movimiento
     * @param afterBalance    saldo posterior al movimiento
     * @param description     concepto o descripción de la operación
     * @return {@link Mono} vacío que completa cuando la transacción es registrada,
     *         o vacío si el fallback se activa
     */
    @CircuitBreaker(name = "transactionService", fallbackMethod = "fallbackRegister")
    public Mono<Void> register(String id,
            ProductType productType,
            TransactionType transactionType,
            BigDecimal amount,
            BigDecimal previousBalance,
            BigDecimal afterBalance,
            String description) {

        // Construye el payload de la transacción usando el patrón Builder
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

        // Envía la solicitud al transactions-service y descarta el resultado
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
     * Método de fallback invocado cuando el circuit breaker {@code transactionService}
     * está abierto o el servicio remoto no responde.
     *
     * <p>Registra el error en el log y retorna un {@link Mono} vacío para que
     * el flujo principal continúe sin interrupciones.
     *
     * @param id              identificador del producto involucrado
     * @param productType     tipo de producto bancario
     * @param transactionType tipo de operación que falló
     * @param amount          monto de la transacción fallida
     * @param previousBalance saldo anterior
     * @param afterBalance    saldo posterior
     * @param description     descripción de la operación
     * @param ex              excepción que causó la activación del fallback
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
