package com.nttdata.customers_service.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.nttdata.customers_service.model.Customer;
import com.nttdata.customers_service.model.CustomerStatus;
import com.nttdata.customers_service.model.CustomerType;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Repositorio reactivo para la gestión de clientes en MongoDB.
 *
 * <p>Extiende {@link ReactiveMongoRepository} para heredar las operaciones
 * CRUD básicas de forma no bloqueante. Define además métodos de consulta
 * personalizados derivados de convenciones de nomenclatura de Spring Data.
 *
 * <p>Todas las operaciones retornan tipos reactivos ({@link Mono} o {@link Flux})
 * para integrarse de forma natural con el flujo reactivo de la aplicación.
 *
 * @see Customer
 * @see ReactiveMongoRepository
 */
public interface CustomersRepository extends ReactiveMongoRepository<Customer, String> {

    /**
     * Busca un cliente por su número de documento de identidad.
     *
     * <p>Realiza una búsqueda sobre el campo {@code document.number} de la
     * colección {@code customers}.
     *
     * @param numberDocument número de documento a buscar (DNI, RUC, PASSPORT, CE)
     * @return {@link Mono} que emite el cliente encontrado, o vacío si no existe
     */
    Mono<Customer> findByDocumentNumber(String numberDocument);

    /**
     * Busca todos los clientes que coincidan con el tipo especificado.
     *
     * @param type tipo de cliente a filtrar ({@code PERSONAL} o {@code BUSINESS})
     * @return {@link Flux} que emite los clientes del tipo indicado,
     *         o vacío si no hay coincidencias
     */
    Flux<Customer> findByType(CustomerType type);

    /**
     * Verifica si existe algún cliente registrado con el número de documento dado.
     *
     * <p>Utilizado en la creación de clientes para evitar duplicados.
     *
     * @param number número de documento a verificar
     * @return {@link Mono} que emite {@code true} si existe, {@code false} si no
     */
    Mono<Boolean> existsByDocumentNumber(String number);

    /**
     * Busca todos los clientes que se encuentren en el estado especificado.
     *
     * @param status estado a filtrar ({@code ACTIVE}, {@code INACTIVE} o {@code BLOCKED})
     * @return {@link Flux} que emite los clientes con el estado indicado,
     *         o vacío si no hay coincidencias
     */
    Flux<Customer> findByStatus(CustomerStatus status);

    /**
     * Busca todos los clientes que coincidan con el tipo y estado especificados.
     *
     * <p>Permite filtrar simultáneamente por ambos criterios para obtener
     * subconjuntos más específicos de clientes.
     *
     * @param type   tipo de cliente a filtrar
     * @param status estado del cliente a filtrar
     * @return {@link Flux} que emite los clientes que cumplen ambas condiciones,
     *         o vacío si no hay coincidencias
     */
    Flux<Customer> findByTypeAndStatus(CustomerType type, CustomerStatus status);
}
