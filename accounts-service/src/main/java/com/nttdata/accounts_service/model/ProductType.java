package com.nttdata.accounts_service.model;

/**
 * ProductType - Categoría de producto financiero utilizada para registrar transacciones.
 *
 * <p>Identifica a qué tipo de producto bancario pertenece una transacción registrada
 * en el {@code TransactionClient}. Permite al transactions-service clasificar
 * el historial de movimientos por categoría de producto.</p>
 */
public enum ProductType {
    /** Transacción asociada a una cuenta bancaria (ahorro, corriente o plazo fijo). */
    ACCOUNT,

    /** Transacción asociada a un crédito (préstamo personal o empresarial). */
    CREDIT,

    /** Transacción asociada a una tarjeta de crédito (cargo o pago). */
    CREDIT_CARD
}
