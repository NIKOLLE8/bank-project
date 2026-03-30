package com.nttdata.accounts_service.model;

/**
 * AccountType - Tipo de producto bancario de cuenta.
 *
 * <p>Determina el conjunto de reglas de negocio aplicables a la cuenta
 * y el tipo concreto del campo {@code accountDetails} en {@link Account}.</p>
 */
public enum AccountType {
    /**
     * Cuenta de Ahorro.
     * Permite múltiples titulares solo para clientes PERSONAL.
     * Tiene un límite máximo de movimientos mensuales ({@code maxMovements})
     * y puede cobrar comisión por exceder el límite de transacciones gratuitas.
     * Detalles: {@link SavingsAccountDetails}.
     */
    SAVINGS,

    /**
     * Cuenta Corriente.
     * Permite múltiples cuentas por cliente PERSONAL y sin límite para EMPRESARIAL.
     * Tiene comisión de mantenimiento mensual ({@code maintenanceFee}).
     * Para clientes EMPRESARIAL admite titulares ({@code holdersIds}) y autorizados ({@code authorizedIds}).
     * Detalles: {@link CheckingAccountDetails}.
     */
    CHECKING,

    /**
     * Cuenta de Plazo Fijo (Depósito a Término).
     * Solo permite un movimiento (depósito o retiro) por mes,
     * en el día específico definido ({@code dayMovement}).
     * No distingue tipo de cliente.
     * Detalles: {@link FixedTermAccountDetails}.
     */
    FIXED_TERM
}
