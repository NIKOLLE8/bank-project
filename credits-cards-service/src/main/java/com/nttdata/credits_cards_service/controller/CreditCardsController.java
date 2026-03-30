package com.nttdata.credits_cards_service.controller;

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

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import com.nttdata.credits_cards_service.client.CustomerClient;
import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;
import com.nttdata.credits_cards_service.model.CreditCardType;
import com.nttdata.credits_cards_service.service.CreditsCardsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

/**
 * Controlador REST que expone los endpoints HTTP para la gestión de
 * tarjetas de crédito bancarias.
 *
 * <p>Maneja el ciclo completo de una tarjeta de crédito: creación, consulta,
 * actualización, eliminación y registro de cargos/pagos. Consulta el tipo
 * de cliente al {@code customers-service} antes de crear la tarjeta.
 *
 * <p>Todos los endpoints están disponibles bajo la ruta base
 * {@code /api/credit-cards}.
 *
 * @see CreditsCardsService
 * @see CustomerClient
 * @see CreditCard
 */
@RestController
@RequestMapping("/api/credit-cards")
@RequiredArgsConstructor
@Slf4j
public class CreditCardsController {

    /**
     * Servicio con la lógica de negocio para la gestión de tarjetas de crédito.
     */
    private final CreditsCardsService creditsCardsService;

    /**
     * Cliente HTTP para consultar el tipo de cliente en el {@code customers-service}.
     */
    private final CustomerClient customerClient;

    /**
     * Crea una nueva tarjeta de crédito para un cliente.
     *
     * <p>Consulta el tipo de cliente reactivamente para que el servicio
     * pueda aplicar las reglas de negocio según si es {@code PERSONAL}
     * o {@code BUSINESS}.
     *
     * @param creditCard datos de la tarjeta a crear
     * @return {@link Mono} con la tarjeta creada y estado HTTP 201
     */
    @Operation(summary = "Create a new credit card", description = "Creates a new credit card for a customer")
    @ApiResponse(responseCode = "201", description = "Credit card created successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request",
        content = @Content(mediaType = "application/json"))
    @PostMapping
    public Mono<ResponseEntity<CreditCard>> create(@RequestBody CreditCard creditCard) {

        log.info("POST /api/credit-cards for customer: {}", creditCard.getCustomerId());

        return customerClient.getCustomerType(creditCard.getCustomerId())
                .flatMap(customerType -> creditsCardsService.createCreditCard(creditCard, customerType))
                .map(savedCard -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(savedCard));
    }

