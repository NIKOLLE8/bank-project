package com.nttdata.accounts_service.model;

/**
 * TransactionType - Tipo de movimiento financiero registrado en el historial de
 * transacciones.
 *
 * <p>
 * Clasifica la naturaleza de cada operación enviada al transactions-service
 * a través del {@code TransactionClient}. Permite filtrar y analizar el
 * historial
 * de movimientos por tipo de operación.
 * </p>
 */
public enum TransactionType {
    /**
     * Ingreso de dinero en la cuenta (e.g., depósito en ventanilla o transferencia
     * entrante).
     */
    DEPOSIT,

    /** Egreso de dinero de la cuenta (e.g., retiro en cajero o ventanilla). */
    WITHDRAWAL,

    /** Pago aplicado a un crédito o préstamo desde la cuenta. */
    CREDIT_PAYMENT,

    /**
     * Cargo realizado con tarjeta de crédito, debitado de los fondos de la cuenta.
     */
    CARD_CHARGE,

    /** Pago del saldo de una tarjeta de crédito desde la cuenta bancaria. */
    CARD_PAYMENT,

    /** Transferencia de dinero entre cuentas. */
    TRANSFER,
}
