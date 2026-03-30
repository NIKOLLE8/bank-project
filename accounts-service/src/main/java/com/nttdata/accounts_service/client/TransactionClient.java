package com.nttdata.accounts_service.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.nttdata.accounts_service.model.ProductType;
import com.nttdata.accounts_service.model.TransactionType;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * TransactionClient - Cliente HTTP reactivo para registrar movimientos en el transactions-service.
 *
 * <p>Actúa como intermediario entre el accounts-service y el transactions-service.
 * Cada operación financiera (depósito, retiro, transferencia) genera un registro en el
 * historial de transacciones a través de este cliente.</p>
 *
 * <p>Usa WebClient para peticiones reactivas no bloqueantes, y un Circuit Breaker
 * para manejar fallos del servicio remoto de forma resiliente.</p>
 */

// @Component: Registra esta clase como bean de Spring. Al ser un @Component,
// Spring lo gestiona en el contenedor IoC y permite su inyección en otros beans.
@Component

// @RequiredArgsConstructor: Lombok genera el constructor con los campos 'final',
// permitiendo inyección de dependencias sin @Autowired ni constructor manual.
@RequiredArgsConstructor

// @Slf4j: Lombok inyecta un logger SLF4J ('log') para trazar operaciones
// y registrar errores en tiempo de ejecución.
@Slf4j
public class TransactionClient {

    /**
     * WebClient.Builder: Fábrica de instancias de WebClient.
     *
     * <p>Inyectado como Builder para permitir configuraciones adicionales
     * (filtros, timeouts, load balancing con Eureka) antes de construir el cliente.
     * Spring Boot auto-configura este builder con LoadBalancerExchangeFilterFunction
     * cuando Eureka está en el classpath.</p>
     */
    private final WebClient.Builder webClientBuilder;

    /**
     * URL base del microservicio de transacciones (transactions-service).
     *
     * <p>Valor inyectado desde {@code clients.transactions.base-url} en {@code application.yml}.
     * Con Eureka activo, el nombre lógico (e.g., http://TRANSACTIONS-SERVICE) es resuelto
     * al invocar la petición a través del load balancer.</p>
     */
    @Value("${clients.transactions.base-url}")
    private String transactionsBaseUrl;

    /**
     * DTO interno para construir el cuerpo de la petición al transactions-service.
     *
     * <p>Encapsula todos los datos necesarios para registrar una transacción:
     * el producto involucrado, los balances anteriores/posteriores, el monto
     * movido, el tipo de operación y la fecha exacta del movimiento.</p>
     */
    // @Data: Genera getters, setters, toString, equals y hashCode.
    @Data
    // @Builder: Habilita el patrón Builder para construir instancias de forma legible
    // (TransactionRequest.builder().productId(...).build()).
    @Builder
    // @NoArgsConstructor: Constructor vacío requerido por frameworks de serialización JSON.
    @NoArgsConstructor
    // @AllArgsConstructor: Constructor con todos los campos, requerido por @Builder junto a @NoArgsConstructor.
    @AllArgsConstructor
    public static class TransactionRequest {
        /** ID del producto financiero involucrado (cuenta de ahorro, cuenta corriente, etc.). */
        private String productId;
        /** Tipo de producto: SAVINGS_ACCOUNT, CURRENT_ACCOUNT, etc. */
        private ProductType productType;
        /** Tipo de transacción: DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT, etc. */
        private TransactionType type;
        /** Balance del producto antes de ejecutar la transacción. */
        private BigDecimal previousBalance;
        /** Balance del producto después de ejecutar la transacción. */
        private BigDecimal afterBalance;
        /** Monto movido en la transacción. */
        private BigDecimal amountTransaction;
        /** Descripción o concepto de la transacción (e.g., "Deposit", "Transfer to account"). */
        private String description;
        /** Fecha y hora exacta en que se realizó el movimiento. */
        private LocalDateTime transactionDate;
    }

    /**
     * DTO interno para mapear la respuesta del transactions-service.
     *
     * <p>Contiene únicamente el ID generado por el servicio remoto para el
     * registro de la transacción creada.</p>
     */
    // @Data: Genera getters y setters necesarios para la deserialización JSON.
    @Data
    public static class TransactionResponse {
        /** ID único asignado por el transactions-service al registro creado. */
        private String id;
    }

