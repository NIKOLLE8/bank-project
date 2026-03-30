package com.nttdata.credits_cards_service.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidad que representa una tarjeta de crédito bancaria.
 *
 * <p>Mapeada a la colección {@code credit_cards} en MongoDB. Almacena los
 * datos de la tarjeta: límite de crédito, saldo actual, crédito disponible,
 * estado y fechas de auditoría.
 *
 * <p>Lombok annotations:
 * <ul>
 *   <li>{@code @Data} - getters, setters, equals, hashCode, toString</li>
 *   <li>{@code @Builder} - patrón builder</li>
 *   <li>{@code @NoArgsConstructor} / {@code @AllArgsConstructor} - constructores</li>
 * </ul>
 *
 * @see CreditCardType
 * @see CreditCardStatus
 */
@Document(collection = "credit_cards")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditCard {

    /**
     * Identificador único del documento generado automáticamente por MongoDB.
     */
    @Id
    private String id;

    /**
     * Número de tarjeta de crédito (16 dígitos).
     */
    private String cardNumber;

    /**
     * Código de seguridad CVV de la tarjeta (3 dígitos).
     */
    private String cvvSecurityCode;

    /**
     * Fecha de expiración de la tarjeta en formato {@code MM/YY}.
     */
    private String expirationDate;

    /**
     * Identificador del cliente propietario de esta tarjeta de crédito.
     */
    private String customerId;

    /**
     * Tipo de tarjeta: {@code PERSONAL} o {@code BUSINESS}.
     */
    private CreditCardType cardType;

    /**
     * Límite máximo de crédito asignado a la tarjeta.
     */
    private BigDecimal creditLimit;

    /**
     * Deuda acumulada actual sobre la tarjeta. Incrementa con cargos
     * ({@code CARD_CHARGE}) y disminuye con pagos ({@code CARD_PAYMENT}).
     */
    private BigDecimal currentBalance;

    /**
     * Crédito disponible para realizar nuevos consumos.
     * {@code availableCredit = creditLimit - currentBalance}.
     */
    private BigDecimal availableCredit;

    /**
     * Estado actual de la tarjeta: {@code ACTIVE}, {@code INACTIVE} o {@code BLOCKED}.
     */
    private CreditCardStatus status;

    /**
     * Fecha y hora de creación de la tarjeta en el sistema.
     */
    private LocalDateTime createdAt;

    /**
     * Fecha y hora de la última actualización de la tarjeta.
     */
    private LocalDateTime updatedAt;

    /**
     * Fecha y hora en que la tarjeta fue desactivada (soft delete).
     */
    private LocalDateTime deactivatedCC;
}
