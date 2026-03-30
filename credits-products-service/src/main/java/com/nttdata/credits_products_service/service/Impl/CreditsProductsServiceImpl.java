package com.nttdata.credits_products_service.service.Impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.nttdata.credits_products_service.client.CustomerClient;
import com.nttdata.credits_products_service.client.TransactionClient;
import com.nttdata.credits_products_service.exception.ResourceNotFoundException;
import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;
import com.nttdata.credits_products_service.model.ProductType;
import com.nttdata.credits_products_service.model.TransactionType;
import com.nttdata.credits_products_service.repository.CreditsRepository;
import com.nttdata.credits_products_service.service.CreditsProductsService;
import com.nttdata.credits_products_service.validator.CreditValidator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Implementación reactiva del servicio de gestión de productos de crédito.
 *
 * <p>Contiene la lógica de negocio para crear, consultar, actualizar, eliminar
 * y registrar pagos en créditos bancarios. Integra:
 * <ul>
 *   <li>{@link CreditsRepository} para el acceso reactivo a MongoDB</li>
 *   <li>{@link CreditValidator} para validaciones síncronas de negocio</li>
 *   <li>{@link TransactionClient} para registrar pagos en el
 *       {@code transactions-service}</li>
 *   <li>{@link CustomerClient} para consultar el tipo de cliente en el
 *       {@code customers-service}</li>
 * </ul>
 *
 * <p>La eliminación es un soft delete: cambia el estado a {@code INACTIVE}
 * sin borrar el documento de la base de datos.
 *
 * @see CreditsProductsService
 * @see CreditsRepository
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CreditsProductsServiceImpl implements CreditsProductsService {

    /** Repositorio reactivo para acceder a la colección {@code credits}. */
    private final CreditsRepository creditsRepository;

    /** Cliente HTTP para registrar transacciones en el {@code transactions-service}. */
    private final TransactionClient transactionClient;

    /** Cliente HTTP para consultar el tipo de cliente en el {@code customers-service}. */
    private final CustomerClient customerClient;

    /** Validador de reglas de negocio para los créditos. */
    private final CreditValidator validator;

    /**
     * {@inheritDoc}
     *
     * <p>Flujo de creación:
     * <ol>
     *   <li>Validación síncrona de datos del crédito</li>
     *   <li>Verificación reactiva de crédito duplicado</li>
     *   <li>Validación de reglas del cliente (ej. límite de crédito personal)</li>
     *   <li>Cálculo de cuota mensual con amortización francesa</li>
     *   <li>Asignación de estado {@code ACTIVE} y fecha de creación</li>
     *   <li>Persistencia en MongoDB</li>
     * </ol>
     */
    @Override
    public Mono<Credit> createCredit(Credit credit, String customerType) {

        log.info("Creating credit type {} for customer {}",
                credit.getCreditType(), credit.getCustomerId());

        validator.validateCreate(credit);

        return creditsRepository
                .existsByCustomerIdAndCreditType(credit.getCustomerId(), credit.getCreditType())
                .flatMap(exists -> {
                    validator.validateCustomerRules(exists, customerType, credit.getCreditType());

                    // Calcula la cuota mensual con la fórmula de amortización francesa
                    BigDecimal monthly = calculateMonthlyPayment(
                            credit.getCreditAmount(),
                            credit.getInterestRate(),
                            credit.getNumberOfInstallments());

                    credit.setMonthlyPayment(monthly);
                    credit.setCreditBalance(credit.getCreditAmount());
                    credit.setTotalPaid(BigDecimal.ZERO);
                    credit.setCreditStatus(CreditStatus.ACTIVE);
                    credit.setCreatedCP(LocalDateTime.now());

                    return creditsRepository.save(credit);
                });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Credit> findAllCredits() {
        log.info("Finding all credits");
        return creditsRepository.findAll();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Credit> findCreditsByStatus(CreditStatus status) {
        log.info("Finding credits by status: {}", status);
        return creditsRepository.findByCreditStatus(status);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Usa {@code switchIfEmpty} para propagar un error 404 si el crédito
     * no existe en la base de datos.
     */
    @Override
    public Mono<Credit> findCreditById(String id) {
        log.info("Finding credit with id: {}", id);
        return creditsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit not found with id: " + id)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Credit> findCreditsByCustomerId(String customerId) {
        log.info("Finding credits for customer with id: {}", customerId);
        return creditsRepository.findByCustomerId(customerId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Credit> findCreditsByCustomerIdAndStatus(String customerId, CreditStatus status) {
        log.info("Finding credits for customer with id: {} and status: {}", customerId, status);
        return creditsRepository.findByCustomerIdAndCreditStatus(customerId, status);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Credit> findCreditsByCustomerIdAndType(String customerId, CreditType type) {
        log.info("Finding credits for customer with id: {} and type: {}", customerId, type);
        return creditsRepository.findByCustomerIdAndCreditType(customerId, type);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Actualiza tasa de interés y número de cuotas si se proporcionan,
     * luego recalcula la cuota mensual y persiste los cambios.
     */
    @Override
    public Mono<Credit> updateCredit(String id, Credit credit) {
        log.info("Updating credit with id: {}", id);

        return creditsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit not found with id: " + id)))
                .flatMap(currentCredit -> {

                    validator.validateUpdate(currentCredit, credit);

                    if (credit.getInterestRate() != null) {
                        currentCredit.setInterestRate(credit.getInterestRate());
                    }
                    if (credit.getNumberOfInstallments() >= 0) {
                        currentCredit.setNumberOfInstallments(credit.getNumberOfInstallments());
                    }

                    // Recalcula cuota mensual con los nuevos parámetros
                    currentCredit.setMonthlyPayment(
                            calculateMonthlyPayment(
                                    currentCredit.getCreditAmount(),
                                    currentCredit.getInterestRate(),
                                    currentCredit.getNumberOfInstallments()));

                    currentCredit.setUpdatedCP(LocalDateTime.now());

                    return creditsRepository.save(currentCredit);
                });
    }

    /**
     * {@inheritDoc}
     *
     * <p>Implementa un soft delete: cambia el estado a {@code INACTIVE} y
     * registra la fecha de desactivación. El documento no se elimina físicamente.
     */
    @Override
    public Mono<Void> deleteCredit(String id) {
        log.info("Deleting credit with id: {}", id);

        return creditsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit not found with id: " + id)))
                .flatMap(currentCredit -> {
                    validator.validateDelete(currentCredit);
                    currentCredit.setCreditStatus(CreditStatus.INACTIVE);
                    currentCredit.setDeactivatedCP(LocalDateTime.now());
                    return creditsRepository.save(currentCredit);
                })
                .then();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Flujo de pago:
     * <ol>
     *   <li>Búsqueda del crédito; error 404 si no existe</li>
     *   <li>Validación del pago (monto, estado activo, no excede saldo)</li>
     *   <li>Actualización del saldo y total pagado</li>
     *   <li>Persistencia del crédito actualizado</li>
     *   <li>Registro de la transacción en el {@code transactions-service}</li>
     * </ol>
     */
    @Override
    public Mono<Credit> payment(String id, BigDecimal amount, String description) {
        log.info("Payment of {} on credit {}", amount, id);

        return creditsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Credit not found with id: " + id)))
                .flatMap(currentCredit -> {
                    validator.validatePayment(currentCredit, amount);

                    BigDecimal previousBalance = currentCredit.getCreditBalance();

                    // Actualiza saldo pendiente y total pagado
                    currentCredit.setCreditBalance(currentCredit.getCreditBalance().subtract(amount));
                    currentCredit.setTotalPaid(currentCredit.getTotalPaid().add(amount));
                    currentCredit.setUpdatedCP(LocalDateTime.now());

                    return creditsRepository.save(currentCredit)
                            // Registra la transacción en el transactions-service após guardar
                            .flatMap(savedCredit -> transactionClient.register(
                                    id,
                                    ProductType.CREDIT,
                                    TransactionType.CREDIT_PAYMENT,
                                    amount,
                                    previousBalance,
                                    savedCredit.getCreditBalance(),
                                    description).thenReturn(savedCredit));
                });
    }

    /**
     * Calcula la cuota mensual usando la fórmula de amortización francesa.
     *
     * <p>Fórmula: {@code M = P * r * (1+r)^n / ((1+r)^n - 1)}
     * <br>donde {@code P} es el monto del crédito, {@code r} la tasa mensual
     * y {@code n} el número de cuotas.
     *
     * <p>Si el número de cuotas es cero, retorna el monto completo como cuota.
     *
     * @param amount       monto total del crédito
     * @param monthlyRate  tasa de interés mensual (ej. {@code 0.05} para 5%)
     * @param installments número de cuotas mensuales
     * @return cuota mensual redondeada a 2 decimales con {@code HALF_UP}
     */
    private BigDecimal calculateMonthlyPayment(BigDecimal amount, BigDecimal monthlyRate, int installments) {
        if (installments == 0) {
            return amount;
        }

        BigDecimal factor = (monthlyRate.add(BigDecimal.ONE)).pow(installments);
        BigDecimal numerator = amount.multiply(monthlyRate).multiply(factor);
        BigDecimal denominator = factor.subtract(BigDecimal.ONE);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }
}
