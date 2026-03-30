package com.nttdata.credits_products_service.model;

/**
 * Tipos de transacciones bancarias utilizados en el {@code credits-products-service}
 * para registrar los movimientos en el {@code transactions-service}.
 *
 * <ul>
 *   <li><b>DEPOSIT:</b> Depósito de dinero en una cuenta bancaria</li>
 *   <li><b>WITHDRAWAL:</b> Retiro de dinero de una cuenta bancaria</li>
 *   <li><b>CREDIT_PAYMENT:</b> Pago de cuota de un crédito</li>
 *   <li><b>CARD_CHARGE:</b> Consumo realizado con una tarjeta de crédito</li>
 *   <li><b>CARD_PAYMENT:</b> Pago de saldo de una tarjeta de crédito</li>
 * </ul>
 */
public enum TransactionType {
    /** Depósito en cuenta bancaria. */
    DEPOSIT,
    /** Retiro de cuenta bancaria. */
    WITHDRAWAL,
    /** Pago de cuota de un crédito. */
    CREDIT_PAYMENT,
    /** Consumo con tarjeta de crédito. */
    CARD_CHARGE,
    /** Pago de saldo de tarjeta de crédito. */
    CARD_PAYMENT
}
