package com.nttdata.accounts_service.service.Impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.nttdata.accounts_service.client.CreditCardClient;
import com.nttdata.accounts_service.client.CustomerClient;
import com.nttdata.accounts_service.client.TransactionClient;
import com.nttdata.accounts_service.exception.BusinessRuleException;
import com.nttdata.accounts_service.exception.ResourceNotFoundException;
import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.model.AccountType;
import com.nttdata.accounts_service.model.CheckingAccountDetails;
import com.nttdata.accounts_service.model.FixedTermAccountDetails;
import com.nttdata.accounts_service.model.ProductType;
import com.nttdata.accounts_service.model.SavingsAccountDetails;
import com.nttdata.accounts_service.model.TransactionType;
import com.nttdata.accounts_service.repository.AccountsRepository;
import com.nttdata.accounts_service.service.AccountsService;
import com.nttdata.accounts_service.validator.AccountValidator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * AccountsServiceImpl - Implementación de la lógica de negocio del
 * accounts-service.
 *
 * <p>
 * Orquesta las operaciones sobre cuentas bancarias coordinando:
 * </p>
 * <ul>
 * <li>Validaciones de reglas de negocio por tipo/perfil de cliente (PERSONAL,
 * BUSINESS, VIP, PYME).</li>
 * <li>Cálculo y aplicación de comisiones por movimiento según el tipo de
 * cuenta.</li>
 * <li>Comunicación con microservicios externos (customers, credit-cards,
 * transactions).</li>
 * <li>Persistencia reactiva en MongoDB mediante
 * {@link AccountsRepository}.</li>
 * </ul>
 *
 * <p>
 * Todos los métodos públicos retornan tipos reactivos
 * ({@link Mono}/{@link Flux})
 * garantizando la naturaleza no bloqueante del stack WebFlux.
 * </p>
 */

// @Service: Marca esta clase como bean de la capa de servicio de Spring.
// Es detectada automáticamente por el component scan y registrada en el
// contexto de la aplicación.
@Service

// @RequiredArgsConstructor: Lombok genera un constructor con todos los campos
// final.
// Spring usa ese constructor para inyectar las dependencias automáticamente
// (constructor injection).
@RequiredArgsConstructor

// @Slf4j: Lombok inyecta el logger estático 'log' (SLF4J) para registrar
// eventos de la aplicación.
@Slf4j
public class AccountsServiceImpl implements AccountsService {

    /** Acceso reactivo a la colección "accounts" en MongoDB. */
    private final AccountsRepository accountsRepository;

    /** Cliente para registrar transacciones en el transactions-service. */
    private final TransactionClient transactionClient;

    /** Cliente para obtener datos del cliente desde el customers-service. */
    private final CustomerClient customerClient;

    /** Validador de reglas estructurales sobre la cuenta (update, delete). */
    private final AccountValidator accountValidator;

    /**
     * Cliente para verificar si un cliente posee tarjeta de crédito
     * (credit-cards-service).
     */
    private final CreditCardClient creditCardClient;

