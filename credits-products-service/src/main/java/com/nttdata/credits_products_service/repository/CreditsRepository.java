package com.nttdata.credits_products_service.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Repositorio reactivo para la gestión de créditos en MongoDB.
 *
 * <p>Extiende {@link ReactiveMongoRepository} para heredar las operaciones
 * CRUD básicas de forma no bloqueante. Define además métodos de consulta
 * personalizados derivados de convenciones de nomenclatura de Spring Data.
 *
 * <p>Todas las operaciones retornan tipos reactivos ({@link Mono} o {@link Flux})
 * para integrarse de forma natural con el flujo reactivo de la aplicación.
 *
 * @see Credit
 */
public interface CreditsRepository extends ReactiveMongoRepository<Credit, String> {

    /**
     * Busca todos los créditos asociados a un cliente por su ID.
     *
     * @param customerId identificador único del cliente
     * @return {@link Flux} que emite los créditos del cliente
     */
    Flux<Credit> findByCustomerId(String customerId);

    /**
     * Busca los créditos de un cliente filtrados por tipo de crédito.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de crédito a filtrar (PERSONAL o BUSINESS)
     * @return {@link Flux} que emite los créditos del cliente del tipo indicado
     */
    Flux<Credit> findByCustomerIdAndCreditType(String customerId, CreditType type);

    /**
     * Cuenta cuántos créditos de un tipo específico tiene un cliente.
     *
     * <p>Utilizado para validar restricciones de negocio, como el límite de
     * un crédito personal por cliente.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de crédito a contar
     * @return {@link Mono} que emite el número de créditos del tipo indicado
     */
    Mono<Long> countByCustomerIdAndCreditType(String customerId, CreditType type);

    /**
     * Verifica si un cliente ya tiene al menos un crédito del tipo especificado.
     *
     * @param customerId identificador único del cliente
     * @param type       tipo de crédito a verificar
     * @return {@link Mono} que emite {@code true} si existe, {@code false} si no
     */
    Mono<Boolean> existsByCustomerIdAndCreditType(String customerId, CreditType type);

    /**
     * Busca todos los créditos que se encuentren en el estado especificado.
     *
     * @param creditStatus estado del crédito a filtrar (ACTIVE o INACTIVE)
     * @return {@link Flux} que emite los créditos con el estado indicado
     */
    Flux<Credit> findByCreditStatus(CreditStatus creditStatus);

    /**
     * Busca los créditos de un cliente filtrados por estado.
     *
     * @param customerId   identificador único del cliente
     * @param creditStatus estado del crédito a filtrar
     * @return {@link Flux} que emite los créditos del cliente con el estado indicado
     */
    Flux<Credit> findByCustomerIdAndCreditStatus(String customerId, CreditStatus creditStatus);

    /**
     * Busca los créditos de un cliente filtrados simultáneamente por tipo y estado.
     *
     * @param customerId   identificador único del cliente
     * @param type         tipo de crédito a filtrar
     * @param creditStatus estado del crédito a filtrar
     * @return {@link Flux} que emite los créditos que cumplen todas las condiciones
     */
    Flux<Credit> findByCustomerIdAndCreditTypeAndCreditStatus(
            String customerId,
            CreditType type,
            CreditStatus creditStatus);
}
