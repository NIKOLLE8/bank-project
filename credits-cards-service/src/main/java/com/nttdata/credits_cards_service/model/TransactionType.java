package com.nttdata.credits_cards_service.model;

/**
 * Tipos de transacciones bancarias utilizados en el {@code credits-cards-service}
 * para reportar operaciones al {@code transactions-service}.
 *
 * <ul>
 *   <li><b>DEPOSIT:</b> Depósito en cuenta</li>
 *   <li><b>WITHDRAWAL:</b> Retiro de cuenta</li>
 *   <li><b>CREDIT_PAYMENT:</b> Pago de cuota de crédito</li>
 *   <li><b>CARD_CHARGE:</b> Consumo realizado con tarjeta de crédito</li>
 *   <li><b>CARD_PAYMENT:</b> Pago de saldo de tarjeta de crédito</li>
 * </ul>
 */
public enum TransactionType {
    /** Depósito en cuenta bancaria. */
    DEPOSIT,
    /** Retiro de cuenta bancaria. */
    WITHDRAWAL,
    /** Pago de cuota de crédito. */
    CREDIT_PAYMENT,
    /** Consumo con tarjeta de crédito. */
    CARD_CHARGE,
    /** Pago de saldo de tarjeta de crédito. */
    CARD_PAYMENT
}
