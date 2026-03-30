package com.nttdata.credits_products_service.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nttdata.credits_products_service.client.CustomerClient;
import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;
import com.nttdata.credits_products_service.service.CreditsProductsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Controlador REST que expone los endpoints HTTP para la gestión de
 * productos de crédito bancario.
 *
 * <p>Maneja el ciclo completo de un crédito: creación, consulta, actualización,
 * eliminación y registro de pagos. Consulta el tipo de cliente al
 * {@code customers-service} antes de crear un crédito para aplicar las
 * reglas de negocio correctas.
 *
 * <p>Todos los endpoints están disponibles bajo la ruta base {@code /api/credits}.
 *
 * @see CreditsProductsService
 * @see CustomerClient
 * @see Credit
 */
@RestController
@RequestMapping("/api/credits")
@RequiredArgsConstructor
@Slf4j
public class CreditsProductsController {

    /**
     * Servicio con la lógica de negocio para la gestión de créditos.
     */
    private final CreditsProductsService creditsProductsService;

    /**
     * Cliente HTTP para consultar el tipo de cliente en el {@code customers-service}.
     */
    private final CustomerClient customerClient;

    /**
     * Crea un nuevo producto de crédito para un cliente.
     *
     * <p>Consulta el tipo del cliente en el {@code customers-service} antes de
     * delegar la creación al servicio, para validar reglas de negocio según
     * si el cliente es {@code PERSONAL} o {@code BUSINESS}.
     *
     * @param credit datos del crédito a crear
     * @return {@link Mono} con el crédito creado y estado HTTP 201
     */
    @Operation(summary = "Create a new credit", description = "Creates a new bank credit for a customer")
    @ApiResponse(responseCode = "201", description = "Credit created successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request",
        content = @Content(mediaType = "application/json"))
    @PostMapping
    public Mono<ResponseEntity<Credit>> create(@RequestBody Credit credit) {

        log.info("POST /api/credits for customer: {}", credit.getCustomerId());

        // Consulta el tipo de cliente reactivamente antes de crear el crédito
        return customerClient.getCustomerType(credit.getCustomerId())
                .flatMap(customerType -> creditsProductsService.createCredit(credit, customerType))
                .map(savedCredit -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(savedCredit));
    }

