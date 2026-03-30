package com.nttdata.customers_service.service.Impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.nttdata.customers_service.exception.BusinessRuleException;
import com.nttdata.customers_service.exception.ResourceNotFoundException;
import com.nttdata.customers_service.model.Customer;
import com.nttdata.customers_service.model.CustomerStatus;
import com.nttdata.customers_service.model.CustomerType;
import com.nttdata.customers_service.repository.CustomersRepository;
import com.nttdata.customers_service.service.CustomersService;
import com.nttdata.customers_service.validator.CustomerValidator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Implementación reactiva del servicio de gestión de clientes.
 *
 * <p>Contiene toda la lógica de negocio para las operaciones CRUD sobre
 * la entidad {@link Customer}, integrando validaciones previas mediante
 * {@link CustomerValidator} y acceso a datos a través de {@link CustomersRepository}.
 *
 * <p>El borrado de clientes es lógico (soft delete): el campo {@code status}
 * se cambia a {@link CustomerStatus#INACTIVE} y se registra la fecha de
 * desactivación, sin eliminar el registro de la base de datos.
 *
 * @see CustomersService
 * @see CustomersRepository
 * @see CustomerValidator
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomersServiceImpl implements CustomersService {

    /**
     * Repositorio reactivo para el acceso a la colección {@code customers} en MongoDB.
     */
    private final CustomersRepository customerRepository;

    /**
     * Validador que aplica las reglas de negocio sobre los datos del cliente.
     */
    private final CustomerValidator customerValidator;

    /**
     * {@inheritDoc}
     *
     * <p>Flujo de creación:
     * <ol>
     *   <li>Validación síncrona de campos y reglas de negocio</li>
     *   <li>Verificación reactiva de duplicado por número de documento</li>
     *   <li>Asignación de estado {@code ACTIVE} y fecha de creación</li>
     *   <li>Persistencia del cliente en MongoDB</li>
     * </ol>
     *
     * @throws BusinessRuleException si ya existe un cliente con el mismo número de documento
     */
    @Override
    public Mono<Customer> createCustomer(Customer customer) {

        log.info("Creating customer with document: {}", customer.getDocument().getNumber());

        // Validación síncrona de datos de entrada antes de iniciar el flujo reactivo
        customerValidator.validateCreate(customer);

        // Verifica si ya existe un cliente con el mismo número de documento
        return customerRepository.existsByDocumentNumber(customer.getDocument().getNumber())
                // flatMap transforma el booleano emitido en el Mono del cliente creado o en un error
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        // Mono.error interrumpe el flujo y propaga la excepción
                        return Mono.<Customer>error(new BusinessRuleException(
                                "Customer with document number " + customer.getDocument().getNumber()
                                        + " already exists."));
                    }

                    // Establece el estado inicial y la fecha de creación
                    customer.setStatus(CustomerStatus.ACTIVE);
                    customer.setCreatedCS(LocalDateTime.now());

                    // Persiste el cliente en la base de datos
                    return customerRepository.save(customer);
                })
                // doOnSuccess registra en el log cuando la creación es exitosa
                .doOnSuccess(newCustomer -> {
                    if (newCustomer != null) {
                        log.info("Customer created successfully with id: {}", newCustomer.getId());
                    }
                });
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega directamente al repositorio sin aplicar filtros adicionales.
     */
    @Override
    public Flux<Customer> findAllCustomers() {

        log.info("Finding all customers");

        return customerRepository.findAll();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Usa {@code switchIfEmpty} para transformar un resultado vacío en un
     * error {@link ResourceNotFoundException} con el ID buscado.
     */
    @Override
    public Mono<Customer> findCustomerById(String id) {

        log.info("Fetching customer by id: {}", id);

        return customerRepository.findById(id)
                // switchIfEmpty reemplaza el Mono vacío con un error 404
                .switchIfEmpty(Mono.<Customer>error(
                        new ResourceNotFoundException("Customer not found with id: " + id)));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Usa {@code switchIfEmpty} para transformar un resultado vacío en un
     * error {@link ResourceNotFoundException} con el número de documento buscado.
     */
    @Override
    public Mono<Customer> findCustomerByDocumentNumber(String documentNumber) {

        log.info("Fetching customer by document number: {}", documentNumber);

        return customerRepository.findByDocumentNumber(documentNumber)
                // switchIfEmpty reemplaza el Mono vacío con un error 404
                .switchIfEmpty(Mono.<Customer>error(
                        new ResourceNotFoundException(
                                "Customer not found with document number: " + documentNumber)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Customer> findCustomersByType(CustomerType type) {

        log.info("Fetching customers by type: {}", type);

        return customerRepository.findByType(type);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Customer> findCustomersByStatus(CustomerStatus status) {

        log.info("Fetching customers by status: {}", status);

        return customerRepository.findByStatus(status);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flux<Customer> findCustomersByTypeAndStatus(CustomerType type, CustomerStatus status) {

        log.info("Fetching customers by type: {} and status: {}", type, status);

        return customerRepository.findByTypeAndStatus(type, status);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Flujo de actualización:
     * <ol>
     *   <li>Búsqueda del cliente actual; error 404 si no existe</li>
     *   <li>Validación de las reglas de actualización (tipo inmutable, estado válido)</li>
     *   <li>Aplicación de los campos actualizados sobre el cliente existente</li>
     *   <li>Actualización de la fecha {@code updatedCS}</li>
     *   <li>Persistencia del cliente modificado</li>
     * </ol>
     */
    @Override
    public Mono<Customer> updateCustomer(String id, Customer customer) {

        log.info("Updating customer with id: {}", id);

        return customerRepository.findById(id)
                // switchIfEmpty lanza un error 404 si el cliente no existe
                .switchIfEmpty(Mono.<Customer>error(
                        new ResourceNotFoundException("Customer not found with id: " + id)))
                // flatMap aplica las actualizaciones y persiste los cambios
                .flatMap(currentCustomer -> {

                    customerValidator.validateUpdate(currentCustomer, customer);

                    currentCustomer.setFullName(customer.getFullName());
                    currentCustomer.setDocument(customer.getDocument());
                    currentCustomer.setType(customer.getType());
                    currentCustomer.setEmail(customer.getEmail());
                    currentCustomer.setPhone(customer.getPhone());
                    currentCustomer.setStatus(customer.getStatus());
                    currentCustomer.setUpdatedCS(LocalDateTime.now());

                    return customerRepository.save(currentCustomer);
                })
                // doOnSuccess registra en el log cuando la actualización es exitosa
                .doOnSuccess(updatedCustomer -> {
                    if (updatedCustomer != null) {
                        log.info("Customer updated successfully with id: {}", updatedCustomer.getId());
                    }
                });
    }

    /**
     * {@inheritDoc}
     *
     * <p>Implementa un soft delete: no elimina el documento de MongoDB,
     * sino que cambia el estado del cliente a {@link CustomerStatus#INACTIVE}
     * y registra la fecha de desactivación en {@code deactivatedCS}.
     */
    @Override
    public Mono<Void> deleteCustomer(String id) {

        log.info("Deleting customer with id: {}", id);

        return customerRepository.findById(id)
                // switchIfEmpty lanza un error 404 si el cliente no existe
                .switchIfEmpty(Mono.<Customer>error(
                        new ResourceNotFoundException("Customer not found with id: " + id)))
                // flatMap aplica el soft delete y persiste el cambio de estado
                .flatMap(currentCustomer -> {
                    currentCustomer.setStatus(CustomerStatus.INACTIVE);
                    currentCustomer.setDeactivatedCS(LocalDateTime.now());
                    return customerRepository.save(currentCustomer);
                })
                // doOnSuccess registra en el log cuando la eliminación es exitosa
                .doOnSuccess(deletedCustomer -> {
                    if (deletedCustomer != null) {
                        log.info("Customer deleted successfully with id: {}", deletedCustomer.getId());
                    }
                })
                // then() descarta el resultado y completa el Mono<Void>
                .then();
    }
}
