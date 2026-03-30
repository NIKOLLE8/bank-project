package com.nttdata.accounts_service.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.model.AccountType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * AccountsRepository - Repositorio reactivo para la colección "accounts" en MongoDB.
 *
 * <p>Extiende {@link ReactiveMongoRepository}, que provee automáticamente las operaciones
 * CRUD básicas de forma reactiva (no bloqueante): {@code save}, {@code findById},
 * {@code findAll}, {@code deleteById}, etc., sin necesidad de implementarlas manualmente.</p>
 *
 * <p>Los métodos adicionales declarados en esta interfaz usan la convención de nombres de
 * <strong>Spring Data Derived Queries</strong>: Spring genera la consulta MongoDB
 * automáticamente a partir del nombre del método, interpretando palabras clave como
 * {@code findBy}, {@code countBy}, {@code existsBy}, {@code And}, etc.</p>
 *
 * <p>Todos los métodos retornan tipos reactivos ({@link Flux} para colecciones,
 * {@link Mono} para valores únicos), compatibles con el stack WebFlux del servicio.</p>
 */
public interface AccountsRepository extends ReactiveMongoRepository<Account, String> {

    /**
     * Busca todas las cuentas pertenecientes a un cliente.
     *
     * <p>Equivale a la consulta: {@code db.accounts.find({ customerId: customerId })}.</p>
     * <p>Utilizada en el endpoint {@code GET /api/accounts/customer/{customerId}} para
     * listar todas las cuentas del cliente sin filtro de estado.</p>
     *
     * @param customerId ID del cliente propietario de las cuentas.
     * @return {@code Flux<Account>} con todas las cuentas del cliente (puede estar vacío).
     */
    Flux<Account> findByCustomerId(String customerId);

    /**
     * Busca todas las cuentas de un cliente filtradas por tipo de cuenta.
     *
     * <p>Equivale a: {@code db.accounts.find({ customerId: ..., accountType: ... })}.</p>
     * <p>Utilizada en validaciones de reglas de negocio, por ejemplo para verificar
     * cuántas cuentas SAVINGS tiene un cliente PERSONAL antes de abrir una nueva.</p>
     *
     * @param customerId  ID del cliente propietario.
     * @param accountType Tipo de cuenta a filtrar (SAVINGS, CHECKING, FIXED_TERM).
     * @return {@code Flux<Account>} con las cuentas del cliente del tipo indicado.
     */
    Flux<Account> findByCustomerIdAndAccountType(String customerId, AccountType accountType);

    /**
     * Cuenta cuántas cuentas de un tipo específico tiene registradas un cliente.
     *
     * <p>Equivale a: {@code db.accounts.countDocuments({ customerId: ..., accountType: ... })}.</p>
     * <p>Clave para validar reglas de negocio como "un cliente PERSONAL solo puede tener
     * 1 cuenta de ahorro"; se usa antes de crear una nueva cuenta para verificar el límite.</p>
     *
     * @param customerId  ID del cliente a consultar.
     * @param accountType Tipo de cuenta a contar.
     * @return {@code Mono<Long>} con el número de cuentas de ese tipo registradas para el cliente.
     */
    Mono<Long> countByCustomerIdAndAccountType(String customerId, AccountType accountType);

    /**
     * Verifica si ya existe una cuenta con el número de cuenta dado.
     *
     * <p>Equivale a: {@code db.accounts.exists({ accountNumber: accountNumber })}.</p>
     * <p>Utilizada al generar un nuevo número de cuenta para garantizar unicidad
     * antes de persistir una cuenta nueva en la base de datos.</p>
     *
     * @param accountNumber Número de cuenta a verificar (debe ser único en la colección).
     * @return {@code Mono<Boolean>} que emite {@code true} si ya existe, {@code false} si no.
     */
    Mono<Boolean> existsByAccountNumber(String accountNumber);

    /**
     * Busca todas las cuentas con un estado operativo específico.
     *
     * <p>Equivale a: {@code db.accounts.find({ accountStatus: status })}.</p>
     * <p>Utilizada en el endpoint {@code GET /api/accounts?status=ACTIVE} para filtrar
     * cuentas por estado a nivel global.</p>
     *
     * @param status Estado de la cuenta a filtrar (ACTIVE, INACTIVE, BLOCKED).
     * @return {@code Flux<Account>} con las cuentas en el estado indicado.
     */
    Flux<Account> findByAccountStatus(AccountStatus status);

    /**
     * Busca cuentas filtradas simultáneamente por tipo y estado.
     *
     * <p>Equivale a: {@code db.accounts.find({ accountType: ..., accountStatus: ... })}.</p>
     * <p>Útil para consultas administrativas o reportes que requieran un tipo y estado concretos,
     * por ejemplo: "todas las cuentas de ahorro activas".</p>
     *
     * @param accountType Tipo de cuenta a filtrar.
     * @param status      Estado de la cuenta a filtrar.
     * @return {@code Flux<Account>} con las cuentas que cumplen ambos criterios.
     */
    Flux<Account> findByAccountTypeAndAccountStatus(AccountType accountType, AccountStatus status);

    /**
     * Busca todas las cuentas de un cliente filtradas por estado.
     *
     * <p>Equivale a: {@code db.accounts.find({ customerId: ..., accountStatus: ... })}.</p>
     * <p>Utilizada en el endpoint {@code GET /api/accounts/customer/{id}?status=ACTIVE}
     * para obtener únicamente las cuentas activas (u otro estado) de un cliente específico.</p>
     *
     * @param customerId ID del cliente propietario de las cuentas.
     * @param status     Estado de las cuentas a retornar.
     * @return {@code Flux<Account>} con las cuentas del cliente en el estado indicado.
     */
    Flux<Account> findByCustomerIdAndAccountStatus(String customerId, AccountStatus status);

    /**
     * Busca cuentas de un cliente filtradas por tipo y estado simultáneamente.
     *
     * <p>Equivale a: {@code db.accounts.find({ customerId: ..., accountType: ..., accountStatus: ... })}.</p>
     * <p>La consulta más específica del repositorio; combina los tres criterios de filtrado.
     * Útil para validaciones avanzadas de negocio y reportes granulares por cliente.</p>
     *
     * @param customerId  ID del cliente propietario.
     * @param accountType Tipo de cuenta a filtrar.
     * @param status      Estado de la cuenta a filtrar.
     * @return {@code Flux<Account>} con las cuentas que cumplen los tres criterios.
     */
    Flux<Account> findByCustomerIdAndAccountTypeAndAccountStatus(
            String customerId,
            AccountType accountType,
            AccountStatus status);
}
