package com.nttdata.transactions_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nttdata.transactions_service.model.ProductType;
import com.nttdata.transactions_service.model.Transaction;
import com.nttdata.transactions_service.model.TransactionType;
import com.nttdata.transactions_service.service.TransactionsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Controlador REST que expone los endpoints HTTP para la gestión de transacciones
 * bancarias.
 *
 * <p>Maneja el registro y consulta de transacciones sobre productos bancarios
 * (cuentas, créditos y tarjetas de crédito) de forma reactiva, utilizando
 * {@link Mono} y {@link Flux} del proyecto Reactor.
 *
 * <p>Todos los endpoints están disponibles bajo la ruta base {@code /api/transactions}.
 *
 * @see TransactionsService
 * @see Transaction
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionsController {

    /**
     * Servicio que contiene la lógica de negocio para la gestión de transacciones.
     * Inyectado por constructor gracias a {@code @RequiredArgsConstructor}.
     */
    private final TransactionsService transactionsService;

    /**
     * Registra una nueva transacción en el sistema.
     *
     * <p>Persiste la transacción recibida en el cuerpo de la petición y retorna
     * la transacción creada con su ID asignado y fecha de registro.
     *
     * @param transaction objeto con los datos de la transacción a registrar
     * @return {@link Mono} que emite un {@link ResponseEntity} con la transacción
     *         creada y estado HTTP 201, o error si los datos son inválidos
     */
    @Operation(
        summary = "Create a new transaction",
        description = "Registers a new transaction for a banking product"
    )
    @ApiResponse(
        responseCode = "201",
        description = "Transaction created successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Transaction.class))
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request data",
        content = @Content(mediaType = "application/json")
    )
    @PostMapping
    public Mono<ResponseEntity<Transaction>> register(@RequestBody Transaction transaction) {

        log.info("POST /api/transactions type: {}", transaction.getType());

        // map transforma la transacción creada en un ResponseEntity con estado 201 CREATED
        return transactionsService.registerTransaction(transaction)
                .map(newTransaction -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(newTransaction));
    }

    /**
     * Obtiene la lista de todas las transacciones registradas en el sistema.
     *
     * @return {@link Flux} que emite todas las transacciones existentes
     */
    @Operation(
        summary = "Get all transactions",
        description = "Returns all registered transactions"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Transactions found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Transaction.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "No transactions found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping
    public Flux<Transaction> findAll() {

        log.info("GET /api/transactions");

        return transactionsService.findAllTransactions();
    }

    /**
     * Obtiene una transacción por su identificador único.
     *
     * @param id identificador único de la transacción en MongoDB
     * @return {@link Mono} que emite un {@link ResponseEntity} con la transacción
     *         encontrada y estado HTTP 200, o error 404 si no existe
     */
    @Operation(
        summary = "Get a transaction by ID",
        description = "Returns a single transaction by its unique identifier"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Transaction found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Transaction.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Transaction not found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping("/{id}")
    public Mono<ResponseEntity<Transaction>> findById(@PathVariable String id) {

        log.info("GET /api/transactions/{}", id);

        // map transforma la transacción encontrada en un ResponseEntity 200 OK
        return transactionsService.findTransactionById(id)
                .map(ResponseEntity::ok);
    }

    /**
     * Obtiene el historial de transacciones de un producto ordenadas por fecha
     * descendente (más recientes primero).
     *
     * @param productId identificador del producto bancario (cuenta, crédito o tarjeta)
     * @return {@link Flux} que emite las transacciones del producto ordenadas por fecha
     */
    @Operation(
        summary = "Get transaction history for a product",
        description = "Returns all transactions for a given product, ordered by date descending"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Transactions found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Transaction.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Product not found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping("/product/{productId}")
    public Flux<Transaction> findHistory(@PathVariable String productId) {

        log.info("GET /api/transactions/product/{}", productId);

        return transactionsService.findByProductIdOrderByDate(productId);
    }

    /**
     * Obtiene las transacciones de un tipo específico para un producto dado.
     *
     * <p>Permite filtrar el historial de un producto por tipo de operación,
     * por ejemplo: solo depósitos, solo retiros, etc.
     *
     * @param productId identificador del producto bancario
     * @param type      tipo de transacción a filtrar (DEPOSIT, WITHDRAWAL, etc.)
     * @return {@link Flux} que emite las transacciones que coinciden con el producto
     *         y tipo especificados
     */
    @Operation(
        summary = "Get transactions by product and type",
        description = "Returns transactions of a specific type for a given product"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Transactions found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Transaction.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Product not found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping("/product/{productId}/type/{type}")
    public Flux<Transaction> findByProductAndType(
            @PathVariable String productId,
            @PathVariable TransactionType type) {

        log.info("GET /api/transactions/product/{}/type/{}", productId, type);

        return transactionsService.findByProductIdAndType(productId, type);
    }

    /**
     * Obtiene todas las transacciones asociadas a un tipo de producto bancario.
     *
     * <p>Permite consultar el histórico consolidado por categoría de producto:
     * {@code ACCOUNT}, {@code CREDIT} o {@code CREDIT_CARD}.
     *
     * @param productType tipo de producto bancario a filtrar
     * @return {@link Flux} que emite las transacciones del tipo de producto indicado
     */
    @Operation(
        summary = "Get all transactions by product type",
        description = "Returns all transactions filtered by the type of banking product"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Transactions found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Transaction.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Product type not found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping("/product-type/{productType}")
    public Flux<Transaction> findByProductType(@PathVariable ProductType productType) {

        log.info("GET /api/transactions/product-type/{}", productType);

        return transactionsService.findByProductType(productType);
    }
}
