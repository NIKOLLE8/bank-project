package com.nttdata.accounts_service.service;

import java.math.BigDecimal;

import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.model.AccountType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * AccountsService - Contrato de la capa de negocio del accounts-service.
 *
 * <p>Define todas las operaciones de negocio disponibles sobre las cuentas bancarias.
 * Su implementación ({@link com.nttdata.accounts_service.service.Impl.AccountsServiceImpl})
 * contiene la lógica de validaciones, reglas de negocio por tipo de cliente,
 * cálculo de comisiones y registro de transacciones.</p>
 *
 * <p>Todos los métodos retornan tipos reactivos ({@link Mono} / {@link Flux})
 * para integrarse con el stack WebFlux sin bloquear hilos.</p>
 */
public interface AccountsService {

    /**
     * Crea una nueva cuenta bancaria aplicando las reglas de negocio según el tipo de cliente.
     *
     * <p>Valida que el cliente exista, verifica límites de cuentas por tipo,
     * aplica restricciones por perfil (VIP/PYME) y comprueba si posee tarjeta de crédito
     * cuando el perfil lo requiere. Si todo es correcto, inicializa los detalles y persiste la cuenta.</p>
     *
     * @param account      Datos de la cuenta a crear (tipo, cliente, saldo inicial, detalles).
     * @param customerType Tipo de cliente como fallback si el servicio externo no lo retorna
     *                     ("PERSONAL" o "BUSINESS").
     * @return {@code Mono<Account>} con la cuenta creada y persisitida en MongoDB.
     */
    Mono<Account> createAccount(Account account, String customerType);

    /**
     * Obtiene todas las cuentas registradas en el sistema, sin filtros.
     *
     * @return {@code Flux<Account>} con todas las cuentas de la colección.
     */
    Flux<Account> findAllAccounts();

    /**
     * Obtiene todas las cuentas cuyo estado operativo coincide con el indicado.
     *
     * @param status Estado por el que filtrar (ACTIVE, INACTIVE, BLOCKED).
     * @return {@code Flux<Account>} con las cuentas en el estado indicado.
     */
    Flux<Account> findAccountsByStatus(AccountStatus status);

    /**
     * Busca y retorna una cuenta por su identificador único.
     *
     * @param id Identificador MongoDB de la cuenta.
     * @return {@code Mono<Account>} con la cuenta encontrada.
     * @throws com.nttdata.accounts_service.exception.ResourceNotFoundException si no existe.
     */
    Mono<Account> findAccountById(String id);

    /**
     * Obtiene todas las cuentas asociadas a un cliente.
     *
     * @param customerId ID del cliente cuyas cuentas se desean listar.
     * @return {@code Flux<Account>} con las cuentas del cliente (puede estar vacío).
     */
    Flux<Account> findAccountsByCustomerId(String customerId);

    /**
     * Obtiene las cuentas de un cliente filtradas por estado operativo.
     *
     * @param customerId ID del cliente.
     * @param status     Estado por el que filtrar (ACTIVE, INACTIVE, BLOCKED).
     * @return {@code Flux<Account>} con las cuentas del cliente en ese estado.
     */
    Flux<Account> findAccountsByCustomerIdAndStatus(String customerId, AccountStatus status);

    /**
     * Obtiene las cuentas de un cliente filtradas por tipo de cuenta.
     *
     * @param customerId ID del cliente.
     * @param type       Tipo de cuenta a filtrar (SAVINGS, CHECKING, FIXED_TERM).
     * @return {@code Flux<Account>} con las cuentas del cliente de ese tipo.
     */
    Flux<Account> findAccountsByCustomerIdAndType(String customerId, AccountType type);

    /**
     * Actualiza los datos modificables de una cuenta existente.
     *
     * <p>Solo permite cambiar el estado ({@code accountStatus}) y los detalles
     * ({@code accountDetails}). Aplica {@code AccountValidator.validateUpdate} para
     * asegurar que los cambios son coherentes antes de persistirlos.</p>
     *
     * @param id      ID de la cuenta a actualizar.
     * @param account Objeto con los nuevos valores a aplicar.
     * @return {@code Mono<Account>} con la cuenta actualizada.
     * @throws com.nttdata.accounts_service.exception.ResourceNotFoundException si no existe.
     */
    Mono<Account> updateAccount(String id, Account account);

    /**
     * Desactiva lógicamente una cuenta (no la elimina físicamente).
     *
     * <p>Cambia el estado a INACTIVE, registra la fecha de desactivación
     * y valida previamente que no tenga saldo pendiente ({@code AccountValidator.validateDelete}).</p>
     *
     * @param id ID de la cuenta a desactivar.
     * @return {@code Mono<Void>} que completa cuando la cuenta es desactivada.
     * @throws com.nttdata.accounts_service.exception.ResourceNotFoundException si no existe.
     */
    Mono<Void> deleteAccount(String id);

    /**
     * Realiza un depósito en la cuenta, aplicando comisiones si corresponde.
     *
     * <p>Flujo: valida cuenta → valida monto → calcula comisión → actualiza saldo
     * → persiste → registra transacción en el transactions-service.</p>
     *
     * @param id            ID de la cuenta destino.
     * @param amountDeposit Monto a depositar (debe ser mayor que cero).
     * @param description   Descripción opcional del depósito para el historial.
     * @return {@code Mono<Account>} con la cuenta actualizada tras el depósito.
     * @throws com.nttdata.accounts_service.exception.BusinessRuleException si la cuenta
     *         no está activa, el monto es inválido o no cubre la comisión.
     */
    Mono<Account> deposit(String id, BigDecimal amountDeposit, String description);

    /**
     * Realiza un retiro de la cuenta, validando saldo y aplicando comisiones si corresponde.
     *
     * <p>Flujo: valida cuenta → valida monto → calcula comisión → verifica saldo suficiente
     * → actualiza saldo → persiste → registra transacción en el transactions-service.</p>
     *
     * @param id               ID de la cuenta origen.
     * @param amountWithdrawal Monto a retirar (debe ser mayor que cero).
     * @param description      Descripción opcional del retiro para el historial.
     * @return {@code Mono<Account>} con la cuenta actualizada tras el retiro.
     * @throws com.nttdata.accounts_service.exception.BusinessRuleException si la cuenta
     *         no está activa, el monto es inválido o el saldo es insuficiente.
     */
    Mono<Account> withdrawal(String id, BigDecimal amountWithdrawal, String description);

    /**
     * Realiza una transferencia entre dos cuentas, aplicando comisiones si corresponde.
     *
     * <p>Flujo: valida ambas cuentas → valida monto → calcula comisión → verifica saldo suficiente
     * → actualiza saldos → persiste → registra transacciones en el transactions-service.</p>
     *
     * @param sourceAccountId ID de la cuenta origen.
     * @param targetAccountId ID de la cuenta destino.
     * @param amount          Monto a transferir (debe ser mayor que cero).
     * @param description     Descripción opcional para el historial.
     * @return {@code Mono<Account>} con la cuenta origen actualizada tras la transferencia.
     * @throws com.nttdata.accounts_service.exception.BusinessRuleException si alguna cuenta
     *         no está activa, el monto es inválido o el saldo es insuficiente.
     */
    Mono<Account> transfer(String sourceAccountId, String targetAccountId, BigDecimal amount, String description);

}
