package com.nttdata.customers_service.controller;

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

import com.nttdata.customers_service.model.Customer;
import com.nttdata.customers_service.model.CustomerStatus;
import com.nttdata.customers_service.model.CustomerType;
import com.nttdata.customers_service.service.CustomersService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Controlador REST que expone los endpoints HTTP para la gestión de clientes
 * del banco.
 *
 * <p>Maneja las operaciones CRUD sobre la entidad {@link Customer} de forma
 * reactiva, utilizando {@link Mono} y {@link Flux} del proyecto Reactor.
 *
 * <p>Todos los endpoints están disponibles bajo la ruta base {@code /api/customers}.
 *
 * @see CustomersService
 * @see Customer
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Slf4j
public class CustomersController {

    /**
     * Servicio que contiene la lógica de negocio para la gestión de clientes.
     * Inyectado por constructor gracias a {@code @RequiredArgsConstructor}.
     */
    private final CustomersService customerService;

    /**
     * Crea un nuevo cliente en el sistema.
     *
     * <p>Recibe un objeto {@link Customer} en el cuerpo de la petición,
     * delega la creación al servicio y retorna el cliente creado con
     * estado HTTP 201 (CREATED).
     *
     * @param customer objeto con los datos del cliente a crear
     * @return {@link Mono} que emite un {@link ResponseEntity} con el cliente
     *         creado y estado HTTP 201, o un error si la validación falla
     */
    @Operation(
        summary = "Create a new customer",
        description = "Creates a new customer in the banking system"
    )
    @ApiResponse(
        responseCode = "201",
        description = "Customer created successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Customer.class))
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request data",
        content = @Content(mediaType = "application/json")
    )
    @PostMapping
    public Mono<ResponseEntity<Customer>> create(@RequestBody Customer customer) {

        log.info("POST /api/customers");

        // map transforma el resultado reactivo en un ResponseEntity con estado 201 CREATED
        return customerService.createCustomer(customer)
                .map(newCustomer -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(newCustomer));
    }