    /**
     * Obtiene todas las tarjetas de crédito, con filtrado opcional por estado.
     *
     * @param status estado de la tarjeta para filtrar (opcional)
     * @return {@link ResponseEntity} con un {@link Flux} de tarjetas de crédito
     */
    @Operation(summary = "Get all credit cards", description = "Returns all credit cards, optionally filtered by status")
    @ApiResponse(responseCode = "200", description = "Credit cards retrieved successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping
    public ResponseEntity<Flux<CreditCard>> findAll(
            @RequestParam(required = false) CreditCardStatus status) {

        log.info("GET /api/credit-cards with status: {}", status);

        if (status != null) {
            return ResponseEntity.ok(creditsCardsService.findCreditCardsByStatus(status));
        }
        return ResponseEntity.ok(creditsCardsService.findAllCreditCards());
    }

    /**
     * Obtiene una tarjeta de crédito por su identificador único.
     *
     * @param id identificador único de la tarjeta
     * @return {@link Mono} con la tarjeta encontrada y estado HTTP 200,
     *         o error 404 si no existe
     */
    @Operation(summary = "Get a credit card by id", description = "Returns a credit card by its ID")
    @ApiResponse(responseCode = "200", description = "Credit card retrieved successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/{id}")
    public Mono<ResponseEntity<CreditCard>> findById(@PathVariable String id) {

        log.info("GET /api/credit-cards/{}", id);

        return creditsCardsService.findCreditCardById(id)
                .map(ResponseEntity::ok);
    }

    /**
     * Obtiene todas las tarjetas de crédito de un cliente, con filtrado
     * opcional por estado.
     *
     * @param customerId identificador único del cliente
     * @param status     estado de la tarjeta para filtrar (opcional)
     * @return {@link ResponseEntity} con un {@link Flux} de tarjetas del cliente
     */
    @Operation(summary = "Get all credit cards of a customer",
        description = "Returns all credit cards of a customer, optionally filtered by status")
    @ApiResponse(responseCode = "200", description = "Credit cards retrieved successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Flux<CreditCard>> findByCustomer(
            @PathVariable String customerId,
            @RequestParam(required = false) CreditCardStatus status) {

        log.info("GET /api/credit-cards/customer/{} with status: {}", customerId, status);

        if (status != null) {
            return ResponseEntity.ok(
                    creditsCardsService.findCreditCardsByCustomerIdAndStatus(customerId, status));
        }
        return ResponseEntity.ok(creditsCardsService.findCreditCardsByCustomerId(customerId));
    }

    /**
     * Obtiene las tarjetas de crédito de un cliente filtradas por tipo.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de tarjeta (PERSONAL o BUSINESS)
     * @return {@link ResponseEntity} con un {@link Flux} de tarjetas filtradas
     */
    @Operation(summary = "Get all credit cards of a customer by type",
        description = "Returns all credit cards of a customer filtered by type")
    @ApiResponse(responseCode = "200", description = "Credit cards retrieved successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/customer/{customerId}/type/{type}")
    public ResponseEntity<Flux<CreditCard>> findByCustomerAndType(
            @PathVariable String customerId,
            @PathVariable CreditCardType type) {

        log.info("GET /api/credit-cards/customer/{}/type/{}", customerId, type);

        return ResponseEntity.ok(
                creditsCardsService.findCreditCardsByCustomerIdAndCardType(customerId, type));
    }

    /**
     * Obtiene el resumen del saldo de una tarjeta de crédito.
     *
     * <p>Retorna campos clave: ID, número de tarjeta, tipo, límite,
     * saldo actual, crédito disponible y estado.
     *
     * @param id identificador único de la tarjeta
     * @return {@link Mono} con un mapa de datos financieros de la tarjeta
     */
    @Operation(summary = "Get the balance of a credit card",
        description = "Returns the balance summary of a credit card")
    @ApiResponse(responseCode = "200", description = "Credit card balance retrieved successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @GetMapping("/{id}/balance")
    public Mono<ResponseEntity<Map<String, Object>>> getBalance(@PathVariable String id) {

        log.info("GET /api/credit-cards/{}/balance", id);

        return creditsCardsService.findCreditCardById(id)
                .map(card -> ResponseEntity.ok(Map.of(
                        "cardId", card.getId(),
                        "cardNumber", card.getCardNumber(),
                        "cardType", card.getCardType(),
                        "creditLimit", card.getCreditLimit(),
                        "currentBalance", card.getCurrentBalance(),
                        "availableCredit", card.getAvailableCredit(),
                        "status", card.getStatus())));
    }

    /**
     * Actualiza el límite de crédito y/o el estado de una tarjeta de crédito.
     *
     * @param id         identificador único de la tarjeta a actualizar
     * @param creditCard objeto con los nuevos datos
     * @return {@link Mono} con la tarjeta actualizada y estado HTTP 200
     */
    @Operation(summary = "Update a credit card by id",
        description = "Updates the credit limit or status of a credit card")
    @ApiResponse(responseCode = "200", description = "Credit card updated successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @PutMapping("/{id}")
    public Mono<ResponseEntity<CreditCard>> update(
            @PathVariable String id,
            @RequestBody CreditCard creditCard) {

        log.info("PUT /api/credit-cards/{}", id);

        return creditsCardsService.updateCreditCard(id, creditCard)
                .map(ResponseEntity::ok);
    }

    /**
     * Elimina (soft delete) una tarjeta de crédito por su ID.
     *
     * <p>Solo se permite eliminar tarjetas con saldo cero. El estado
     * cambia a {@code INACTIVE} sin borrar el documento.
     *
     * @param id identificador único de la tarjeta a eliminar
     * @return {@link Mono} vacío con estado HTTP 204 al completar
     */
    @Operation(summary = "Delete a credit card by id", description = "Soft-deletes a credit card")
    @ApiResponse(responseCode = "204", description = "Credit card deleted successfully",
        content = @Content(mediaType = "application/json"))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable String id) {

        log.info("DELETE /api/credit-cards/{}", id);

        return creditsCardsService.deleteCreditCard(id)
                .then(Mono.just(ResponseEntity.noContent().build()));
    }

    /**
     * Registra un cargo (consumo) sobre una tarjeta de crédito activa.
     *
     * <p>El cuerpo de la petición debe incluir {@code amount} y opcionalmente
     * {@code description}.
     *
     * @param id   identificador único de la tarjeta
     * @param body mapa con {@code amount} y {@code description}
     * @return {@link Mono} con la tarjeta actualizada tras el cargo
     */
    @Operation(summary = "Charge a credit card", description = "Registers a charge on an active credit card")
    @ApiResponse(responseCode = "200", description = "Credit card charged successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @PostMapping("/{id}/charge")
    public Mono<ResponseEntity<CreditCard>> charge(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {

        log.info("POST /api/credit-cards/{}/charge", id);

        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        String description = (String) body.getOrDefault("description", "Card charge");

        return creditsCardsService.charge(id, amount, description)
                .map(ResponseEntity::ok);
    }

    /**
     * Registra un pago sobre una tarjeta de crédito.
     *
     * <p>Reduce el saldo actual e incrementa el crédito disponible.
     * Las tarjetas {@code BLOCKED} pueden recibir pagos.
     * El cuerpo debe incluir {@code amount} y opcionalmente {@code description}.
     *
     * @param id   identificador único de la tarjeta
     * @param body mapa con {@code amount} y {@code description}
     * @return {@link Mono} con la tarjeta actualizada tras el pago
     */
    @Operation(summary = "Payment of a credit card", description = "Registers a payment on a credit card")
    @ApiResponse(responseCode = "200", description = "Credit card payment made successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreditCard.class)))
    @ApiResponse(responseCode = "404", description = "Credit card not found",
        content = @Content(mediaType = "application/json"))
    @PostMapping("/{id}/payment")
    public Mono<ResponseEntity<CreditCard>> payment(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {

        log.info("POST /api/credit-cards/{}/payment", id);

        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        String description = (String) body.getOrDefault("description", "Card payment");

        return creditsCardsService.payment(id, amount, description)
                .map(ResponseEntity::ok);
    }
}
