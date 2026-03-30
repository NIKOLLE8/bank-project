package com.nttdata.transactions_service.repository;

import java.time.LocalDateTime;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.nttdata.transactions_service.model.ProductType;
import com.nttdata.transactions_service.model.Transaction;
import com.nttdata.transactions_service.model.TransactionType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Repositorio reactivo para la gestión de transacciones en MongoDB.
 *
 * <p>Extiende {@link ReactiveMongoRepository} para heredar las operaciones
 * CRUD básicas de forma no bloqueante. Define además métodos de consulta
 * personalizados derivados de convenciones de nomenclatura de Spring Data.
 *
 * <p>Todas las operaciones retornan tipos reactivos ({@link Mono} o {@link Flux})
 * para integrarse de forma natural con el flujo reactivo de la aplicación.
 *
 * @see Transaction
 * @see ReactiveMongoRepository
 */
public interface TransactionsRepository extends ReactiveMongoRepository<Transaction, String> {

    /**
     * Recupera todas las transacciones asociadas a un producto bancario.
     *
     * @param productId identificador del producto bancario
     * @return {@link Flux} que emite todas las transacciones del producto
     */
    Flux<Transaction> findByProductId(String productId);

    /**
     * Recupera todas las transacciones de un producto bancario ordenadas
     * por fecha de transacción de forma descendente (más recientes primero).
     *
     * @param productId identificador del producto bancario
     * @return {@link Flux} que emite las transacciones ordenadas por fecha descendente
     */
    Flux<Transaction> findByProductIdOrderByTransactionDateDesc(String productId);

    /**
     * Recupera las transacciones de un producto bancario filtradas por tipo
     * de operación.
     *
     * @param productId identificador del producto bancario
     * @param type      tipo de transacción a filtrar (DEPOSIT, WITHDRAWAL, etc.)
     * @return {@link Flux} que emite las transacciones del producto con el tipo indicado
     */
    Flux<Transaction> findByProductIdAndType(String productId, TransactionType type);

    /**
     * Recupera las transacciones de un producto bancario dentro de un rango de fechas.
     *
     * @param productId identificador del producto bancario
     * @param start     fecha y hora de inicio del rango (inclusive)
     * @param end       fecha y hora de fin del rango (inclusive)
     * @return {@link Flux} que emite las transacciones dentro del rango especificado
     */
    Flux<Transaction> findByProductIdAndTransactionDateBetween(
            String productId,
            LocalDateTime start,
            LocalDateTime end);

    /**
     * Cuenta el número de transacciones de un producto bancario dentro de un
     * rango de fechas.
     *
     * <p>Útil para validar límites de transacciones por período (ej. máximo de
     * movimientos mensuales para cuentas de ahorro).
     *
     * @param productId identificador del producto bancario
     * @param start     fecha y hora de inicio del rango (inclusive)
     * @param end       fecha y hora de fin del rango (inclusive)
     * @return {@link Mono} que emite el número de transacciones en el rango
     */
    Mono<Long> countByProductIdAndTransactionDateBetween(
            String productId,
            LocalDateTime start,
            LocalDateTime end);

    /**
     * Recupera todas las transacciones asociadas a un tipo de producto bancario.
     *
     * @param productType tipo de producto bancario (ACCOUNT, CREDIT_CARD, CREDIT)
     * @return {@link Flux} que emite todas las transacciones del tipo de producto indicado
     */
    Flux<Transaction> findByProductType(ProductType productType);
}