    // =========================================================================
    // CREACIÓN DE CUENTAS
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Obtiene el cliente del customers-service para determinar su tipo
     * real.</li>
     * <li>Consulta si tiene tarjeta de crédito (requerida para perfiles
     * VIP/PYME).</li>
     * <li>Ejecuta {@code validateAccountCreation} con todas las reglas de
     * negocio.</li>
     * <li>Si las validaciones pasan (señal vacía = Mono.empty), inicializa y
     * persiste la cuenta.</li>
     * </ol>
     */
    @Override
    public Mono<Account> createAccount(Account account, String customerType) {

        log.info("Creating account type {} for customer {}", account.getAccountType(), account.getCustomerId());

        return customerClient.getCustomer(account.getCustomerId())
                .flatMap(customer -> {
                    // Usa el tipo real del cliente si el servicio lo retorna;
                    // de lo contrario usa el parámetro recibido como fallback.
                    String effectiveCustomerType = customer.getType() != null
                            ? customer.getType()
                            : customerType;

                    // flatMap anidado: encadena la verificación de tarjeta de crédito
                    // antes de pasar a las validaciones de negocio.
                    return creditCardClient.hasCreditCard(account.getCustomerId())
                            .flatMap(hasCreditCard -> validateAccountCreation(
                                    account,
                                    effectiveCustomerType,
                                    customer.getProfile(),
                                    hasCreditCard));
                })
                // .then(Mono.defer(...)): Espera a que las validaciones completen (Mono<Void>)
                // y luego ejecuta el bloque de persistencia.
                // Se usa defer() para que la inicialización ocurra en el momento de la
                // suscripción,
                // no al construir el pipeline.
                .then(Mono.defer(() -> {
                    account.setAccountStatus(AccountStatus.ACTIVE);
                    account.setCreatedAC(LocalDateTime.now());
                    initializeAccountDetails(account); // Inicializa counters de movimientos
                    return accountsRepository.save(account); // Persiste en MongoDB
                }))
                .doOnSuccess(saved -> log.info("Account created successfully with id: {}", saved.getId()));
    }

    // =========================================================================
    // CONSULTAS
    // =========================================================================

    /**
     * {@inheritDoc}
     * <p>
     * Delega directamente al repositorio sin transformaciones adicionales.
     * </p>
     */
    @Override
    public Flux<Account> findAllAccounts() {
        log.info("Finding all accounts");
        return accountsRepository.findAll();
    }

    /**
     * {@inheritDoc}
     * <p>
     * Delega al repositorio con filtro de estado.
     * </p>
     */
    @Override
    public Flux<Account> findAccountsByStatus(AccountStatus status) {
        log.info("Finding accounts by status: {}", status);
        return accountsRepository.findByAccountStatus(status);
    }

    /**
     * {@inheritDoc}
     * <p>
     * {@code switchIfEmpty} convierte un resultado vacío en un error semántico
     * (HTTP 404) en lugar de retornar un Mono vacío al controlador.
     * </p>
     */
    @Override
    public Mono<Account> findAccountById(String id) {
        log.info("Finding account with id: {}", id);

        return accountsRepository.findById(id)
                // Si MongoDB no encuentra el documento, emite ResourceNotFoundException
                // que el GlobalExceptionHandler convierte en HTTP 404.
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Account not found with id: " + id)));
    }

    /** {@inheritDoc} */
    @Override
    public Flux<Account> findAccountsByCustomerId(String customerId) {
        log.info("Finding accounts for customer with id: {}", customerId);
        return accountsRepository.findByCustomerId(customerId);
    }

    /** {@inheritDoc} */
    @Override
    public Flux<Account> findAccountsByCustomerIdAndStatus(String customerId, AccountStatus status) {
        log.info("Finding accounts for customer {} with status {}", customerId, status);
        return accountsRepository.findByCustomerIdAndAccountStatus(customerId, status);
    }

    /** {@inheritDoc} */
    @Override
    public Flux<Account> findAccountsByCustomerIdAndType(String customerId, AccountType type) {
        log.info("Finding accounts for customer {} and type {}", customerId, type);
        return accountsRepository.findByCustomerIdAndAccountType(customerId, type);
    }