    /**
     * Obtiene todos los créditos, con filtrado opcional por estado.
     *
     * @param status estado del crédito para filtrar (opcional)
     * @return {@link ResponseEntity} con un {@link Flux} de créditos
     */
    @Operation(summary = "Get all credits", description = "Returns all bank credits, optionally filtered by status")
    @ApiResponse(responseCode = "200", description = "Credits found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping
    public ResponseEntity<Flux<Credit>> findAll(
            @RequestParam(required = false) CreditStatus status) {

        log.info("GET /api/credits with status: {}", status);

        // Filtra por estado si se proporciona, de lo contrario retorna todos
        if (status != null) {
            return ResponseEntity.ok(creditsProductsService.findCreditsByStatus(status));
        }
        return ResponseEntity.ok(creditsProductsService.findAllCredits());
    }

    /**
     * Obtiene un crédito por su identificador único.
     *
     * @param id identificador único del crédito
     * @return {@link Mono} con el crédito encontrado y estado HTTP 200,
     *         o error 404 si no existe
     */
    @Operation(summary = "Get credit by ID", description = "Returns a bank credit by its ID")
    @ApiResponse(responseCode = "200", description = "Credit found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/{id}")
    public Mono<ResponseEntity<Credit>> findById(@PathVariable String id) {

        log.info("GET /api/credits/{}", id);

        return creditsProductsService.findCreditById(id)
                .map(ResponseEntity::ok);
    }

    /**
     * Obtiene todos los créditos de un cliente, con filtrado opcional por estado.
     *
     * @param customerId identificador único del cliente
     * @param status     estado del crédito para filtrar (opcional)
     * @return {@link ResponseEntity} con un {@link Flux} de créditos del cliente
     */
    @Operation(summary = "Get credits by customer", description = "Returns all credits for a customer")
    @ApiResponse(responseCode = "200", description = "Credits found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Flux<Credit>> findByCustomer(
            @PathVariable String customerId,
            @RequestParam(required = false) CreditStatus status) {

        log.info("GET /api/credits/customer/{} with status: {}", customerId, status);

        if (status != null) {
            return ResponseEntity.ok(
                    creditsProductsService.findCreditsByCustomerIdAndStatus(customerId, status));
        }
        return ResponseEntity.ok(creditsProductsService.findCreditsByCustomerId(customerId));
    }

    /**
     * Obtiene los créditos de un cliente filtrados por tipo de crédito.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de crédito a filtrar (PERSONAL o BUSINESS)
     * @return {@link ResponseEntity} con un {@link Flux} de créditos filtrados
     */
    @Operation(summary = "Get credits by customer and type",
        description = "Returns all credits for a customer by type")
    @ApiResponse(responseCode = "200", description = "Credits found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/customer/{customerId}/type/{type}")
    public ResponseEntity<Flux<Credit>> findByCustomerAndType(
            @PathVariable String customerId,
            @PathVariable CreditType type) {

        log.info("GET /api/credits/customer/{}/type/{}", customerId, type);

        return ResponseEntity.ok(
                creditsProductsService.findCreditsByCustomerIdAndType(customerId, type));
    }

    /**
     * Obtiene el resumen del saldo actual de un crédito.
     *
     * <p>Retorna campos clave como el monto original, saldo pendiente,
     * total pagado y cuota mensual.
     *
     * @param id identificador único del crédito
     * @return {@link Mono} con un mapa de datos financieros del crédito
     */
    @Operation(summary = "Get credit balance", description = "Returns the balance summary of a bank credit")
    @ApiResponse(responseCode = "200", description = "Credit balance found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/{id}/balance")
    public Mono<ResponseEntity<Map<String, Object>>> getBalance(@PathVariable String id) {

        log.info("GET /api/credits/{}/balance", id);

        return creditsProductsService.findCreditById(id)
                .map(credit -> ResponseEntity.ok(Map.of(
                        "creditId", credit.getId(),
                        "creditType", credit.getCreditType(),
                        "creditAmount", credit.getCreditAmount(),
                        "creditBalance", credit.getCreditBalance(),
                        "totalPaid", credit.getTotalPaid(),
                        "monthlyPayment", credit.getMonthlyPayment())));
    }

    /**
     * Actualiza los parámetros de un crédito existente (tasa y cuotas).
     *
     * @param id     identificador único del crédito a actualizar
     * @param credit objeto con los nuevos datos
     * @return {@link Mono} con el crédito actualizado y estado HTTP 200
     */
    @Operation(summary = "Update credit", description = "Updates a bank credit by its ID")
    @ApiResponse(responseCode = "200", description = "Credit updated successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @PutMapping("/{id}")
    public Mono<ResponseEntity<Credit>> update(@PathVariable String id, @RequestBody Credit credit) {

        log.info("PUT /api/credits/{}", id);

        return creditsProductsService.updateCredit(id, credit)
                .map(ResponseEntity::ok);
    }

    /**
     * Elimina (soft delete) un crédito por su ID.
     *
     * <p>Solo se permite eliminar créditos con saldo cero. El registro
     * no se borra físicamente, sino que su estado cambia a {@code INACTIVE}.
     *
     * @param id identificador único del crédito a eliminar
     * @return {@link Mono} vacío con estado HTTP 204 al completar
     */
    @Operation(summary = "Delete credit", description = "Soft-deletes a bank credit by its ID")
    @ApiResponse(responseCode = "204", description = "Credit deleted successfully",
        content = @Content(mediaType = "application/json"))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable String id) {

        log.info("DELETE /api/credits/{}", id);

        return creditsProductsService.deleteCredit(id)
                .then(Mono.just(ResponseEntity.noContent().build()));
    }

    /**
     * Registra un pago sobre un crédito activo.
     *
     * <p>El cuerpo de la petición debe incluir los campos {@code amount}
     * (monto del pago) y opcionalmente {@code description}.
     *
     * @param id   identificador único del crédito
     * @param body mapa con {@code amount} y opcionalmente {@code description}
     * @return {@link Mono} con el crédito actualizado tras aplicar el pago
     */
    @Operation(summary = "Make a payment", description = "Registers a payment on an active credit")
    @ApiResponse(responseCode = "200", description = "Payment made successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Credit.class)))
    @ApiResponse(responseCode = "404", description = "Credit not found",
        content = @Content(mediaType = "application/json"))
    @PostMapping("/{id}/payment")
    public Mono<ResponseEntity<Credit>> payment(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {

        log.info("POST /api/credits/{}/payment", id);

        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        String description = (String) body.getOrDefault("description", "Credit payment");

        return creditsProductsService.payment(id, amount, description)
                .map(ResponseEntity::ok);
    }
}
