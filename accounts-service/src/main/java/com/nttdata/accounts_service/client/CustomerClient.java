package com.nttdata.accounts_service.client;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

import org.springframework.beans.factory.annotation.Value;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * CustomerClient - Cliente HTTP reactivo para comunicarse con el microservicio de clientes.
 *
 * <p>Actúa como intermediario entre el accounts-service y el customers-service.
 * Usa WebClient para peticiones no bloqueantes y un Circuit Breaker para resiliencia
 * ante fallos del servicio remoto.</p>
 */

// @Component: Marca esta clase como un bean de Spring gestionado por el contenedor IoC.
// Permite que sea inyectada automáticamente donde se necesite.
@Component

// @RequiredArgsConstructor: Lombok genera un constructor con todos los campos 'final',
// habilitando la inyección de dependencias sin @Autowired explícito.
@RequiredArgsConstructor

// @Slf4j: Lombok inyecta un logger SLF4J llamado 'log' para registrar eventos
// de depuración, información y errores en tiempo de ejecución.
@Slf4j
public class CustomerClient {

    /**
     * WebClient.Builder: Fábrica para crear instancias de WebClient.
     *
     * <p>Se inyecta como Builder (en lugar del WebClient directamente) porque permite
     * aplicar configuraciones adicionales como filtros de autenticación o load balancing
     * antes de construir el cliente final. En proyectos con Eureka, Spring lo configura
     * automáticamente con un LoadBalancerClient interceptor.</p>
     */
    private final WebClient.Builder webClientBuilder;

    /**
     * URL base del microservicio de clientes (customers-service).
     *
     * <p>Inyectada desde {@code clients.customers.base-url} en {@code application.yml}.
     * Cuando se usa Eureka, el nombre lógico (e.g., http://CUSTOMERS-SERVICE) es resuelto
     * automáticamente por el load balancer en tiempo de ejecución.</p>
     */
    @Value("${clients.customers.base-url}")
    private String customersBaseUrl;

    /**
     * DTO interno que mapea la respuesta del customers-service.
     *
     * <p>Contiene los campos esenciales del cliente necesarios para validar reglas de negocio
     * en el accounts-service, como verificar el tipo de cliente antes de abrir una cuenta.</p>
     *
     * <ul>
     *   <li>{@code id} - Identificador único del cliente.</li>
     *   <li>{@code type} - Tipo de cliente (e.g., PERSONAL, EMPRESARIAL).</li>
     *   <li>{@code profile} - Perfil del cliente (e.g., VIP, PYME).</li>
     * </ul>
     */
    // @Data: Lombok genera getters, setters, toString, equals y hashCode automáticamente.
    @Data
    public static class CustomerResponse {
        private String id;
        private String type;
        private String profile;
    }

    /**
     * Obtiene la información completa de un cliente desde el customers-service.
     *
     * <p>Realiza una petición GET reactiva al endpoint {@code /api/customers/{customerId}}
     * y deserializa la respuesta en un {@link CustomerResponse}.</p>
     *
     * <p>Protegido por Circuit Breaker "customerService": ante fallos repetidos o timeout,
     * el circuito se abre y redirige al método {@link #fallbackGetCustomer}.</p>
     *
     * @param customerId ID único del cliente a consultar.
     * @return {@code Mono<CustomerResponse>} con los datos del cliente, o el fallback si falla.
     */
    // @CircuitBreaker: Patrón de resiliencia que corta la llamada al servicio cuando falla
    // repetidamente. Parámetros:
    // - name: identifica la configuración del circuit breaker en application.yml.
    // - fallbackMethod: método invocado cuando el circuito está abierto o hay una excepción.
    @CircuitBreaker(name = "customerService", fallbackMethod = "fallbackGetCustomer")
    public Mono<CustomerResponse> getCustomer(String customerId) {

        // Traza de la operación para observabilidad y depuración
        log.info("Fetching customer info for customerId: {}", customerId);

        return webClientBuilder
                // Construye el WebClient con la configuración del builder (incluye load balancer)
                .build()
                // Define el método HTTP GET
                .get()
                // URI del endpoint remoto; {customerId} es reemplazado automáticamente como path variable
                .uri(customersBaseUrl + "/api/customers/{customerId}", customerId)
                // Envía la petición y habilita el manejo de la respuesta HTTP
                .retrieve()
                // Deserializa el cuerpo JSON de la respuesta en un objeto CustomerResponse
                .bodyToMono(CustomerResponse.class);
    }

    /**
     * Método de fallback para {@link #getCustomer}.
     *
     * <p>Invocado automáticamente por el Circuit Breaker cuando {@code getCustomer} lanza
     * una excepción o el circuito está abierto. Retorna un {@link CustomerResponse} con
     * valores "UNKNOWN" como respuesta segura, permitiendo que el flujo continúe sin
     * propagar el error al cliente HTTP.</p>
     *
     * @param customerId ID del cliente que no se pudo consultar.
     * @param ex         Excepción que activó el fallback (timeout, conexión rechazada, etc.).
     * @return {@code Mono<CustomerResponse>} con datos genéricos de tipo y perfil "UNKNOWN".
     */
    public Mono<CustomerResponse> fallbackGetCustomer(String customerId, Throwable ex) {

        // Registra el error identificando el cliente afectado para diagnóstico
        log.error("Fallback activated for customerId: {}", customerId);

        // Construye una respuesta segura con valores "UNKNOWN" para no interrumpir el flujo
        CustomerResponse fallback = new CustomerResponse();
        fallback.setId(customerId);       // Conserva el ID original del cliente
        fallback.setType("UNKNOWN");      // Tipo desconocido al no poder consultar el servicio
        fallback.setProfile("UNKNOWN");   // Perfil desconocido al no poder consultar el servicio

        // Retorna el fallback envuelto en un Mono para mantenerse en el flujo reactivo
        return Mono.just(fallback);
    }
}
