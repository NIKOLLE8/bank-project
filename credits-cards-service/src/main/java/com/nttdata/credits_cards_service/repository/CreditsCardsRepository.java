package com.nttdata.credits_cards_service.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;
import com.nttdata.credits_cards_service.model.CreditCardType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Repositorio reactivo para la gestión de tarjetas de crédito en MongoDB.
 *
 * <p>Extiende {@link ReactiveMongoRepository} para heredar las operaciones
 * CRUD básicas de forma no bloqueante. Define además métodos de consulta
 * personalizados derivados de convenciones de nomenclatura de Spring Data.
 *
 * <p>Todas las operaciones retornan tipos reactivos ({@link Mono} o {@link Flux}).
 *
 * @see CreditCard
 */
public interface CreditsCardsRepository extends ReactiveMongoRepository<CreditCard, String> {

    /**
     * Recupera todas las tarjetas de crédito de un cliente.
     *
     * @param customerId identificador único del cliente
     * @return {@link Flux} que emite las tarjetas del cliente
     */
    Flux<CreditCard> findByCustomerId(String customerId);

    /**
     * Recupera las tarjetas de crédito de un cliente filtradas por tipo.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de tarjeta (PERSONAL o BUSINESS)
     * @return {@link Flux} que emite las tarjetas del tipo indicado
     */
    Flux<CreditCard> findByCustomerIdAndCardType(String customerId, CreditCardType type);

    /**
     * Recupera las tarjetas de crédito de un cliente filtradas por estado.
     *
     * @param customerId identificador único del cliente
     * @param status     estado de la tarjeta (ACTIVE, INACTIVE, BLOCKED)
     * @return {@link Flux} que emite las tarjetas del cliente con el estado indicado
     */
    Flux<CreditCard> findByCustomerIdAndStatus(String customerId, CreditCardStatus status);

    /**
     * Recupera todas las tarjetas de crédito con el estado especificado.
     *
     * @param status estado de la tarjeta a filtrar
     * @return {@link Flux} que emite las tarjetas con el estado indicado
     */
    Flux<CreditCard> findByStatus(CreditCardStatus status);

    /**
     * Verifica si existe al menos una tarjeta de crédito para un cliente.
     *
     * @param customerId identificador único del cliente
     * @return {@link Mono} que emite {@code true} si existe, {@code false} si no
     */
    Mono<Boolean> existsByCustomerId(String customerId);

    /**
     * Verifica si existe una tarjeta de crédito con el número de tarjeta indicado.
     *
     * <p>Útil para evitar duplicados al crear nuevas tarjetas.
     *
     * @param cardNumber número de tarjeta (16 dígitos) a verificar
     * @return {@link Mono} que emite {@code true} si ya existe, {@code false} si no
     */
    Mono<Boolean> existsByCardNumber(String cardNumber);

    /**
     * Verifica si un cliente tiene una tarjeta de crédito del tipo especificado.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de tarjeta a verificar
     * @return {@link Mono} que emite {@code true} si existe, {@code false} si no
     */
    Mono<Boolean> existsByCustomerIdAndCardType(String customerId, CreditCardType type);
}