    // =========================================================================
    // ACTUALIZACIÓN Y ELIMINACIÓN
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Busca la cuenta existente; lanza 404 si no existe.</li>
     * <li>Aplica {@code AccountValidator.validateUpdate} (reglas
     * estructurales).</li>
     * <li>Actualiza únicamente los campos permitidos: estado, detalles y
     * balance.</li>
     * <li>Registra la fecha de actualización y persiste.</li>
     * </ol>
     */
    @Override
    public Mono<Account> updateAccount(String id, Account account) {
        log.info("Updating account with id: {}", id);

        return accountsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Account not found with id: " + id)))
                .flatMap(currentAccount -> {
                    // Validaciones estructurales (e.g., no se puede cambiar el tipo de cuenta)
                    accountValidator.validateUpdate(currentAccount, account);

                    // Solo actualiza los campos que el cliente envió (null = no cambiar)
                    if (account.getAccountStatus() != null) {
                        currentAccount.setAccountStatus(account.getAccountStatus());
                    }

                    if (account.getAccountDetails() != null) {
                        currentAccount.setAccountDetails(account.getAccountDetails());
                    }

                    currentAccount.setAccountBalance(account.getAccountBalance());
                    currentAccount.setUpdatedAC(LocalDateTime.now());

                    return accountsRepository.save(currentAccount);
                })
                .doOnSuccess(updated -> log.info("Account updated successfully with id: {}", updated.getId()));
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * <strong>Eliminación lógica:</strong> No borra el documento de MongoDB.
     * Cambia el estado a INACTIVE y registra la fecha de desactivación,
     * manteniendo el historial de la cuenta en la base de datos.
     * </p>
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Busca y valida que la cuenta exista.</li>
     * <li>Aplica {@code AccountValidator.validateDelete} (e.g., saldo en
     * cero).</li>
     * <li>Marca como INACTIVE, registra timestamps y persiste.</li>
     * <li>{@code .then()} descarta el resultado y retorna {@code Mono<Void>}.</li>
     * </ol>
     */
    @Override
    public Mono<Void> deleteAccount(String id) {
        log.info("Deleting account with id: {}", id);

        return accountsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Account not found with id: " + id)))
                .flatMap(currentAccount -> {
                    // Valida que la cuenta pueda ser desactivada (e.g., saldo = 0)
                    accountValidator.validateDelete(currentAccount);

                    // Eliminación lógica: marca como INACTIVE sin borrar el documento
                    currentAccount.setAccountStatus(AccountStatus.INACTIVE);
                    currentAccount.setDeactivatedAC(LocalDateTime.now());
                    currentAccount.setUpdatedAC(LocalDateTime.now());

                    return accountsRepository.save(currentAccount);
                })
                .doOnSuccess(saved -> log.info("Account deleted successfully with id: {}", id))
                // .then(): Descarta el Account retornado por save() y emite Mono<Void>
                // para que el controlador pueda retornar HTTP 204 No Content.
                .then();
    }

    // =========================================================================
    // OPERACIONES FINANCIERAS
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Busca la cuenta; lanza 404 si no existe.</li>
     * <li>Valida que el monto sea positivo.</li>
     * <li>Calcula la comisión y el monto neto ({@code amountDeposit - fee}).</li>
     * <li>Valida que el monto neto cubra la comisión.</li>
     * <li>Suma el monto neto al saldo y persiste.</li>
     * <li>Registra la transacción DEPOSIT en el transactions-service.</li>
     * </ol>
     */
    @Override
    public Mono<Account> deposit(String id, BigDecimal amountDeposit, String description) {
        log.info("Deposit of {} on account {}", amountDeposit, id);

        return accountsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Account not found with id: " + id)))
                .flatMap(currentAccount -> {
                    // Valida que el monto no sea nulo ni negativo/cero
                    if (amountDeposit == null || amountDeposit.compareTo(BigDecimal.ZERO) <= 0) {
                        return Mono.error(new BusinessRuleException(
                                "Deposit amount must be greater than zero."));
                    }

                    // Aplica las reglas del tipo de cuenta: valida estado, límite de movimientos
                    // e incrementa el contador. Retorna la comisión aplicable.
                    BigDecimal fee = validateAndApplyMovementRules(currentAccount);

                    // El monto real acreditado = monto bruto - comisión
                    BigDecimal netAmount = amountDeposit.subtract(fee);

                    // Valida que el monto depositado alcance para cubrir la comisión
                    if (netAmount.compareTo(BigDecimal.ZERO) < 0) {
                        return Mono.error(new BusinessRuleException(
                                "Deposit amount is insufficient to cover transaction fee."));
                    }

                    // Guarda el saldo anterior para el registro histórico de la transacción
                    BigDecimal previousBalance = currentAccount.getAccountBalance();

                    currentAccount.setAccountBalance(currentAccount.getAccountBalance().add(netAmount));
                    currentAccount.setUpdatedAC(LocalDateTime.now());

                    return accountsRepository.save(currentAccount)
                            // flatMap: después de persistir, registra la transacción
                            // en el transactions-service de forma encadenada.
                            .flatMap(savedAccount -> transactionClient.register(
                                    id,
                                    ProductType.ACCOUNT,
                                    TransactionType.DEPOSIT,
                                    amountDeposit,
                                    previousBalance,
                                    savedAccount.getAccountBalance(),
                                    description
                    // .thenReturn(savedAccount): descarta el Mono<Void> del register
                    // y retorna el account actualizado para la respuesta HTTP.
                    ).thenReturn(savedAccount));
                })
                .doOnSuccess(account -> log.info("Deposit completed. New balance: {}", account.getAccountBalance()));
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Busca la cuenta; lanza 404 si no existe.</li>
     * <li>Valida que el monto sea positivo.</li>
     * <li>Calcula la comisión; el débito total es
     * {@code amountWithdrawal + fee}.</li>
     * <li>Verifica que el saldo sea suficiente para cubrir el débito total.</li>
     * <li>Resta el débito total del saldo y persiste.</li>
     * <li>Registra la transacción WITHDRAWAL en el transactions-service.</li>
     * </ol>
     */
    @Override
    public Mono<Account> withdrawal(String id, BigDecimal amountWithdrawal, String description) {
        log.info("Withdrawal of {} on account {}", amountWithdrawal, id);

        return accountsRepository.findById(id)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Account not found with id: " + id)))
                .flatMap(currentAccount -> {
                    // Valida que el monto no sea nulo ni negativo/cero
                    if (amountWithdrawal == null || amountWithdrawal.compareTo(BigDecimal.ZERO) <= 0) {
                        return Mono.error(new BusinessRuleException(
                                "Withdrawal amount must be greater than zero."));
                    }

                    // Aplica las reglas del tipo de cuenta e incrementa el contador de movimientos
                    BigDecimal fee = validateAndApplyMovementRules(currentAccount);

                    // El débito total a descontar del balance = monto solicitado + comisión
                    BigDecimal totalDebit = amountWithdrawal.add(fee);

                    // Valida que el saldo disponible sea mayor o igual al débito total
                    if (totalDebit.compareTo(currentAccount.getAccountBalance()) > 0) {
                        return Mono.error(new BusinessRuleException(
                                "Insufficient balance. Available: " + currentAccount.getAccountBalance()));
                    }

                    // Guarda el saldo anterior para el registro histórico
                    BigDecimal previousBalance = currentAccount.getAccountBalance();

                    currentAccount.setAccountBalance(currentAccount.getAccountBalance().subtract(totalDebit));
                    currentAccount.setUpdatedAC(LocalDateTime.now());

                    return accountsRepository.save(currentAccount)
                            .flatMap(savedAccount -> transactionClient.register(
                                    id,
                                    ProductType.ACCOUNT,
                                    TransactionType.WITHDRAWAL,
                                    amountWithdrawal,
                                    previousBalance,
                                    savedAccount.getAccountBalance(),
                                    description).thenReturn(savedAccount));
                })
                .doOnSuccess(account -> log.info("Withdrawal completed. New balance: {}", account.getAccountBalance()));
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Busca la cuenta origen; lanza 404 si no existe.</li>
     * <li>Busca la cuenta destino; lanza 404 si no existe.</li>
     * <li>Valida que el monto sea positivo.</li>
     * <li>Calcula la comisión; el débito total es
     * {@code amountWithdrawal + fee}.</li>
     * <li>Verifica que el saldo sea suficiente para cubrir el débito total.</li>
     * <li>Resta el débito total del saldo y persiste.</li>
     * <li>Registra la transacción WITHDRAWAL en el transactions-service.</li>
     * </ol>
     */
    @Override
    public Mono<Account> transfer(String sourceAccountId, String targetAccountId,
            BigDecimal amount, String description) {

        log.info("Transferring {} from account {} to account {}",
                amount, sourceAccountId, targetAccountId);

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Mono.error(new BusinessRuleException(
                    "Transfer amount must be greater than zero."));
        }

        if (sourceAccountId.equals(targetAccountId)) {
            return Mono.error(new BusinessRuleException(
                    "Source and target accounts cannot be the same."));
        }

        Mono<Account> sourceMono = accountsRepository.findById(sourceAccountId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException(
                        "Source account not found with id: " + sourceAccountId)));

        Mono<Account> targetMono = accountsRepository.findById(targetAccountId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException(
                        "Target account not found with id: " + targetAccountId)));

        return Mono.zip(sourceMono, targetMono)
                .flatMap(tuple -> {

                    Account source = tuple.getT1();
                    Account target = tuple.getT2();

                    validateTransfer(source, target, amount);

                    BigDecimal sourcePreviousBalance = source.getAccountBalance();
                    BigDecimal targetPreviousBalance = target.getAccountBalance();

                    BigDecimal sourceNewBalance = sourcePreviousBalance.subtract(amount);
                    BigDecimal targetNewBalance = targetPreviousBalance.add(amount);

                    source.setAccountBalance(sourceNewBalance);
                    source.setUpdatedAC(LocalDateTime.now());

                    target.setAccountBalance(targetNewBalance);
                    target.setUpdatedAC(LocalDateTime.now());

                    return accountsRepository.save(source)
                            .flatMap(savedSource -> accountsRepository.save(target)
                                    .flatMap(savedTarget -> registerTransferTransactions(
                                            savedSource,
                                            savedTarget,
                                            amount,
                                            sourcePreviousBalance,
                                            sourceNewBalance,
                                            targetPreviousBalance,
                                            targetNewBalance,
                                            description).thenReturn(savedSource)));
                });
    }

