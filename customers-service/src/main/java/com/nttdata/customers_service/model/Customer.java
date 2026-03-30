package com.nttdata.customers_service.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidad principal que representa a un cliente del banco.
 *
 * <p>Mapeada a la colección {@code customers} en MongoDB. Contiene todos los
 * datos personales y de estado del cliente, incluyendo su documento de identidad,
 * tipo, perfil y fechas de auditoría.
 *
 * <p>Utiliza anotaciones de Lombok para reducir el código repetitivo:
 * <ul>
 *   <li>{@code @Data} - genera getters, setters, equals, hashCode y toString</li>
 *   <li>{@code @Builder} - habilita el patrón builder para construcción de objetos</li>
 *   <li>{@code @NoArgsConstructor} - genera constructor sin argumentos</li>
 *   <li>{@code @AllArgsConstructor} - genera constructor con todos los argumentos</li>
 * </ul>
 *
 * @see CustomerDocument
 * @see CustomerType
 * @see CustomerProfile
 * @see CustomerStatus
 */
@Document(collection = "customers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Customer {

    /**
     * Identificador único del cliente generado automáticamente por MongoDB.
     */
    @Id
    private String id;

    /**
     * Nombre completo del cliente (persona natural o razón social).
     */
    private String fullName;

    /**
     * Documento de identidad del cliente, que incluye el tipo
     * (DNI, RUC, PASSPORT, CE) y el número correspondiente.
     */
    private CustomerDocument document;

    /**
     * Tipo de cliente: {@code PERSONAL} para persona natural
     * o {@code BUSINESS} para persona jurídica.
     */
    private CustomerType type;

    /**
     * Perfil comercial del cliente: {@code NORMAL}, {@code VIP} o {@code PYME}.
     */
    private CustomerProfile profile;

    /**
     * Correo electrónico de contacto del cliente.
     */
    private String email;

    /**
     * Número de teléfono de contacto del cliente (9 dígitos).
     */
    private String phone;

    /**
     * Estado actual del cliente en el sistema: {@code ACTIVE}, {@code INACTIVE}
     * o {@code BLOCKED}.
     */
    private CustomerStatus status;

    /**
     * Fecha y hora en que el cliente fue registrado en el sistema.
     * Se establece automáticamente al momento de la creación.
     */
    private LocalDateTime createdCS;

    /**
     * Fecha y hora de la última actualización del registro del cliente.
     * Se actualiza en cada operación de modificación.
     */
    private LocalDateTime updatedCS;

    /**
     * Fecha y hora en que el cliente fue desactivado (soft delete).
     * Se establece cuando se elimina lógicamente el registro.
     */
    private LocalDateTime deactivatedCS;
}
