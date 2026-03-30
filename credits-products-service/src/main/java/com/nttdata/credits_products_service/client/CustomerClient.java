package com.nttdata.credits_products_service.client;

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
 * Resilience4j para proteger el flujo en caso de fallos en el servicio remoto
 * mediante un circuit breaker.
 *
 * <p>La URL base del servicio se inyecta desde la propiedad
 * {@code clients.customers.base-url} del archivo {@code application.yml}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerClient {

    /**
     * Builder de {@link WebClient} preconfigurado con load balancing y timeout
     * para la comunicación entre microservicios.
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
     * Obtiene el tipo de cliente ({@code PERSONAL} o {@code BUSINESS}) consultando
     * el {@code customers-service} por su ID.
     *
     * <p>Protegido por un circuit breaker con nombre {@code customerService}.
     * En caso de fallo, se invoca el método {@link #fallbackCustomerType}.
     *
     * @param customerId identificador único del cliente
     * @return {@link Mono} que emite el tipo de cliente como cadena,
     *         o {@code "UNKNOWN"} si el circuit breaker activa el fallback
     */
    @CircuitBreaker(name = "customerService", fallbackMethod = "fallbackCustomerType")
    public Mono<String> getCustomerType(String customerId) {

        log.info("Fetching customer type for customerId: {}", customerId);

        // Realiza la petición GET al customers-service y extrae el campo "type"
        return webClientBuilder.build()
                .get()
                .uri(customersBaseUrl + "/api/customers/{customerId}", customerId)
                .retrieve()
                .bodyToMono(CustomerResponse.class)
                .map(CustomerResponse::getType);
    }

    /**
     * Método de fallback invocado cuando el circuit breaker {@code customerService}
     * está abierto o el servicio remoto no responde.
     *
     * <p>Retorna {@code "UNKNOWN"} como tipo de cliente por defecto,
     * permitiendo que el flujo continúe de forma controlada.
     *
     * @param customerId identificador del cliente que se intentó consultar
     * @param ex         excepción que causó la activación del fallback
     * @return {@link Mono} que emite {@code "UNKNOWN"} como tipo de cliente
     */
    public Mono<String> fallbackCustomerType(String customerId, Throwable ex) {
        log.error("Fallback activated for customerId: {}", customerId);
        return Mono.just("UNKNOWN");
    }
}