    // Registrar transacciones de transferencia
    private Mono<Void> registerTransferTransactions(
            Account source,
            Account target,
            BigDecimal amount,
            BigDecimal sourcePreviousBalance,
            BigDecimal sourceNewBalance,
            BigDecimal targetPreviousBalance,
            BigDecimal targetNewBalance,
            String description) {

        Mono<Void> sourceTx = transactionClient.register(
                source.getId(),
                ProductType.ACCOUNT,
                TransactionType.TRANSFER,
                amount,
                sourcePreviousBalance,
                sourceNewBalance,
                "Transfer sent to " + target.getAccountNumber() + " - " + description);

        Mono<Void> targetTx = transactionClient.register(
                target.getId(),
                ProductType.ACCOUNT,
                TransactionType.TRANSFER,
                amount,
                targetPreviousBalance,
                targetNewBalance,
                "Transfer received from " + source.getAccountNumber() + " - " + description);

        return Mono.when(sourceTx, targetTx);
    }

    // =========================================================================
    // MÉTODOS PRIVADOS DE VALIDACIÓN Y LÓGICA
    // =========================================================================

    /**
     * Valida las reglas de negocio para la creación de cuentas según el tipo de
     * cliente.
     *
     * <p>
     * Reglas por tipo:
     * </p>
     * <ul>
     * <li><strong>PERSONAL</strong>: máximo 1 cuenta de ahorro y 1 corriente.
     * Puede tenermúltiples FIXED_TERM.</li>
     * <li><strong>BUSINESS</strong>: no puede tener SAVINGS ni FIXED_TERM;
     * solo CHECKING, sin límite.</li>
     * </ul>
     * <p>
     * Tras verificar los límites, delega a {@link #validateProfileRules} para
     * aplicar restricciones adicionales por perfil (VIP/PYME).
     * </p>
     *
     * @param account         Cuenta a crear.
     * @param customerType    Tipo de cliente ("PERSONAL" o "BUSINESS").
     * @param customerProfile Perfil del cliente ("VIP", "PYME" u otro).
     * @param hasCreditCard   {@code true} si el cliente tiene tarjeta de crédito
     *                        activa.
     * @return {@code Mono<Void>} vacío si todas las validaciones pasan;
     *         {@code Mono.error} con {@link BusinessRuleException} si alguna falla.
     */
    private Mono<Void> validateAccountCreation(
            Account account,
            String customerType,
            String customerProfile,
            boolean hasCreditCard) {

        String customerId = account.getCustomerId();
        AccountType accountType = account.getAccountType();

        if ("PERSONAL".equals(customerType)) {
            if (accountType == AccountType.SAVINGS || accountType == AccountType.CHECKING) {
                // Verifica que el cliente no supere el límite de 1 cuenta por tipo
                return accountsRepository.countByCustomerIdAndAccountType(customerId, accountType)
                        .flatMap(numberOfAccounts -> {
                            if (numberOfAccounts >= 1) {
                                // Ya tiene una cuenta de ese tipo: regla de negocio violada
                                return Mono.error(new BusinessRuleException(
                                        "Personal customer already has a " + accountType + " account."));
                            }

                            // Límite no alcanzado: verifica reglas de perfil
                            return validateProfileRules(account, customerType, customerProfile, hasCreditCard);
                        });
            }

            // FIXED_TERM: sin límite para PERSONAL → solo valida perfil
            return validateProfileRules(account, customerType, customerProfile, hasCreditCard);
        }

        if ("BUSINESS".equals(customerType)) {
            if (accountType == AccountType.SAVINGS || accountType == AccountType.FIXED_TERM) {
                // Los clientes BUSINESS no pueden tener SAVINGS ni FIXED_TERM
                return Mono.error(new BusinessRuleException(
                        "Business customers cannot have " + accountType + " accounts."));
            }

            // CHECKING para BUSINESS: permitido, valida perfil
            return validateProfileRules(account, customerType, customerProfile, hasCreditCard);
        }

        return Mono.error(new BusinessRuleException("Unknown customer type."));
    }

