package com.nttdata.credits_products_service.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Entidad que representa un producto de crédito bancario.
 *
 * <p>Mapeada a la colección {@code credits} en MongoDB. Almacena todos los
 * datos financieros del crédito: monto original, tasa de interés, cuotas,
 * saldo pendiente y total pagado, junto con fechas de auditoría.
 *
 * <p>Utiliza anotaciones de Lombok para reducir código repetitivo:
 * <ul>
 *   <li>{@code @Data} - genera getters, setters, equals, hashCode y toString</li>
 *   <li>{@code @Builder} - habilita el patrón builder</li>
 *   <li>{@code @NoArgsConstructor} / {@code @AllArgsConstructor} - constructores</li>
 * </ul>
 *
 * @see CreditType
 * @see CreditStatus
 */
@Document(collection = "credits")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Credit {

    /**
     * Identificador único del crédito generado automáticamente por MongoDB.
     */
    @Id
    private String id;

    /**
     * Tipo de crédito: {@code PERSONAL} (persona natural) o {@code BUSINESS}
     * (persona jurídica).
     */
    private CreditType creditType;

    /**
     * Identificador del cliente al que pertenece este crédito.
     */
    private String customerId;

    /**
     * Monto total del crédito aprobado al momento de la creación.
     */
    private BigDecimal creditAmount;

    /**
     * Tasa de interés mensual aplicada al crédito (expresada como decimal,
     * ej. {@code 0.05} para 5%).
     */
    private BigDecimal interestRate;

    /**
     * Número de cuotas mensuales pactadas para el pago del crédito.
     */
    private int numberOfInstallments;

    /**
     * Cuota mensual calculada automáticamente usando la fórmula de
     * amortización francesa al crear el crédito.
     */
    private BigDecimal monthlyPayment;

    /**
     * Monto total acumulado pagado por el cliente hasta la fecha.
     */
    private BigDecimal totalPaid;

    /**
     * Saldo restante por pagar. Inicia igual al {@code creditAmount} y
     * disminuye con cada pago registrado.
     */
    private BigDecimal creditBalance;

    /**
     * Estado actual del crédito: {@code ACTIVE} o {@code INACTIVE}.
     */
    private CreditStatus creditStatus;

    /**
     * Fecha y hora en que el crédito fue creado en el sistema.
     */
    private LocalDateTime createdCP;

    /**
     * Fecha y hora de la última modificación del crédito.
     */
    private LocalDateTime updatedCP;

    /**
     * Fecha y hora en que el crédito fue desactivado (soft delete).
     */
    private LocalDateTime deactivatedCP;
}
