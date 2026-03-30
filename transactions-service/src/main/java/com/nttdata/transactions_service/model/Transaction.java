package com.nttdata.transactions_service.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidad que representa una transacción bancaria registrada en el sistema.
 *
 * <p>Mapeada a la colección {@code transactions} en MongoDB. Registra el
 * movimiento de dinero sobre un producto bancario (cuenta, crédito o tarjeta),
 * incluyendo saldos antes y después de la operación para trazabilidad completa.
 *
 * <p>Utiliza anotaciones de Lombok para reducir el código repetitivo:
 * <ul>
 *   <li>{@code @Data} - genera getters, setters, equals, hashCode y toString</li>
 *   <li>{@code @Builder} - habilita el patrón builder para construcción de objetos</li>
 *   <li>{@code @NoArgsConstructor} - genera constructor sin argumentos</li>
 *   <li>{@code @AllArgsConstructor} - genera constructor con todos los argumentos</li>
 * </ul>
 *
 * @see TransactionType
 * @see ProductType
 */
@Document(collection = "transactions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    /**
     * Identificador único de la transacción generado automáticamente por MongoDB.
     */
    @Id
    private String id;

    /**
     * Identificador del producto bancario sobre el cual se realizó la transacción
     * (puede ser el ID de una cuenta, crédito o tarjeta de crédito).
     */
    private String productId;

    /**
     * Tipo de producto bancario asociado a la transacción:
     * {@code ACCOUNT}, {@code CREDIT} o {@code CREDIT_CARD}.
     */
    private ProductType productType;

    /**
     * Tipo de operación realizada: {@code DEPOSIT}, {@code WITHDRAWAL},
     * {@code CARD_PAYMENT}, {@code CARD_CHARGE} o {@code CREDIT_PAYMENT}.
     */
    private TransactionType type;

    /**
     * Saldo del producto bancario antes de ejecutar la transacción.
     * Sirve como referencia histórica para auditoría.
     */
    private BigDecimal previousBalance;

    /**
     * Saldo del producto bancario después de ejecutar la transacción.
     * Refleja el nuevo estado del balance tras la operación.
     */
    private BigDecimal afterBalance;

    /**
     * Monto de dinero involucrado en la transacción.
     */
    private BigDecimal amountTransaction;

    /**
     * Descripción o concepto de la transacción (opcional).
     */
    private String description;

    /**
     * Fecha y hora en que se realizó la transacción.
     * Se asigna automáticamente en el servicio si no se provee.
     */
    private LocalDateTime transactionDate;
}