    /**
     * Obtiene la lista de todos los clientes, con filtrado opcional por tipo
     * y/o estado.
     *
     * <p>Los filtros {@code type} y {@code status} son opcionales:
     * <ul>
     *   <li>Si se proveen ambos, filtra por tipo y estado simultáneamente.</li>
     *   <li>Si solo se provee {@code type}, filtra únicamente por tipo.</li>
     *   <li>Si solo se provee {@code status}, filtra únicamente por estado.</li>
     *   <li>Si ninguno es provisto, retorna todos los clientes.</li>
     * </ul>
     *
     * @param type   tipo de cliente para filtrar (opcional, ej. PERSONAL, EMPRESARIAL)
     * @param status estado del cliente para filtrar (opcional, ej. ACTIVE, INACTIVE)
     * @return {@link Flux} que emite los clientes que coinciden con los filtros aplicados
     */
    @Operation(
        summary = "Get all customers",
        description = "Returns all customers. Optionally filtered by type and/or status"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Customers found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Customer.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "No customers found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping
    public Flux<Customer> findAll(@RequestParam(required = false) CustomerType type,
            @RequestParam(required = false) CustomerStatus status) {

        log.info("GET /api/customers");

        // Filtro combinado: tipo + estado
        if (type != null && status != null) {
            return customerService.findCustomersByTypeAndStatus(type, status);
        }

        // Filtro solo por tipo
        if (type != null) {
            return customerService.findCustomersByType(type);
        }

        // Filtro solo por estado
        if (status != null) {
            return customerService.findCustomersByStatus(status);
        }

        // Sin filtros: retorna todos los clientes registrados
        return customerService.findAllCustomers();
    }

    /**
     * Obtiene un cliente por su identificador único (ID de MongoDB).
     *
     * <p>Si el cliente no existe, el flujo reactivo propagará un error
     * que será manejado por el {@code GlobalExceptionHandler}.
     *
     * @param id identificador único del cliente
     * @return {@link Mono} que emite un {@link ResponseEntity} con el cliente
     *         encontrado y estado HTTP 200, o error 404 si no existe
     */
    @Operation(
        summary = "Get customer by ID",
        description = "Returns a single customer by their unique identifier"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Customer found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Customer.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Customer not found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping("/{id}")
    public Mono<ResponseEntity<Customer>> findById(@PathVariable String id) {

        log.info("GET /api/customers/{}", id);

        // map transforma el Customer emitido en un ResponseEntity 200 OK
        return customerService.findCustomerById(id)
                .map(ResponseEntity::ok);
    }

    /**
     * Obtiene un cliente por su número de documento de identidad.
     *
     * <p>Permite buscar clientes sin conocer su ID interno del sistema,
     * usando únicamente el número de documento (DNI, RUC, pasaporte, etc.).
     *
     * @param documentNumber número de documento del cliente a buscar
     * @return {@link Mono} que emite un {@link ResponseEntity} con el cliente
     *         encontrado y estado HTTP 200, o error 404 si no existe
     */
    @Operation(
        summary = "Get customer by document number",
        description = "Returns a single customer by their document number (DNI, RUC, etc.)"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Customer found successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Customer.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Customer not found",
        content = @Content(mediaType = "application/json")
    )
    @GetMapping("/document/{documentNumber}")
    public Mono<ResponseEntity<Customer>> findByDocumentNumber(@PathVariable String documentNumber) {

        log.info("GET /api/customers/document/{}", documentNumber);

        // map transforma el Customer emitido en un ResponseEntity 200 OK
        return customerService.findCustomerByDocumentNumber(documentNumber)
                .map(ResponseEntity::ok);
    }

    /**
     * Actualiza los datos de un cliente existente.
     *
     * <p>Recibe el ID del cliente en la URL y los nuevos datos en el cuerpo
     * de la petición. Si el cliente no existe, se propaga un error 404.
     *
     * @param id       identificador único del cliente a actualizar
     * @param customer objeto con los nuevos datos del cliente
     * @return {@link Mono} que emite un {@link ResponseEntity} con el cliente
     *         actualizado y estado HTTP 200, o error 404 si no existe
     */
    @Operation(
        summary = "Update a customer",
        description = "Updates the data of an existing customer by their ID"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Customer updated successfully",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = Customer.class))
    )
    @ApiResponse(
        responseCode = "404",
        description = "Customer not found",
        content = @Content(mediaType = "application/json")
    )
    @PutMapping("/{id}")
    public Mono<ResponseEntity<Customer>> update(@PathVariable String id, @RequestBody Customer customer) {

        log.info("PUT /api/customers/{}", id);

        // map transforma el Customer actualizado en un ResponseEntity 200 OK
        return customerService.updateCustomer(id, customer)
                .map(ResponseEntity::ok);
    }

    /**
     * Elimina un cliente por su identificador único.
     *
     * <p>Si el cliente no existe, se propaga un error 404 antes de proceder
     * con la eliminación. En caso de éxito retorna HTTP 204 (No Content).
     *
     * @param id identificador único del cliente a eliminar
     * @return {@link Mono} que emite un {@link ResponseEntity} vacío con
     *         estado HTTP 204 al completar la eliminación
     */
    @Operation(
        summary = "Delete a customer",
        description = "Deletes an existing customer by their ID"
    )
    @ApiResponse(
        responseCode = "204",
        description = "Customer deleted successfully",
        content = @Content(mediaType = "application/json")
    )
    @ApiResponse(
        responseCode = "404",
        description = "Customer not found",
        content = @Content(mediaType = "application/json")
    )
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable String id) {

        log.info("DELETE /api/customers/{}", id);

        // then descarta el resultado de la eliminación y emite un ResponseEntity 204 No Content
        return customerService.deleteCustomer(id)
                .then(Mono.just(ResponseEntity.noContent().build()));
    }

}
