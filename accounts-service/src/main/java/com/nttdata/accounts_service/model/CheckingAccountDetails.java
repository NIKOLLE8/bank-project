package com.nttdata.accounts_service.model;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * CheckingAccountDetails - Detalles específicos de una Cuenta Corriente ({@link AccountType#CHECKING}).
 *
 * <p>Implementa {@link AccountDetails} y almacena la configuración particular
 * de las cuentas corrientes, incluyendo comisiones, titulares y autorizados.</p>
 *
 * <p>Reglas de negocio asociadas:</p>
 * <ul>
 *   <li>Cliente PERSONAL: puede tener múltiples cuentas corrientes; sin titulares adicionales.</li>
 *   <li>Cliente EMPRESARIAL: puede tener múltiples cuentas corrientes; admite titulares
 *       ({@code holdersIds}) y firmantes autorizados ({@code authorizedIds}).</li>
 *   <li>Si {@code movements} supera {@code freeTransactions}, se cobra {@code transactionFee}
 *       por cada movimiento adicional.</li>
 * </ul>
 */
// @Data: Lombok genera getters, setters, equals(), hashCode() y toString().
@Data
// @Builder: Habilita la construcción fluida con el patrón Builder.
@Builder
// @NoArgsConstructor: Constructor vacío requerido por Jackson para deserialización JSON.
@NoArgsConstructor
// @AllArgsConstructor: Constructor completo requerido internamente por @Builder.
@AllArgsConstructor
public class CheckingAccountDetails implements AccountDetails {

    /**
     * Cuota de mantenimiento mensual de la cuenta corriente.
     * Cobrada independientemente de la actividad de la cuenta.
     * {@code null} o {@code 0} indica que no aplica mantenimiento.
     */
    private BigDecimal maintenanceFee;

    /**
     * Lista de IDs de titulares adicionales de la cuenta (exclusivo para clientes EMPRESARIAL).
     * Los titulares tienen plenos derechos sobre la cuenta.
     * {@code null} o vacío para clientes PERSONAL.
     */
    private List<String> holdersIds;

    /**
     * Lista de IDs de personas autorizadas para operar la cuenta (exclusivo para clientes EMPRESARIAL).
     * Los autorizados pueden realizar operaciones pero no son dueños de la cuenta.
     * {@code null} o vacío para clientes PERSONAL.
     */
    private List<String> authorizedIds;

    /**
     * Número de transacciones por mes que no generan comisión adicional.
     * Al superar este límite, cada movimiento adicional cobra {@code transactionFee}.
     */
    private Integer freeTransactions;

    /**
     * Comisión cobrada por cada movimiento que excede {@code freeTransactions}.
     * Se usa {@link BigDecimal} para precisión financiera.
     */
    private BigDecimal transactionFee;

    /**
     * Contador de movimientos realizados en el período actual (mes en curso).
     * Se incrementa con cada depósito o retiro; se contrasta con {@code freeTransactions}
     * para determinar si aplica comisión.
     */
    private Integer movements;
}
