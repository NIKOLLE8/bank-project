package com.nttdata.accounts_service.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Account - Entidad principal que representa una cuenta bancaria en el sistema.
 *
 * <p>Es el documento central del accounts-service. Cada instancia corresponde
 * a una cuenta bancaria almacenada en la colección "accounts" de MongoDB.
 * Soporta tres tipos de cuenta ({@link AccountType}): ahorro, corriente y plazo fijo,
 * cada una con sus propios detalles específicos encapsulados en {@link AccountDetails}.</p>
 *
 * <p>El campo {@code accountDetails} es polimórfico: su tipo concreto depende del
 * {@code accountType}, y se serializa/deserializa usando anotaciones Jackson
 * definidas en la interfaz {@link AccountDetails}.</p>
 */

// @Document: Marca esta clase como documento de MongoDB y la vincula a la colección "accounts".
// Spring Data MongoDB usa esta anotación para mapear instancias de Account a/desde MongoDB.
@Document(collection = "accounts")

// @Data: Lombok genera automáticamente getters, setters, equals(), hashCode() y toString().
// Evita el boilerplate repetitivo en la entidad de dominio.
@Data

// @Builder: Habilita el patrón de diseño Builder para crear instancias con una API fluida:
// Account.builder().accountNumber("123").accountType(SAVINGS).build()
@Builder

// @NoArgsConstructor: Constructor vacío requerido por Spring Data MongoDB
// para instanciar el objeto al deserializar documentos de la colección.
@NoArgsConstructor

// @AllArgsConstructor: Constructor con todos los campos, requerido internamente por @Builder.
@AllArgsConstructor
public class Account {

    /**
     * Identificador único del documento en MongoDB.
     * Generado automáticamente por MongoDB si no se proporciona al crear la cuenta.
     */
    // @Id: Le indica a Spring Data MongoDB que este campo es la clave primaria (_id) del documento.
    @Id
    private String id;

    /** Número de cuenta bancaria único asignado al crear la cuenta. */
    private String accountNumber;

    /**
     * Tipo de cuenta bancaria.
     * Determina las reglas de negocio aplicables y el tipo concreto de {@code accountDetails}.
     * @see AccountType
     */
    private AccountType accountType;

    /** ID del cliente propietario de la cuenta (referencia al customers-service). */
    private String customerId;

    /**
     * Saldo actual de la cuenta en la moneda local.
     * Se usa {@link BigDecimal} para garantizar precisión en operaciones financieras
     * y evitar errores de punto flotante.
     */
    private BigDecimal accountBalance;

    /**
     * Estado operativo actual de la cuenta.
     * Controla si la cuenta puede operar (ACTIVE), está suspendida (BLOCKED) o cerrada (INACTIVE).
     * @see AccountStatus
     */
    private AccountStatus accountStatus;

    /**
     * Detalles específicos del tipo de cuenta (polimórfico).
     *
     * <p>Contiene información particular según el {@code accountType}:</p>
     * <ul>
     *   <li>SAVINGS → {@link SavingsAccountDetails}: límite de movimientos, comisión, saldo mínimo.</li>
     *   <li>CHECKING → {@link CheckingAccountDetails}: comisión de mantenimiento, titulares, autorizados.</li>
     *   <li>FIXED_TERM → {@link FixedTermAccountDetails}: día de movimiento permitido, mes/año del último movimiento.</li>
     * </ul>
     * Jackson usa las anotaciones de {@link AccountDetails} para serializar/deserializar correctamente.
     */
    private AccountDetails accountDetails;

    /** Fecha y hora en que la cuenta fue creada en el sistema. */
    private LocalDateTime createdAC;

    /** Fecha y hora de la última modificación de la cuenta. */
    private LocalDateTime updatedAC;

    /** Fecha y hora en que la cuenta fue desactivada o cerrada. {@code null} si está activa. */
    private LocalDateTime deactivatedAC;
}
