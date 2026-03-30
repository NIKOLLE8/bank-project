package com.nttdata.accounts_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * CreditCardClient - Cliente HTTP reactivo para comunicarse con el microservicio de tarjetas de crédito.
 *
 * <p>Este componente actúa como intermediario entre el accounts-service y el credits-cards-service.
 * Utiliza WebClient (programación reactiva) para realizar peticiones HTTP no bloqueantes,
 * e integra un Circuit Breaker para manejar fallos de forma resiliente.</p>
 */

// @Component: Registra esta clase como un bean de Spring, permitiendo su inyección automática
// en otros componentes del contexto de la aplicación.
@Component

// @RequiredArgsConstructor: Genera automáticamente un constructor con todos los campos 'final',
// lo cual permite la inyección de dependencias sin necesidad de escribir el constructor manualmente.
@RequiredArgsConstructor

// @Slf4j: Inyecta un logger (log) generado por Lombok usando SLF4J,
// utilizado para registrar trazas e información de depuración en tiempo de ejecución.
@Slf4j
public class CreditCardClient {

    /**
     * WebClient.Builder: Fábrica para construir instancias de WebClient.
     *
     * <p>Se inyecta como dependencia en lugar de WebClient directamente para permitir
     * configuraciones intermedias (filtros, timeouts, etc.) antes de construir el cliente.
     * Es el mecanismo principal para realizar peticiones HTTP reactivas.</p>
     */
    private final WebClient.Builder webClientBuilder;

    /**
     * URL base del microservicio de tarjetas de crédito.
     *
     * <p>El valor se inyecta desde la propiedad {@code clients.credit-cards.base-url}
     * definida en {@code application.yml}. En un entorno con Eureka, esta URL usa el nombre
     * lógico del servicio (e.g., http://CREDITS-CARDS-SERVICE) y el load balancer resuelve
     * la instancia real en tiempo de ejecución.</p>
     */
    @Value("${clients.credit-cards.base-url}")
    private String creditCardsBaseUrl;

    /**
     * Verifica si un cliente tiene al menos una tarjeta de crédito registrada.
     *
     * <p>Realiza una petición GET reactiva al endpoint {@code /api/credit-cards/customer/{customerId}}
     * del microservicio de tarjetas de crédito y retorna {@code true} si existe al menos un elemento
     * en la respuesta, o {@code false} si la colección está vacía.</p>
     *
     * <p>Está protegido por un Circuit Breaker llamado "creditCardService". Si el servicio
     * remoto falla o supera el umbral de errores configurado, el circuit breaker se abre
     * y redirige las llamadas al método {@link #fallbackHasCreditCard}.</p>
     *
     * @param customerId ID único del cliente a verificar.
     * @return {@code Mono<Boolean>} que emite {@code true} si el cliente tiene tarjetas de crédito,
     *         {@code false} en caso contrario o ante un fallo del servicio.
     */
    // @CircuitBreaker: Patrón de resiliencia que "abre el circuito" cuando el servicio destino
    // falla repetidamente, evitando llamadas innecesarias y protegiendo el sistema de fallos en cascada.
    // - name: nombre del circuit breaker (debe coincidir con la configuración en application.yml/properties).
    // - fallbackMethod: método alternativo que se invoca cuando el circuito está abierto o hay un error.
    @CircuitBreaker(name = "creditCardService", fallbackMethod = "fallbackHasCreditCard")
    public Mono<Boolean> hasCreditCard(String customerId) {

        // Registro de la operación para trazabilidad y depuración
        log.info("Checking if customer {} has credit card", customerId);

        return webClientBuilder
                // Construye una instancia de WebClient con la configuración actual del builder
                .build()
                // Define el método HTTP como GET
                .get()
                // URI del endpoint remoto; {customerId} es un path variable reemplazado automáticamente
                .uri(creditCardsBaseUrl + "/api/credit-cards/customer/{customerId}", customerId)
                // Envía la petición y prepara el manejo de la respuesta HTTP
                .retrieve()
                // Deserializa el cuerpo de la respuesta como un Flux de objetos genéricos (lista de tarjetas)
                .bodyToFlux(Object.class)
                // Emite 'true' si el Flux contiene al menos un elemento, 'false' si está vacío
                .hasElements();
    }

    /**
     * Método de fallback para {@link #hasCreditCard}.
     *
     * <p>Es invocado automáticamente por el Circuit Breaker cuando ocurre una excepción
     * en {@code hasCreditCard} o cuando el circuito está en estado abierto.
     * Retorna {@code false} como valor seguro por defecto (fail-safe), indicando
     * que no se pudo confirmar la existencia de tarjetas de crédito.</p>
     *
     * @param customerId ID del cliente para el que falló la consulta.
     * @param ex         Excepción que provocó la activación del fallback.
     * @return {@code Mono<Boolean>} que siempre emite {@code false}.
     */
    public Mono<Boolean> fallbackHasCreditCard(String customerId, Throwable ex) {
        // Registra el error con el ID del cliente afectado para facilitar el diagnóstico
        log.error("Fallback activated for credit card check. customerId: {}", customerId);

        // Retorna false como respuesta segura cuando el servicio no está disponible,
        // permitiendo que el flujo principal continúe sin lanzar una excepción al cliente
        return Mono.just(false);
    }
}
