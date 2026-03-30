package com.nttdata.customers_service.service;

import com.nttdata.customers_service.model.Customer;
import com.nttdata.customers_service.model.CustomerStatus;
import com.nttdata.customers_service.model.CustomerType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Interfaz de servicio que define el contrato de operaciones de negocio
 * para la gestión de clientes.
 *
 * <p>Todas las operaciones son reactivas y retornan tipos {@link Mono}
 * o {@link Flux} del proyecto Reactor, permitiendo el procesamiento
 * no bloqueante de forma nativa.
 *
 * <p>La implementación de esta interfaz se encuentra en
 * {@code CustomersServiceImpl}.
 *
 * @see Customer
 */
public interface CustomersService {

    /**
     * Crea un nuevo cliente en el sistema tras validar sus datos y verificar que
     * no exista otro cliente con el mismo número de documento.
     *
     * @param customer datos del cliente a crear
     * @return {@link Mono} que emite el cliente creado con su ID asignado,
     *         o error si ya existe un cliente con ese documento
     */
    Mono<Customer> createCustomer(Customer customer);

    /**
     * Recupera la lista completa de clientes registrados en el sistema.
     *
     * @return {@link Flux} que emite todos los clientes, o vacío si no hay registros
     */
    Flux<Customer> findAllCustomers();

    /**
     * Busca un cliente por su identificador único de MongoDB.
     *
     * @param id identificador único del cliente
     * @return {@link Mono} que emite el cliente encontrado,
     *         o error 404 si no existe
     */
    Mono<Customer> findCustomerById(String id);

    /**
     * Busca un cliente por su número de documento de identidad.
     *
     * @param documentNumber número de documento del cliente (DNI, RUC, PASSPORT, CE)
     * @return {@link Mono} que emite el cliente encontrado,
     *         o error 404 si no existe
     */
    Mono<Customer> findCustomerByDocumentNumber(String documentNumber);

    /**
     * Recupera todos los clientes que coincidan con el tipo especificado.
     *
     * @param type tipo de cliente ({@code PERSONAL} o {@code BUSINESS})
     * @return {@link Flux} que emite los clientes filtrados por tipo
     */
    Flux<Customer> findCustomersByType(CustomerType type);

    /**
     * Recupera todos los clientes que se encuentren en el estado especificado.
     *
     * @param status estado del cliente ({@code ACTIVE}, {@code INACTIVE} o {@code BLOCKED})
     * @return {@link Flux} que emite los clientes filtrados por estado
     */
    Flux<Customer> findCustomersByStatus(CustomerStatus status);

    /**
     * Recupera todos los clientes que coincidan simultáneamente con el tipo
     * y estado especificados.
     *
     * @param type   tipo de cliente a filtrar
     * @param status estado del cliente a filtrar
     * @return {@link Flux} que emite los clientes que cumplen ambas condiciones
     */
    Flux<Customer> findCustomersByTypeAndStatus(CustomerType type, CustomerStatus status);

    /**
     * Actualiza los datos de un cliente existente identificado por su ID.
     *
     * <p>Valida que el tipo de cliente no haya cambiado y aplica las
     * reglas de negocio correspondientes antes de persistir los cambios.
     *
     * @param id       identificador único del cliente a actualizar
     * @param customer objeto con los nuevos datos a aplicar
     * @return {@link Mono} que emite el cliente con los datos actualizados,
     *         o error 404 si el cliente no existe
     */
    Mono<Customer> updateCustomer(String id, Customer customer);

    /**
     * Realiza un soft delete del cliente, cambiando su estado a {@code INACTIVE}
     * y registrando la fecha de desactivación.
     *
     * <p>El registro no se elimina físicamente de la base de datos.
     *
     * @param id identificador único del cliente a desactivar
     * @return {@link Mono} vacío que se completa cuando la operación finaliza,
     *         o error 404 si el cliente no existe
     */
    Mono<Void> deleteCustomer(String id);
}