    /**
     * Registra una transacción financiera en el transactions-service.
     *
     * <p>Construye un {@link TransactionRequest} con todos los datos del movimiento
     * y lo envía mediante una petición POST reactiva al endpoint
     * {@code /api/transactions} del servicio de transacciones.</p>
     *
     * <p>Protegido por Circuit Breaker "transactionService": si el servicio falla
     * repetidamente, el circuito se abre y las llamadas son dirigidas al fallback
     * {@link #fallbackRegister} para evitar propagación de errores.</p>
     *
     * @param id              ID del producto financiero (cuenta, tarjeta) involucrado.
     * @param productType     Tipo de producto (e.g., SAVINGS_ACCOUNT, CURRENT_ACCOUNT).
     * @param transactionType Tipo de operación (e.g., DEPOSIT, WITHDRAWAL).
     * @param amount          Monto del movimiento financiero.
     * @param previousBalance Saldo del producto antes de la operación.
     * @param afterBalance    Saldo del producto después de la operación.
     * @param description     Descripción o concepto del movimiento.
     * @return {@code Mono<Void>} que completa al registrarse la transacción, o vacío en fallback.
     */
    // @CircuitBreaker: Patrón de resiliencia que "abre el circuito" cuando el servicio remoto
    // falla iterativamente, protegiendo el sistema de fallos en cascada.
    // - name: referencia la configuración de resiliencia en application.yml.
    // - fallbackMethod: método de respaldo invocado cuando el circuito está abierto o hay error.
    @CircuitBreaker(name = "transactionService", fallbackMethod = "fallbackRegister")
    public Mono<Void> register(String id,
            ProductType productType,
            TransactionType transactionType,
            BigDecimal amount,
            BigDecimal previousBalance,
            BigDecimal afterBalance,
            String description) {

        // Construye el payload para el transactions-service usando el patrón Builder.
        // Se registra la fecha actual como momento exacto de la transacción.
        TransactionRequest request = TransactionRequest.builder()
                .productId(id)
                .productType(productType)
                .type(transactionType)
                .amountTransaction(amount)
                .previousBalance(previousBalance)
                .afterBalance(afterBalance)
                .description(description)
                .transactionDate(LocalDateTime.now()) // Marca temporal del momento de la transacción
                .build();

        return webClientBuilder
                // Construye el WebClient con la configuración del builder (load balancer incluido)
                .build()
                // Define el método HTTP como POST para crear un nuevo recurso de transacción
                .post()
                // URI del endpoint de creación de transacciones en el servicio remoto
                .uri(transactionsBaseUrl + "/api/transactions")
                // Serializa el DTO de request como cuerpo JSON de la petición
                .bodyValue(request)
                // Envía la petición y prepara el procesamiento de la respuesta HTTP
                .retrieve()
                // Deserializa la respuesta en TransactionResponse (solo necesitamos el ID generado)
                .bodyToMono(TransactionResponse.class)
                // Registra en log el éxito de la operación con datos clave para trazabilidad
                .doOnSuccess(response -> log.info("Transaction registered: {} {} amount: {}",
                        transactionType, id, amount))
                // Descarta el resultado y convierte el Mono<TransactionResponse> en Mono<Void>,
                // ya que el caller no necesita el ID de la transacción creada
                .then();
    }

    /**
     * Método de fallback para {@link #register}.
     *
     * <p>Invocado automáticamente por el Circuit Breaker cuando {@code register} lanza
     * una excepción o el circuito está abierto. Retorna un {@code Mono.empty()} como
     * respuesta segura (fail-silent), permitiendo que la operación financiera principal
     * complete correctamente aunque el registro de historial falle.</p>
     *
     * <p><strong>Nota:</strong> Este comportamiento prioriza la disponibilidad del servicio
     * sobre la consistencia del historial. En escenarios críticos, considerar una estrategia
     * de reintento o almacenamiento temporal (outbox pattern).</p>
     *
     * @param id              ID del producto para el que falló el registro.
     * @param productType     Tipo de producto involucrado.
     * @param transactionType Tipo de operación que no pudo registrarse.
     * @param amount          Monto del movimiento no registrado.
     * @param previousBalance Balance previo al movimiento.
     * @param afterBalance    Balance posterior al movimiento.
     * @param description     Descripción del movimiento no registrado.
     * @param ex              Excepción que provocó la activación del fallback.
     * @return {@code Mono<Void>} vacío que completa sin emitir ni error, ni valor.
     */
    public Mono<Void> fallbackRegister(String id,
            ProductType productType,
            TransactionType transactionType,
            BigDecimal amount,
            BigDecimal previousBalance,
            BigDecimal afterBalance,
            String description,
            Throwable ex) {

        // Registra el error con todos los datos relevantes para diagnóstico posterior
        log.error("Fallback activated for transaction registration. productId: {}, type: {}, error: {}",
                id, transactionType, ex.getMessage());

        // Retorna un Mono vacío (fail-silent): el flujo principal de la cuenta continúa
        // aunque el historial de transacciones no haya podido registrarse en este momento.
        return Mono.empty();
    }
}
