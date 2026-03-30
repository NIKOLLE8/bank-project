package com.nttdata.accounts_service.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nttdata.accounts_service.client.CustomerClient;
import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.service.AccountsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * AccountsController - Controlador REST reactivo para la gestión de cuentas
 * bancarias.
 *
 * <p>
 * Expone los endpoints HTTP del accounts-service bajo la ruta base
 * {@code /api/accounts}.
 * Utiliza el stack reactivo de Spring WebFlux ({@link Mono} y {@link Flux})
 * para manejar
 * las solicitudes de forma no bloqueante, lo que permite mayor throughput y
 * eficiencia
 * en entornos con alta concurrencia.
 * </p>
 *
 * <p>
 * Delega toda la lógica de negocio en {@link AccountsService} y se comunica con
 * el
 * customers-service a través de {@link CustomerClient} para validar datos del
 * cliente
 * al crear cuentas.
 * </p>
 *
 * <p>
 * Anotado con {@code @Tag} para agrupar y documentar todos sus endpoints en
 * Swagger UI.
 * </p>
 */

// @RestController: Combina @Controller y @ResponseBody. Indica que esta clase
// maneja peticiones HTTP y que sus métodos retornan directamente el cuerpo JSON
// de la respuesta.
@RestController

// @RequestMapping: Define la ruta base para todos los endpoints de este
// controlador.
// Todos los métodos heredan el prefijo "/api/accounts".
@RequestMapping("/api/accounts")

// @RequiredArgsConstructor: Lombok genera el constructor con los campos
// 'final',
// habilitando la inyección de dependencias sin @Autowired explícito.
@RequiredArgsConstructor

// @Slf4j: Lombok inyecta un logger SLF4J ('log') para registrar las peticiones
// entrantes y errores en tiempo de ejecución.
@Slf4j

// @Tag: Anotación de OpenAPI que agrupa todos los endpoints de este controlador
// bajo el tag "Accounts" en la interfaz de Swagger UI.
@Tag(name = "Accounts", description = "Endpoints for bank accounts")
public class AccountsController {

    /**
     * Servicio de cuentas que contiene toda la lógica de negocio.
     * Se inyecta automáticamente por el constructor generado
     * por @RequiredArgsConstructor.
     */
    private final AccountsService accountsService;

    /**
     * Cliente HTTP para consultar datos del customers-service.
     * Se usa en la creación de cuentas para obtener el tipo de cliente
     * y aplicar las reglas de negocio correspondientes.
     */
    private final CustomerClient customerClient;

    // =========================================================================
    // POST /api/accounts — Crear cuenta
    // =========================================================================