    /**
     * Valida restricciones adicionales aplicables a los perfiles especiales VIP y
     * PYME.
     *
     * <p>
     * Reglas por perfil:
     * </p>
     * <ul>
     * <li><strong>VIP</strong> (solo PERSONAL): requiere tarjeta de crédito activa
     * y
     * debe crear una cuenta SAVINGS con {@code minimumDailyAverage}
     * configurado.</li>
     * <li><strong>PYME</strong> (solo BUSINESS): requiere tarjeta de crédito activa
     * y
     * debe crear una cuenta CHECKING; se aplica automáticamente
     * {@code maintenanceFee = 0}.</li>
     * </ul>
     *
     * @param account         Cuenta a crear.
     * @param customerType    Tipo de cliente del propietario.
     * @param customerProfile Perfil del cliente ("VIP", "PYME" u otro).
     * @param hasCreditCard   {@code true} si el cliente tiene tarjeta de crédito
     *                        activa.
     * @return {@code Mono<Void>} vacío si las reglas se cumplen; {@code Mono.error}
     *         si no.
     */
    private Mono<Void> validateProfileRules(
            Account account,
            String customerType,
            String customerProfile,
            boolean hasCreditCard) {

        if ("VIP".equals(customerProfile)) {
            // VIP solo aplica para clientes PERSONAL
            if (!"PERSONAL".equals(customerType)) {
                return Mono.error(new BusinessRuleException(
                        "VIP profile is only available for PERSONAL customers."));
            }

            // VIP solo puede abrir cuentas de ahorro
            if (account.getAccountType() != AccountType.SAVINGS) {
                return Mono.error(new BusinessRuleException(
                        "VIP customers can only create SAVINGS accounts."));
            }

            // VIP requiere tener tarjeta de crédito registrada
            if (!hasCreditCard) {
                return Mono.error(new BusinessRuleException(
                        "VIP profile requires a credit card."));
            }

            // VIP Savings debe tener un saldo mínimo diario configurado
            SavingsAccountDetails details = (SavingsAccountDetails) account.getAccountDetails();
            if (details.getMinimumDailyAverage() == null
                    || details.getMinimumDailyAverage().compareTo(BigDecimal.ZERO) <= 0) {
                return Mono.error(new BusinessRuleException(
                        "VIP savings account requires a minimum daily average."));
            }
        }

        if ("PYME".equals(customerProfile)) {
            // PYME solo aplica para clientes BUSINESS
            if (!"BUSINESS".equals(customerType)) {
                return Mono.error(new BusinessRuleException(
                        "PYME profile is only available for BUSINESS customers."));
            }

            // PYME solo puede abrir cuentas corrientes
            if (account.getAccountType() != AccountType.CHECKING) {
                return Mono.error(new BusinessRuleException(
                        "PYME customers can only create CHECKING accounts."));
            }

            // PYME requiere tener tarjeta de crédito registrada
            if (!hasCreditCard) {
                return Mono.error(new BusinessRuleException(
                        "PYME profile requires a credit card."));
            }

            // Beneficio PYME: sin comisión de mantenimiento, se fuerza a cero
            // automáticamente
            CheckingAccountDetails details = (CheckingAccountDetails) account.getAccountDetails();
            details.setMaintenanceFee(BigDecimal.ZERO);
        }

        // Perfil estándar (no VIP ni PYME) o validaciones superadas: no hay
        // restricciones adicionales
        return Mono.empty();
    }

