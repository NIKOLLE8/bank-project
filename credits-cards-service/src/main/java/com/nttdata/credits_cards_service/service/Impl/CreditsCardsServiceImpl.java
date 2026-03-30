package com.nttdata.credits_cards_service.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import com.nttdata.credits_cards_service.client.CustomerClient;
import com.nttdata.credits_cards_service.client.TransactionClient;
import com.nttdata.credits_cards_service.exception.BusinessRuleException;
import com.nttdata.credits_cards_service.exception.ResourceNotFoundException;
import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;
import com.nttdata.credits_cards_service.model.CreditCardType;
import com.nttdata.credits_cards_service.model.ProductType;
import com.nttdata.credits_cards_service.model.TransactionType;
import com.nttdata.credits_cards_service.repository.CreditsCardsRepository;
import com.nttdata.credits_cards_service.service.CreditsCardsService;
import com.nttdata.credits_cards_service.validator.CreditCardValidator;

/**
 * Implementación reactiva del servicio de gestión de tarjetas de crédito.
 *
 * <p>Contiene la lógica de negocio para crear, consultar, actualizar, eliminar
 * y registrar cargos/pagos sobre tarjetas de crédito. Integra:
 * <ul>
 *   <li>{@link CreditsCardsRepository} para el acceso reactivo a MongoDB</li>
 *   <li>{@link CreditCardValidator} para validaciones síncronas de negocio</li>
 *   <li>{@link TransactionClient} para reportar operaciones al
 *       {@code transactions-service}</li>
 *   <li>{@link CustomerClient} para consultar el tipo de cliente en el
 *       {@code customers-service}</li>
 * </ul>
 *
 * <p>La eliminación es un soft delete: cambia el estado a {@code INACTIVE}
 * sin borrar el documento.
 *
 * @see CreditsCardsService
 * @see CreditsCardsRepository
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CreditsCardsServiceImpl implements CreditsCardsService {

    /** Repositorio reactivo para la colección {@code credit_cards}. */
    private final CreditsCardsRepository creditsCardsRepository;

    /** Cliente HTTP para registrar transacciones en el {@code transactions-service}. */
    private final TransactionClient transactionClient;

    /** Cliente HTTP para consultar el tipo de cliente en el {@code customers-service}. */
    private final CustomerClient customerClient;

    /** Validador de reglas de negocio para las tarjetas de crédito. */
    private final CreditCardValidator creditCardValidator;

    /**
     * {@inheritDoc}
     *
     * <p>Inicializa: crédito disponible = límite, saldo actual = 0,
     * estado = {@code ACTIVE}, fecha de creación = ahora.
     */
    @Override
    public Mono<CreditCard> createCreditCard(CreditCard creditCard, String customerType) {

        log.info("Creating credit card for customer: {}", creditCard.getCustomerId());

        // Inicialización de campos calculados al momento de la creación
        creditCard.setAvailableCredit(creditCard.getCreditLimit());
        creditCard.setCurrentBalance(BigDecimal.ZERO);
        creditCard.setStatus(CreditCardStatus.ACTIVE);
        creditCard.setCreatedAt(LocalDateTime.now());

        return creditsCardsRepository.save(creditCard)
                .doOnSuccess(saved -> log.info(
                        "Credit card created successfully with id: {}", saved.getId()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<CreditCard> findAllCreditCards() {
        log.info("Finding all credit cards");
        return creditsCardsRepository.findAll();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Usa {@code switchIfEmpty} para propagar un error 404 si la tarjeta
     * no existe.
     */
    @Override
    public Mono<CreditCard> findCreditCardById(String id) {
        log.info("Finding credit card with id: {}", id);
        return creditsCardsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit card not found with id: " + id)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<CreditCard> findCreditCardsByCustomerId(String customerId) {
        log.info("Finding credit cards for customer: {}", customerId);
        return creditsCardsRepository.findByCustomerId(customerId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<CreditCard> findCreditCardsByCustomerIdAndCardType(String customerId, CreditCardType type) {
        log.info("Finding credit cards for customer: {} and type: {}", customerId, type);
        return creditsCardsRepository.findByCustomerIdAndCardType(customerId, type);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<CreditCard> findCreditCardsByStatus(CreditCardStatus status) {
        log.info("Finding credit cards by status: {}", status);
        return creditsCardsRepository.findByStatus(status);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<CreditCard> findCreditCardsByCustomerIdAndStatus(String customerId, CreditCardStatus status) {
        log.info("Finding credit cards for customer: {} with status: {}", customerId, status);
        return creditsCardsRepository.findByCustomerIdAndStatus(customerId, status);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Actualiza el límite de crédito (recalculando el crédito disponible)
     * y/o el estado de la tarjeta, aplicando validaciones antes de persistir.
     */
    @Override
    public Mono<CreditCard> updateCreditCard(String id, CreditCard creditCard) {

        log.info("Updating credit card with id: {}", id);

        return creditsCardsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit card not found with id: " + id)))
                .flatMap(currentCard -> {
                    creditCardValidator.validateUpdate(currentCard, creditCard);

                    // Actualiza el límite y recalcula el crédito disponible
                    if (creditCard.getCreditLimit() != null) {
                        currentCard.setCreditLimit(creditCard.getCreditLimit());
                        BigDecimal newAvailable = currentCard.getCreditLimit()
                                .subtract(currentCard.getCurrentBalance());
                        currentCard.setAvailableCredit(newAvailable);
                    }

                    // Actualiza el estado si se proporciona
                    if (creditCard.getStatus() != null) {
                        currentCard.setStatus(creditCard.getStatus());
                    }

                    currentCard.setUpdatedAt(LocalDateTime.now());

                    return creditsCardsRepository.save(currentCard);
                })
                .doOnSuccess(updated -> log.info(
                        "Credit card updated successfully with id: {}", updated.getId()));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Implementa soft delete: cambia el estado a {@code INACTIVE} y registra
     * la fecha de desactivación. El documento no se elimina físicamente.
     */
    @Override
    public Mono<Void> deleteCreditCard(String id) {

        log.info("Deleting credit card with id: {}", id);

        return creditsCardsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit card not found with id: " + id)))
                .flatMap(currentCard -> {
                    // Valida que no tenga deuda pendiente antes de desactivar
                    creditCardValidator.validateDelete(currentCard);
                    currentCard.setStatus(CreditCardStatus.INACTIVE);
                    currentCard.setDeactivatedCC(LocalDateTime.now());
                    currentCard.setUpdatedAt(LocalDateTime.now());
                    return creditsCardsRepository.save(currentCard);
                })
                .doOnSuccess(card -> log.info("Credit card deleted successfully with id: {}", id))
                .then();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Flujo de cargo:
     * <ol>
     *   <li>Verifica que la tarjeta exista</li>
     *   <li>Valida que no esté INACTIVE o BLOCKED</li>
     *   <li>Valida que el cargo no exceda el crédito disponible</li>
     *   <li>Actualiza saldo actual y crédito disponible</li>
     *   <li>Persiste y reporta la transacción ({@code CARD_CHARGE})</li>
     * </ol>
     */
    @Override
    public Mono<CreditCard> charge(String id, BigDecimal amount, String description) {

        log.info("Charge of {} on credit card {}", amount, id);

        return creditsCardsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit card not found with id: " + id)))
                .flatMap(currentCard -> {

                    if (currentCard.getStatus() == CreditCardStatus.INACTIVE) {
                        return Mono.error(new BusinessRuleException(
                                "Cannot charge an INACTIVE credit card."));
                    }
                    if (currentCard.getStatus() == CreditCardStatus.BLOCKED) {
                        return Mono.error(new BusinessRuleException(
                                "Cannot charge a BLOCKED credit card."));
                    }
                    if (amount.compareTo(currentCard.getAvailableCredit()) > 0) {
                        return Mono.error(new BusinessRuleException(
                                "Charge exceeds available credit: " + currentCard.getAvailableCredit()));
                    }

                    BigDecimal previousBalance = currentCard.getAvailableCredit();

                    // Incrementa deuda y reduce crédito disponible
                    currentCard.setCurrentBalance(currentCard.getCurrentBalance().add(amount));
                    currentCard.setAvailableCredit(currentCard.getAvailableCredit().subtract(amount));
                    currentCard.setUpdatedAt(LocalDateTime.now());

                    return creditsCardsRepository.save(currentCard)
                            // Reporta la transacción al transactions-service tras persistir
                            .flatMap(savedCard -> transactionClient.register(
                                    id,
                                    ProductType.CREDIT_CARD,
                                    TransactionType.CARD_CHARGE,
                                    amount,
                                    previousBalance,
                                    savedCard.getAvailableCredit(),
                                    description).thenReturn(savedCard));
                })
                .doOnSuccess(card -> log.info(
                        "Charge completed. Available credit: {}", card.getAvailableCredit()));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Flujo de pago:
     * <ol>
     *   <li>Verifica que la tarjeta exista</li>
     *   <li>Valida que no esté INACTIVE (BLOCKED sí permite pagos)</li>
     *   <li>Valida que el pago no exceda el saldo actual</li>
     *   <li>Reduce deuda e incrementa crédito disponible</li>
     *   <li>Persiste y reporta la transacción ({@code CARD_PAYMENT})</li>
     * </ol>
     */
    @Override
    public Mono<CreditCard> payment(String id, BigDecimal amount, String description) {

        log.info("Payment of {} on credit card {}", amount, id);

        return creditsCardsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit card not found with id: " + id)))
                .flatMap(currentCard -> {

                    // BLOCKED puede pagar, solo INACTIVE no puede
                    if (currentCard.getStatus() == CreditCardStatus.INACTIVE) {
                        return Mono.error(new BusinessRuleException(
                                "Cannot register a payment on an INACTIVE credit card."));
                    }
                    if (amount.compareTo(currentCard.getCurrentBalance()) > 0) {
                        return Mono.error(new BusinessRuleException(
                                "Payment exceeds current balance: " + currentCard.getCurrentBalance()));
                    }

                    BigDecimal previousBalance = currentCard.getAvailableCredit();

                    // Reduce deuda e incrementa crédito disponible
                    currentCard.setCurrentBalance(currentCard.getCurrentBalance().subtract(amount));
                    currentCard.setAvailableCredit(currentCard.getAvailableCredit().add(amount));
                    currentCard.setUpdatedAt(LocalDateTime.now());

                    return creditsCardsRepository.save(currentCard)
                            // Reporta la transacción al transactions-service tras persistir
                            .flatMap(savedCard -> transactionClient.register(
                                    id,
                                    ProductType.CREDIT_CARD,
                                    TransactionType.CARD_PAYMENT,
                                    amount,
                                    previousBalance,
                                    savedCard.getAvailableCredit(),
                                    description).thenReturn(savedCard));
                })
                .doOnSuccess(card -> log.info(
                        "Payment completed. Current balance: {}", card.getCurrentBalance()));
    }
}
