package com.nttdata.credits_cards_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Cliente HTTP reactivo para comunicarse con el microservicio de clientes
 * ({@code customers-service}).
 *
 * <p>Utiliza {@link WebClient} con load balancing a través de Eureka y
 * Resilience4j para proteger el flujo ante fallos mediante un circuit breaker.
 *
 * <p>La URL base se inyecta desde {@code clients.customers.base-url}
 * en {@code application.yml}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerClient {

    /**
     * Builder de {@link WebClient} preconfigurado con load balancing y timeout.
     */
    private final WebClient.Builder webClientBuilder;

    /**
     * URL base del {@code customers-service}, inyectada desde {@code application.yml}.
     */
    @Value("${clients.customers.base-url}")
    private String customersBaseUrl;

    /**
     * DTO interno para mapear la respuesta del {@code customers-service}
     * al consultar un cliente por ID.
     */
    @Data
    public static class CustomerResponse {
        /** Identificador único del cliente. */
        private String id;
        /** Tipo de cliente: {@code PERSONAL} o {@code BUSINESS}. */
        private String type;
    }

    /**
     * Obtiene el tipo de cliente ({@code PERSONAL} o {@code BUSINESS})
     * consultando el {@code customers-service}.
     *
     * <p>Protegido por circuit breaker {@code customerService}.
     * En caso de fallo activa {@link #fallbackCustomerType}.
     *
     * @param customerId identificador único del cliente
     * @return {@link Mono} con el tipo de cliente, o {@code "UNKNOWN"} en fallback
     */
    @CircuitBreaker(name = "customerService", fallbackMethod = "fallbackCustomerType")
    public Mono<String> getCustomerType(String customerId) {

        log.info("Fetching customer type for customerId: {}", customerId);

        return webClientBuilder.build()
                .get()
                .uri(customersBaseUrl + "/api/customers/{customerId}", customerId)
                .retrieve()
                .bodyToMono(CustomerResponse.class)
                .map(CustomerResponse::getType);
    }

    /**
     * Fallback activado cuando el circuit breaker {@code customerService} abre.
     *
     * @param customerId identificador del cliente consultado
     * @param ex         excepción que causó el fallback
     * @return {@link Mono} con {@code "UNKNOWN"} como tipo de cliente por defecto
     */
    public Mono<String> fallbackCustomerType(String customerId, Throwable ex) {
        log.error("Fallback activated for customerId: {}", customerId);
        return Mono.just("UNKNOWN");
    }
}
