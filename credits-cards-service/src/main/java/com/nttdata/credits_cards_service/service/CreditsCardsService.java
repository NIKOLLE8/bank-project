package com.nttdata.credits_cards_service.service;

import java.math.BigDecimal;

import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;
import com.nttdata.credits_cards_service.model.CreditCardType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Interfaz de servicio que define el contrato de operaciones de negocio
 * para la gestión de tarjetas de crédito bancarias.
 *
 * <p>Todas las operaciones son reactivas, retornando tipos {@link Mono} o
 * {@link Flux} del proyecto Reactor para procesamiento no bloqueante.
 *
 * <p>La implementación se encuentra en {@code CreditsCardsServiceImpl}.
 *
 * @see CreditCard
 */
public interface CreditsCardsService {

    /**
     * Crea una nueva tarjeta de crédito para un cliente.
     *
     * <p>Inicializa los campos calculados: crédito disponible igual al límite,
     * saldo actual en cero y estado {@code ACTIVE}.
     *
     * @param creditCard   datos de la tarjeta a crear
     * @param customerType tipo de cliente ({@code "PERSONAL"} o {@code "BUSINESS"})
     * @return {@link Mono} que emite la tarjeta creada y persistida
     */
    Mono<CreditCard> createCreditCard(CreditCard creditCard, String customerType);

    /**
     * Recupera todas las tarjetas de crédito registradas en el sistema.
     *
     * @return {@link Flux} que emite todas las tarjetas existentes
     */
    Flux<CreditCard> findAllCreditCards();

    /**
     * Busca una tarjeta de crédito por su identificador único.
     *
     * @param id identificador único de la tarjeta
     * @return {@link Mono} que emite la tarjeta encontrada,
     *         o error 404 si no existe
     */
    Mono<CreditCard> findCreditCardById(String id);

    /**
     * Recupera todas las tarjetas de crédito de un cliente.
     *
     * @param customerId identificador único del cliente
     * @return {@link Flux} que emite las tarjetas del cliente
     */
    Flux<CreditCard> findCreditCardsByCustomerId(String customerId);

    /**
     * Recupera las tarjetas de crédito de un cliente filtradas por tipo.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de tarjeta (PERSONAL o BUSINESS)
     * @return {@link Flux} que emite las tarjetas del cliente del tipo indicado
     */
    Flux<CreditCard> findCreditCardsByCustomerIdAndCardType(String customerId, CreditCardType type);

    /**
     * Recupera todas las tarjetas de crédito con el estado especificado.
     *
     * @param status estado a filtrar (ACTIVE, INACTIVE, BLOCKED)
     * @return {@link Flux} que emite las tarjetas con el estado indicado
     */
    Flux<CreditCard> findCreditCardsByStatus(CreditCardStatus status);

    /**
     * Recupera las tarjetas de crédito de un cliente filtradas por estado.
     *
     * @param customerId identificador único del cliente
     * @param status     estado de la tarjeta a filtrar
     * @return {@link Flux} que emite las tarjetas del cliente con el estado indicado
     */
    Flux<CreditCard> findCreditCardsByCustomerIdAndStatus(String customerId, CreditCardStatus status);

    /**
     * Actualiza el límite de crédito y/o el estado de una tarjeta existente.
     *
     * @param id         identificador único de la tarjeta a actualizar
     * @param creditCard datos con los cambios a aplicar
     * @return {@link Mono} que emite la tarjeta actualizada,
     *         o error 404 si no existe
     */
    Mono<CreditCard> updateCreditCard(String id, CreditCard creditCard);

    /**
     * Realiza un soft delete de la tarjeta, cambiando su estado a {@code INACTIVE}.
     *
     * <p>Solo se permite con saldo cero (sin deuda pendiente).
     *
     * @param id identificador único de la tarjeta a desactivar
     * @return {@link Mono} vacío que completa cuando finaliza la operación,
     *         o error 404 si no existe
     */
    Mono<Void> deleteCreditCard(String id);

    /**
     * Registra un cargo (consumo) sobre una tarjeta de crédito activa.
     *
     * <p>Incrementa el saldo actual, reduce el crédito disponible y reporta
     * la transacción al {@code transactions-service}.
     *
     * @param id          identificador único de la tarjeta
     * @param amount      monto del cargo
     * @param description descripción del consumo
     * @return {@link Mono} que emite la tarjeta con los saldos actualizados,
     *         o error si la tarjeta no existe o no permite cargos
     */
    Mono<CreditCard> charge(String id, BigDecimal amount, String description);

    /**
     * Registra un pago sobre una tarjeta de crédito.
     *
     * <p>Reduce el saldo actual, incrementa el crédito disponible y reporta
     * la transacción al {@code transactions-service}. Las tarjetas
     * {@code BLOCKED} pueden recibir pagos pero no nuevos cargos.
     *
     * @param id          identificador único de la tarjeta
     * @param amount      monto del pago
     * @param description descripción del pago
     * @return {@link Mono} que emite la tarjeta con los saldos actualizados,
     *         o error si la tarjeta no existe o está {@code INACTIVE}
     */
    Mono<CreditCard> payment(String id, BigDecimal amount, String description);
}
