package com.nttdata.transactions_service.service;

import com.nttdata.transactions_service.model.ProductType;
import com.nttdata.transactions_service.model.Transaction;
import com.nttdata.transactions_service.model.TransactionType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Interfaz de servicio que define el contrato de operaciones de negocio
 * para la gestión de transacciones bancarias.
 *
 * <p>Todas las operaciones son reactivas y retornan tipos {@link Mono}
 * o {@link Flux} del proyecto Reactor, permitiendo el procesamiento
 * no bloqueante de forma nativa.
 *
 * <p>La implementación de esta interfaz se encuentra en
 * {@code TransactionsServiceImpl}.
 *
 * @see Transaction
 */
public interface TransactionsService {

    /**
     * Registra una nueva transacción en el sistema.
     *
     * <p>Si la transacción no incluye fecha, se asigna automáticamente
     * la fecha y hora actuales antes de la persistencia.
     *
     * @param transaction datos de la transacción a registrar
     * @return {@link Mono} que emite la transacción persistida con su ID asignado
     */
    Mono<Transaction> registerTransaction(Transaction transaction);

    /**
     * Recupera la lista completa de transacciones registradas en el sistema.
     *
     * @return {@link Flux} que emite todas las transacciones existentes
     */
    Flux<Transaction> findAllTransactions();

    /**
     * Busca una transacción por su identificador único de MongoDB.
     *
     * @param id identificador único de la transacción
     * @return {@link Mono} que emite la transacción encontrada,
     *         o error 404 si no existe
     */
    Mono<Transaction> findTransactionById(String id);

    /**
     * Recupera el historial de transacciones de un producto bancario,
     * ordenado por fecha descendente (más recientes primero).
     *
     * @param productId identificador del producto bancario
     * @return {@link Flux} que emite las transacciones del producto ordenadas por fecha
     */
    Flux<Transaction> findByProductIdOrderByDate(String productId);

    /**
     * Recupera las transacciones de un producto bancario filtradas por
     * tipo de operación.
     *
     * @param productId identificador del producto bancario
     * @param type      tipo de transacción a filtrar
     * @return {@link Flux} que emite las transacciones que coinciden con el
     *         producto y tipo especificados
     */
    Flux<Transaction> findByProductIdAndType(String productId, TransactionType type);

    /**
     * Recupera todas las transacciones asociadas a un tipo de producto bancario.
     *
     * @param productType tipo de producto bancario (ACCOUNT, CREDIT, CREDIT_CARD)
     * @return {@link Flux} que emite las transacciones del tipo de producto indicado
     */
    Flux<Transaction> findByProductType(ProductType productType);
    
}
