package com.nttdata.accounts_service.model;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * FixedTermAccountDetails - Detalles específicos de una Cuenta de Plazo Fijo ({@link AccountType#FIXED_TERM}).
 *
 * <p>Implementa {@link AccountDetails} y almacena los parámetros que regulan
 * cuándo y con qué condiciones se puede operar una cuenta de plazo fijo.</p>
 *
 * <p>Reglas de negocio asociadas:</p>
 * <ul>
 *   <li>Solo se permite <strong>un movimiento por mes</strong>, y únicamente en el día
 *       del mes definido en {@code dayMovement}.</li>
 *   <li>Se valida que el mes y año del último movimiento ({@code lastMovementMonth},
 *       {@code lastMovementYear}) sean anteriores al mes actual antes de procesar
 *       un nuevo movimiento.</li>
 *   <li>Si {@code movements} supera {@code freeTransactions}, se cobra {@code transactionFee}.</li>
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
public class FixedTermAccountDetails implements AccountDetails {

    /**
     * Día del mes habilitado para realizar la única operación mensual permitida.
     * Si hoy no es este día, cualquier intento de movimiento debe ser rechazado.
     * Rango válido: 1–31 (según el mes).
     */
    private Integer dayMovement;

    /**
     * Número de transacciones por mes sin comisión adicional.
     * Para cuentas de plazo fijo, usualmente es 1 (un movimiento libre por mes).
     */
    private Integer freeTransactions;

    /**
     * Comisión cobrada por cada movimiento que excede {@code freeTransactions}.
     * Se usa {@link BigDecimal} para precisión en cálculos financieros.
     */
    private BigDecimal transactionFee;

    /**
     * Contador de movimientos realizados en el mes actual.
     * Se incrementa al procesar un depósito o retiro exitoso.
     */
    private Integer movements;

    /**
     * Mes (1–12) en el que se realizó el último movimiento.
     * Se compara con el mes actual para verificar que no se haya consumido
     * el movimiento permitido en este período.
     */
    private Integer lastMovementMonth;

    /**
     * Año en el que se realizó el último movimiento.
     * Se combina con {@code lastMovementMonth} para determinar si el cliente
     * ya realizó su operación mensual permitida.
     */
    private Integer lastMovementYear;
}
