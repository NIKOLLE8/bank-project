package com.nttdata.accounts_service.model;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SavingsAccountDetails - Detalles específicos de una Cuenta de Ahorro ({@link AccountType#SAVINGS}).
 *
 * <p>Implementa {@link AccountDetails} y almacena los parámetros que controlan
 * los límites y comisiones de las cuentas de ahorro.</p>
 *
 * <p>Reglas de negocio asociadas:</p>
 * <ul>
 *   <li>Cliente PERSONAL: solo puede tener <strong>una</strong> cuenta de ahorro.</li>
 *   <li>Cliente EMPRESARIAL: no puede abrir cuentas de ahorro.</li>
 *   <li>Si {@code movements} supera {@code maxMovements}, la operación es rechazada
 *       o se cobra {@code transactionFee} según la configuración.</li>
 *   <li>Si aplica {@code minimumDailyAverage}, el saldo debe mantenerse por encima
 *       de ese valor para evitar comisiones de mantenimiento.</li>
 * </ul>
 */
// @Data: Lombok genera getters, setters, equals(), hashCode() y toString().
@Data
// @Builder: Habilita la construcción fluida con el patrón Builder.
@Builder
// @NoArgsConstructor: Requerido por Jackson para deserialización JSON y por Spring Data MongoDB.
@NoArgsConstructor
// @AllArgsConstructor: Requerido internamente por @Builder.
@AllArgsConstructor
public class SavingsAccountDetails implements AccountDetails {

    /**
     * Contador de movimientos realizados en el mes en curso.
     * Se compara con {@code maxMovements} para determinar si se permite un nuevo movimiento.
     */
    private Integer movements;

    /**
     * Número máximo de movimientos permitidos por mes.
     * Al alcanzar este límite, los movimientos adicionales se rechazan o cobran comisión.
     */
    private Integer maxMovements;

    /**
     * Número de transacciones por mes sin comisión.
     * Las transacciones que superen este número pero no excedan {@code maxMovements}
     * generan el cargo definido en {@code transactionFee}.
     */
    private Integer freeTransactions;

    /**
     * Comisión cobrada por cada transacción que excede {@code freeTransactions}.
     * Se usa {@link BigDecimal} para precisión en operaciones financieras.
     */
    private BigDecimal transactionFee;

    /**
     * Saldo promedio diario mínimo requerido para evitar comisiones de mantenimiento.
     * Si el saldo cae por debajo de este valor, puede aplicarse una penalización.
     * {@code null} indica que no aplica saldo mínimo para esta cuenta.
     */
    private BigDecimal minimumDailyAverage;
}