    /**
     * Crea una nueva cuenta bancaria para un cliente existente.
     *
     * <p>
     * Flujo reactivo:
     * </p>
     * <ol>
     * <li>Consulta el tipo del cliente en el customers-service via
     * {@link CustomerClient}.</li>
     * <li>Pasa el tipo al servicio para validar las reglas de negocio
     * (e.g., límites de cuentas por tipo de cliente).</li>
     * <li>Persiste la cuenta y retorna {@code 201 Created} con la cuenta
     * creada.</li>
     * </ol>
     *
     * @param account Datos de la cuenta a crear (deserializados del cuerpo JSON).
     * @return {@code Mono<ResponseEntity<Account>>} con la cuenta creada y estado
     *         HTTP 201.
     */
    // @Operation y @ApiResponse: Anotaciones de SpringDoc OpenAPI para documentar
    // este endpoint en Swagger UI con su descripción y posibles respuestas HTTP.
    @Operation(summary = "Create a new account", description = "Creates a new bank account for a customer")
    @ApiResponse(responseCode = "201", description = "Account created successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(mediaType = "application/json"))
    // @PostMapping: Mapea las peticiones HTTP POST a la ruta base "/api/accounts".
    @PostMapping
    public Mono<ResponseEntity<Account>> create(
            // @RequestBody: Deserializa el cuerpo JSON de la petición en un objeto Account.
            @RequestBody Account account) {

        log.info("POST /api/accounts for customer: {}", account.getCustomerId());

        return customerClient
                // 1. Obtiene los datos del cliente (incluye campo 'type') desde el
                // customers-service
                .getCustomer(account.getCustomerId())
                // 2. flatMap: opera sobre el resultado reactivo del cliente para crear la
                // cuenta.
                // Se necesita flatMap (en lugar de map) porque createAccount también retorna un
                // Mono.
                .flatMap(customer -> accountsService.createAccount(account, customer.getType()))
                // 3. Envuelve el resultado con ResponseEntity y estado HTTP 201 Created
                .map(savedAccount -> ResponseEntity.status(HttpStatus.CREATED).body(savedAccount));
    }

    // =========================================================================
    // GET /api/accounts — Listar todas las cuentas
    // =========================================================================

    /**
     * Retorna todas las cuentas bancarias, con filtro opcional por estado.
     *
     * <p>
     * Si se proporciona el parámetro {@code status}, delega al servicio para
     * filtrar cuentas por ese estado; de lo contrario, retorna todas las cuentas.
     * </p>
     *
     * @param status (Opcional) Estado de la cuenta para filtrar (e.g., ACTIVE,
     *               BLOCKED).
     * @return {@code ResponseEntity<Flux<Account>>} con el stream reactivo de
     *         cuentas encontradas.
     */
    @Operation(summary = "Get all accounts", description = "Returns all bank accounts")
    @ApiResponse(responseCode = "200", description = "Accounts found successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @GetMapping: Mapea las peticiones HTTP GET a la ruta "/api/accounts".
    @GetMapping
    public ResponseEntity<Flux<Account>> findAll(
            // @RequestParam: Parámetro de query string opcional (?status=ACTIVE).
            // required=false significa que la petición es válida aunque no se incluya.
            @RequestParam(required = false) AccountStatus status) {

        log.info("GET /api/accounts with status: {}", status);

        // Si se proporcionó un filtro de estado, aplica la búsqueda filtrada
        if (status != null) {
            return ResponseEntity.ok(accountsService.findAccountsByStatus(status));
        }

        // Sin filtro: retorna todas las cuentas como un Flux (stream reactivo)
        return ResponseEntity.ok(accountsService.findAllAccounts());
    }

    // =========================================================================
    // GET /api/accounts/{id} — Buscar cuenta por ID
    // =========================================================================

    /**
     * Retorna una cuenta bancaria por su identificador único.
     *
     * @param id ID de la cuenta a buscar (path variable).
     * @return {@code Mono<ResponseEntity<Account>>} con la cuenta encontrada y
     *         estado 200 OK,
     *         o error 404 si no existe (manejado por el GlobalExceptionHandler).
     */
    @Operation(summary = "Get account by ID", description = "Returns an account by its ID")
    @ApiResponse(responseCode = "200", description = "Account found successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @GetMapping("/{id}"): Mapea GET a "/api/accounts/{id}"; el {id} es un path
    // variable dinámico.
    @GetMapping("/{id}")
    public Mono<ResponseEntity<Account>> findById(
            // @PathVariable: Extrae el valor del segmento {id} de la URL y lo inyecta como
            // parámetro.
            @PathVariable String id) {

        log.info("GET /api/accounts/{}", id);

        return accountsService.findAccountById(id)
                // map convierte el Account encontrado en un ResponseEntity con estado 200 OK
                .map(ResponseEntity::ok);
    }

    // =========================================================================
    // GET /api/accounts/customer/{customerId} — Buscar cuentas por cliente
    // =========================================================================

    /**
     * Retorna todas las cuentas asociadas a un cliente, con filtro opcional por
     * estado.
     *
     * @param customerId ID del cliente cuyas cuentas se desean consultar.
     * @param status     (Opcional) Filtra las cuentas por estado (e.g., ACTIVE).
     * @return {@code ResponseEntity<Flux<Account>>} con el stream de cuentas del
     *         cliente.
     */
    @Operation(summary = "Get accounts by customer", description = "Returns all accounts for a customer")
    @ApiResponse(responseCode = "200", description = "Accounts found successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Customer not found", content = @Content(mediaType = "application/json"))
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Flux<Account>> findByCustomer(
            @PathVariable String customerId,
            @RequestParam(required = false) AccountStatus status) {

        log.info("GET /api/accounts/customer/{} with status: {}", customerId, status);

        // Si se proporcionó un filtro de estado, aplica búsqueda combinada cliente +
        // estado
        if (status != null) {
            return ResponseEntity.ok(
                    accountsService.findAccountsByCustomerIdAndStatus(customerId, status));
        }

        // Sin filtro: retorna todas las cuentas del cliente sin importar su estado
        return ResponseEntity.ok(
                accountsService.findAccountsByCustomerId(customerId));
    }

    // =========================================================================
    // GET /api/accounts/{id}/balance — Consultar saldo de una cuenta
    // =========================================================================

    /**
     * Retorna el saldo actual y datos clave de una cuenta específica.
     *
     * <p>
     * Devuelve un mapa estructurado con los campos más consultados de la cuenta
     * (ID, tipo, estado, cliente y saldo), en lugar del objeto completo,
     * para una respuesta más ligera.
     * </p>
     *
     * @param id ID de la cuenta a consultar.
     * @return {@code Mono<ResponseEntity<Map<String, Object>>>} con los datos de
     *         balance.
     */
    @Operation(summary = "Get account balance", description = "Returns the balance of an account")
    @ApiResponse(responseCode = "200", description = "Account balance found successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    @GetMapping("/{id}/balance")
    public Mono<ResponseEntity<Map<String, Object>>> getBalance(@PathVariable String id) {
        log.info("GET /api/accounts/{}/balance", id);

        return accountsService.findAccountById(id)
                // Proyecta solo los campos relevantes del balance en un Map inmutable (Map.of)
                .map(account -> ResponseEntity.ok(Map.of(
                        "accountId", account.getId(),
                        "accountType", account.getAccountType(),
                        "accountStatus", account.getAccountStatus(),
                        "customerId", account.getCustomerId(),
                        "balance", account.getAccountBalance())));
    }

    // =========================================================================
    // PUT /api/accounts/{id} — Actualizar cuenta
    // =========================================================================

    /**
     * Actualiza los datos de una cuenta bancaria existente.
     *
     * @param id      ID de la cuenta a actualizar (path variable).
     * @param account Nuevos datos de la cuenta (deserializados del cuerpo JSON).
     * @return {@code Mono<ResponseEntity<Account>>} con la cuenta actualizada y
     *         estado 200 OK.
     */
    @Operation(summary = "Update account", description = "Updates an account")
    @ApiResponse(responseCode = "200", description = "Account updated successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @PutMapping: Mapea HTTP PUT a "/api/accounts/{id}" para operaciones de
    // actualización completa.
    @PutMapping("/{id}")
    public Mono<ResponseEntity<Account>> update(
            @PathVariable String id,
            @RequestBody Account account) {

        log.info("PUT /api/accounts/{}", id);

        return accountsService.updateAccount(id, account)
                .map(ResponseEntity::ok);
    }

    // =========================================================================
    // DELETE /api/accounts/{id} — Eliminar cuenta
    // =========================================================================

    /**
     * Elimina una cuenta bancaria por su ID.
     *
     * <p>
     * No retorna contenido en el cuerpo de la respuesta (HTTP 204 No Content).
     * Utiliza {@code .then()} para convertir el {@code Mono<Void>} del servicio
     * en la respuesta HTTP adecuada.
     * </p>
     *
     * @param id ID de la cuenta a eliminar.
     * @return {@code Mono<ResponseEntity<Void>>} con estado 204 No Content si se
     *         eliminó,
     *         o error 404 si la cuenta no existe.
     */
    @Operation(summary = "Delete account", description = "Deletes an account")
    @ApiResponse(responseCode = "204", description = "Account deleted successfully", content = @Content(mediaType = "application/json"))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @DeleteMapping: Mapea HTTP DELETE a "/api/accounts/{id}".
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable String id) {
        log.info("DELETE /api/accounts/{}", id);

        return accountsService.deleteAccount(id)
                // .then(): Ignora el Mono<Void> del servicio y emite el ResponseEntity de 204
                .then(Mono.just(ResponseEntity.noContent().<Void>build()));
    }

    // =========================================================================
    // POST /api/accounts/{id}/deposit — Realizar depósito
    // =========================================================================

    /**
     * Realiza un depósito de dinero en una cuenta bancaria.
     *
     * <p>
     * Lee del cuerpo JSON los campos {@code amount} (obligatorio) y
     * {@code description}
     * (opcional, por defecto "Deposit"). Valida que {@code amount} esté presente
     * antes
     * de procesar la operación.
     * </p>
     *
     * @param id   ID de la cuenta destino del depósito.
     * @param body Mapa con los campos del depósito: {@code amount} y
     *             {@code description}.
     * @return {@code Mono<ResponseEntity<Account>>} con la cuenta actualizada y
     *         saldo nuevo.
     */
    @Operation(summary = "Deposit into account", description = "Deposits money into an account")
    @ApiResponse(responseCode = "200", description = "Deposit successful", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @PostMapping("/{id}/deposit"): Sub-ruta dedicada a la operación de depósito.
    @PostMapping("/{id}/deposit")
    public Mono<ResponseEntity<Account>> deposit(
            @PathVariable String id,
            // Se usa Map<String, Object> para un body flexible sin necesidad de un DTO
            // específico
            @RequestBody Map<String, Object> body) {

        log.info("POST /api/accounts/{}/deposit", id);

        // Validación rápida: el campo 'amount' es obligatorio para procesar el depósito
        if (body == null || !body.containsKey("amount") || body.get("amount") == null) {
            // Retorna un Mono de error que será interceptado por el GlobalExceptionHandler
            return Mono.error(new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El campo 'amount' es obligatorio"));
        }

        // Convierte el valor del monto a BigDecimal para precisión en operaciones
        // financieras
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        // Descripción opcional; si no se provee, usa "Deposit" como valor por defecto
        String description = (String) body.getOrDefault("description", "Deposit");

        return accountsService.deposit(id, amount, description)
                .map(ResponseEntity::ok);
    }

    // =========================================================================
    // POST /api/accounts/{id}/withdrawal — Realizar retiro
    // =========================================================================

    /**
     * Realiza un retiro de dinero de una cuenta bancaria.
     *
     * <p>
     * Lee del cuerpo JSON los campos {@code amount} (obligatorio) y
     * {@code description}
     * (opcional, por defecto "Withdrawal"). La lógica de validación de saldo
     * suficiente
     * es responsabilidad del servicio.
     * </p>
     *
     * @param id   ID de la cuenta de la que se realiza el retiro.
     * @param body Mapa con los campos: {@code amount} y opcionalmente
     *             {@code description}.
     * @return {@code Mono<ResponseEntity<Account>>} con la cuenta actualizada tras
     *         el retiro.
     */
    @Operation(summary = "Withdraw from account", description = "Withdraws money from an account")
    @ApiResponse(responseCode = "200", description = "Withdrawal successful", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @PostMapping("/{id}/withdrawal"): Sub-ruta dedicada a la operación de retiro.
    @PostMapping("/{id}/withdrawal")
    public Mono<ResponseEntity<Account>> withdrawal(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {

        log.info("POST /api/accounts/{}/withdrawal", id);

        // Convierte el monto a BigDecimal para precisión financiera
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        // Descripción opcional con valor por defecto "Withdrawal"
        String description = (String) body.getOrDefault("description", "Withdrawal");

        return accountsService.withdrawal(id, amount, description)
                .map(ResponseEntity::ok);
    }

    // =========================================================================
    // POST /api/accounts/{id}/transfer — Realizar transferencia
    // =========================================================================

    /**
     * Realiza una transferencia de dinero entre dos cuentas bancarias.
     *
     * <p>
     * Lee del cuerpo JSON los campos {@code targetAccountId} (ID de la cuenta
     * destino),
     * {@code amount} (monto a transferir) y {@code description} (opcional).
     * </p>
     *
     * @param sourceAccountId ID de la cuenta origen (cuenta que envía el dinero).
     * @param body            Mapa con los campos {@code targetAccountId}, {@code amount}
     *                        y {@code description}.
     * @return {@code Mono<ResponseEntity<Account>>} con la cuenta origen actualizada
     *         tras la transferencia.
     */
    @Operation(summary = "Transfer between accounts", description = "Transfers money from one account to another")
    @ApiResponse(responseCode = "200", description = "Transfer successful", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Account.class)))
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content(mediaType = "application/json"))
    // @PostMapping("/{id}/transfer"): Sub-ruta dedicada a la operación de transferencia.
    @PostMapping("/{id}/transfer")
    public Mono<ResponseEntity<Account>> transfer(
            @PathVariable("id") String sourceAccountId,
            @RequestBody Map<String, Object> body) {

        log.info("POST /api/accounts/{}/transfer", sourceAccountId);

        String targetAccountId = String.valueOf(body.get("targetAccountId"));
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String description = body.get("description") != null
                ? String.valueOf(body.get("description"))
                : "Bank transfer";

        return accountsService.transfer(
                sourceAccountId,
                targetAccountId,
                amount,
                description).map(ResponseEntity::ok);
    }
}
