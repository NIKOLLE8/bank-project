package com.nttdata.credits_products_service.service;

import java.math.BigDecimal;

import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Interfaz de servicio que define el contrato de operaciones de negocio
 * para la gestión de productos de crédito bancario.
 *
 * <p>Todas las operaciones son reactivas y retornan tipos {@link Mono}
 * o {@link Flux} del proyecto Reactor, permitiendo el procesamiento
 * no bloqueante de forma nativa.
 *
 * <p>La implementación de esta interfaz se encuentra en
 * {@code CreditsProductsServiceImpl}.
 *
 * @see Credit
 */
public interface CreditsProductsService {

    /**
     * Crea un nuevo producto de crédito aplicando validaciones de negocio
     * según el tipo de cliente.
     *
     * <p>Valida que los datos del crédito sean correctos y que el cliente no
     * exceda los límites permitidos (ej. un cliente personal solo puede tener
     * un crédito personal). Calcula automáticamente la cuota mensual.
     *
     * @param credit       datos del crédito a crear
     * @param customerType tipo de cliente ({@code "PERSONAL"} o {@code "BUSINESS"})
     * @return {@link Mono} que emite el crédito creado y persistido
     */
    Mono<Credit> createCredit(Credit credit, String customerType);

    /**
     * Recupera todos los créditos registrados en el sistema.
     *
     * @return {@link Flux} que emite todos los créditos existentes
     */
    Flux<Credit> findAllCredits();

    /**
     * Recupera todos los créditos filtrados por estado.
     *
     * @param status estado del crédito ({@code ACTIVE} o {@code INACTIVE})
     * @return {@link Flux} que emite los créditos con el estado indicado
     */
    Flux<Credit> findCreditsByStatus(CreditStatus status);

    /**
     * Busca un crédito por su identificador único.
     *
     * @param id identificador único del crédito en MongoDB
     * @return {@link Mono} que emite el crédito encontrado,
     *         o error 404 si no existe
     */
    Mono<Credit> findCreditById(String id);

    /**
     * Recupera todos los créditos asociados a un cliente.
     *
     * @param customerId identificador único del cliente
     * @return {@link Flux} que emite los créditos del cliente
     */
    Flux<Credit> findCreditsByCustomerId(String customerId);

    /**
     * Recupera los créditos de un cliente filtrados por estado.
     *
     * @param customerId identificador único del cliente
     * @param status     estado del crédito a filtrar
     * @return {@link Flux} que emite los créditos del cliente con el estado indicado
     */
    Flux<Credit> findCreditsByCustomerIdAndStatus(String customerId, CreditStatus status);

    /**
     * Recupera los créditos de un cliente filtrados por tipo de crédito.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de crédito a filtrar (PERSONAL o BUSINESS)
     * @return {@link Flux} que emite los créditos del cliente del tipo indicado
     */
    Flux<Credit> findCreditsByCustomerIdAndType(String customerId, CreditType type);

    /**
     * Actualiza los parámetros de un crédito existente (tasa de interés y cuotas),
     * recalculando la cuota mensual automáticamente.
     *
     * @param id     identificador único del crédito a actualizar
     * @param credit objeto con los datos a actualizar
     * @return {@link Mono} que emite el crédito actualizado,
     *         o error 404 si no existe
     */
    Mono<Credit> updateCredit(String id, Credit credit);

    /**
     * Realiza un soft delete del crédito, cambiando su estado a {@code INACTIVE}.
     *
     * <p>Solo se permite eliminar créditos con saldo cero (completamente pagados).
     *
     * @param id identificador único del crédito a desactivar
     * @return {@link Mono} vacío que completa cuando la operación finaliza,
     *         o error 404 si no existe
     */
    Mono<Void> deleteCredit(String id);

    /**
     * Registra un pago sobre un crédito activo, actualiza el saldo y el total
     * pagado, y reporta la transacción al {@code transactions-service}.
     *
     * @param id          identificador único del crédito
     * @param amount      monto del pago a aplicar
     * @param description concepto o descripción del pago
     * @return {@link Mono} que emite el crédito con el saldo actualizado,
     *         o error 404 si no existe
     */
    Mono<Credit> payment(String id, BigDecimal amount, String description);
}