    /**
     * Inicializa los contadores de movimientos de la cuenta recién creada.
     *
     * <p>
     * Garantiza que el campo {@code movements} empiece en 0 si no fue enviado
     * en el request, evitando un {@code NullPointerException} en las comparaciones
     * posteriores de {@link #validateAndApplyMovementRules}.
     * </p>
     *
     * @param account Cuenta a inicializar (modifica el objeto en memoria).
     */
    private void initializeAccountDetails(Account account) {
        switch (account.getAccountType()) {
            case SAVINGS:
                SavingsAccountDetails savings = (SavingsAccountDetails) account.getAccountDetails();
                if (savings.getMovements() == null) {
                    savings.setMovements(0);
                }
                break;

            case CHECKING:
                CheckingAccountDetails checking = (CheckingAccountDetails) account.getAccountDetails();
                if (checking.getMovements() == null) {
                    checking.setMovements(0);
                }
                break;

            case FIXED_TERM:
                FixedTermAccountDetails fixed = (FixedTermAccountDetails) account.getAccountDetails();
                if (fixed.getMovements() == null) {
                    fixed.setMovements(0);
                }
                break;

            default:
                break;
        }
    }

    /**
     * Valida las precondiciones de la cuenta para un movimiento financiero y
     * calcula la comisión.
     *
     * <p>
     * Aplica las siguientes verificaciones en orden:
     * </p>
     * <ol>
     * <li>La cuenta debe estar ACTIVE (INACTIVE siempre rechazada; BLOCKED permite
     * FIXED_TERM).</li>
     * <li>Según el tipo de cuenta, verifica sus restricciones específicas:</li>
     * <ul>
     * <li><strong>SAVINGS</strong>: no superar {@code maxMovements}; cobra comisión
     * si
     * supera {@code freeTransactions}.</li>
     * <li><strong>CHECKING</strong>: cobra comisión si supera
     * {@code freeTransactions}.</li>
     * <li><strong>FIXED_TERM</strong>: solo permite movimiento en el día
     * {@code dayMovement}
     * y una vez por mes (se reinicia el contador si es un mes nuevo).</li>
     * </ul>
     * <li>Incrementa el contador de movimientos del tipo de cuenta.</li>
     * </ol>
     *
     * <p>
     * <strong>Nota:</strong> Este método modifica el objeto {@code account}
     * directamente
     * (el contador y los campos del último movimiento). El objeto debe persistirse
     * después
     * para que los cambios queden en MongoDB.
     * </p>
     *
     * @param account Cuenta sobre la que se realizará el movimiento.
     * @return Comisión a aplicar ({@link BigDecimal}); {@code BigDecimal.ZERO} si
     *         no aplica.
     * @throws BusinessRuleException si la cuenta no está operativa o se incumple
     *                               alguna restricción.
     */
    private BigDecimal validateAndApplyMovementRules(Account account) {
        // Una cuenta INACTIVE nunca puede operar
        if (account.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new BusinessRuleException("Cannot perform transactions on an INACTIVE account.");
        }

        // BLOCKED solo bloquea SAVINGS y CHECKING; FIXED_TERM puede seguir operando
        if (account.getAccountStatus() == AccountStatus.BLOCKED
                && account.getAccountType() != AccountType.FIXED_TERM) {
            throw new BusinessRuleException("Cannot perform transactions on a BLOCKED account.");
        }

        switch (account.getAccountType()) {
            case SAVINGS:
                SavingsAccountDetails savings = (SavingsAccountDetails) account.getAccountDetails();

                // Verifica que no se supere el límite mensual de movimientos
                if (savings.getMovements() >= savings.getMaxMovements()) {
                    throw new BusinessRuleException(
                            "Monthly movement limit of " + savings.getMaxMovements() + " reached.");
                }

                // Si ya se superó el número de movimientos gratuitos, aplica la comisión
                // configurada
                BigDecimal savingsFee = savings.getMovements() >= savings.getFreeTransactions()
                        ? savings.getTransactionFee()
                        : BigDecimal.ZERO;

                // Incrementa el contador de movimientos del mes
                savings.setMovements(savings.getMovements() + 1);
                return savingsFee;

            case CHECKING:
                CheckingAccountDetails checking = (CheckingAccountDetails) account.getAccountDetails();

                // Sin límite máximo de movimientos; solo aplica comisión al superar los
                // gratuitos
                BigDecimal checkingFee = checking.getMovements() >= checking.getFreeTransactions()
                        ? checking.getTransactionFee()
                        : BigDecimal.ZERO;

                checking.setMovements(checking.getMovements() + 1);
                return checkingFee;

            case FIXED_TERM:
                FixedTermAccountDetails fixed = (FixedTermAccountDetails) account.getAccountDetails();

                LocalDate now = LocalDate.now();
                int today = now.getDayOfMonth();
                int currentMonth = now.getMonthValue();
                int currentYear = now.getYear();

                // El movimiento solo es válido en el día estipulado al crear la cuenta
                if (today != fixed.getDayMovement()) {
                    throw new BusinessRuleException(
                            "Fixed term account only allows movements on day "
                                    + fixed.getDayMovement() + " of the month.");
                }

                // Si es un mes/año diferente al del último movimiento, reinicia el contador.
                // Permite 1 movimiento por mes calendario.
                if (fixed.getLastMovementMonth() == null
                        || fixed.getLastMovementYear() == null
                        || fixed.getLastMovementMonth() != currentMonth
                        || fixed.getLastMovementYear() != currentYear) {
                    fixed.setMovements(0);
                }

                // Aplica comisión si se supera el número de movimientos gratuitos del mes
                BigDecimal fixedFee = fixed.getMovements() >= fixed.getFreeTransactions()
                        ? fixed.getTransactionFee()
                        : BigDecimal.ZERO;

                // Incrementa el contador y actualiza el período del último movimiento
                fixed.setMovements(fixed.getMovements() + 1);
                fixed.setLastMovementMonth(currentMonth);
                fixed.setLastMovementYear(currentYear);

                return fixedFee;

            default:
                return BigDecimal.ZERO;
        }
    }

    private void validateTransfer(Account source, Account target, BigDecimal amount) {

        if (source.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Source account must be ACTIVE.");
        }

        if (target.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Target account must be ACTIVE.");
        }

        if (source.getAccountType() == AccountType.FIXED_TERM) {
            throw new BusinessRuleException(
                    "Transfers are not allowed from FIXED_TERM accounts.");
        }

        if (target.getAccountType() == AccountType.FIXED_TERM) {
            throw new BusinessRuleException(
                    "Transfers are not allowed to FIXED_TERM accounts.");
        }

        if (source.getAccountBalance().compareTo(amount) < 0) {
            throw new BusinessRuleException(
                    "Insufficient balance in source account.");
        }
    }

}
