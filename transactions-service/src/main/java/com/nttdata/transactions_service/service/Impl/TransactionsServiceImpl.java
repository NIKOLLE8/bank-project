package com.nttdata.transactions_service.service.Impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.nttdata.transactions_service.exception.ResourceNotFoundException;
import com.nttdata.transactions_service.model.ProductType;
import com.nttdata.transactions_service.model.Transaction;
import com.nttdata.transactions_service.model.TransactionType;
import com.nttdata.transactions_service.repository.TransactionsRepository;
import com.nttdata.transactions_service.service.TransactionsService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Implementación reactiva del servicio de gestión de transacciones bancarias.
 *
 * <p>Contiene la lógica de negocio para registrar y consultar transacciones
 * sobre productos bancarios, integrando el acceso a datos a través de
 * {@link TransactionsRepository}.
 *
 * <p>Cada transacción registrada incluye la fecha y hora automáticamente si
 * no se proporciona en la petición, garantizando la trazabilidad completa
 * de cada movimiento.
 *
 * @see TransactionsService
 * @see TransactionsRepository
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionsServiceImpl implements TransactionsService {

    /**
     * Repositorio reactivo para el acceso a la colección {@code transactions} en MongoDB.
     */
    private final TransactionsRepository transactionsRepository;

    /**
     * {@inheritDoc}
     *
     * <p>Si el campo {@code transactionDate} de la transacción es {@code null},
     * se asigna automáticamente {@link LocalDateTime#now()} antes de persistir.
     */
    @Override
    public Mono<Transaction> registerTransaction(Transaction transaction) {

        log.info("Registering transaction type {} for product {}",
                transaction.getType(), transaction.getProductId());

        // Si no se provee fecha, se asigna la fecha y hora actuales
        if (transaction.getTransactionDate() == null) {
            transaction.setTransactionDate(LocalDateTime.now());
        }

        // Persiste la transacción y registra en log al completar exitosamente
        return transactionsRepository.save(transaction)
                .doOnSuccess(newTransaction -> log.info(
                        "Transaction registered successfully with id: {}", newTransaction.getId()));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega directamente al repositorio sin aplicar filtros adicionales.
     */
    @Override
    public Flux<Transaction> findAllTransactions() {

        log.info("Finding all transactions");

        return transactionsRepository.findAll();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Usa {@code switchIfEmpty} para transformar un resultado vacío en un
     * error {@link ResourceNotFoundException} con el ID buscado.
     */
    @Override
    public Mono<Transaction> findTransactionById(String id) {

        log.info("Finding transaction by id: {}", id);

        // switchIfEmpty reemplaza el Mono vacío con un error 404
        return transactionsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Transaction not found with id: " + id)));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega al método del repositorio que incluye ordenamiento por fecha
     * descendente ({@code OrderByTransactionDateDesc}).
     */
    @Override
    public Flux<Transaction> findByProductIdOrderByDate(String productId) {

        log.info("Finding transactions for product with id: {}", productId);

        return transactionsRepository.findByProductIdOrderByTransactionDateDesc(productId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Transaction> findByProductIdAndType(String productId, TransactionType type) {

        log.info("Finding transactions for product with id: {} and type: {}", productId, type);

        return transactionsRepository.findByProductIdAndType(productId, type);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Transaction> findByProductType(ProductType productType) {

        log.info("Finding transactions for product type: {}", productType);

        return transactionsRepository.findByProductType(productType);
    }
}
