package com.nttdata.transactions_service.model;

/**
 * Tipos de transacciones bancarias soportados por el sistema.
 *
 * <p>Define las categorías de operaciones que pueden realizarse sobre
 * los productos bancarios (cuentas, créditos y tarjetas de crédito).
 *
 * <ul>
 *   <li><b>DEPOSIT:</b> Depósito de dinero en una cuenta bancaria</li>
 *   <li><b>WITHDRAWAL:</b> Retiro de dinero de una cuenta bancaria</li>
 *   <li><b>CARD_PAYMENT:</b> Pago de saldo de una tarjeta de crédito</li>
 *   <li><b>CARD_CHARGE:</b> Consumo o cargo realizado con una tarjeta de crédito</li>
 *   <li><b>CREDIT_PAYMENT:</b> Pago de cuota de un crédito</li>
 * </ul>
 */
public enum TransactionType {

    /** Depósito de dinero en una cuenta bancaria. */
    DEPOSIT,

    /** Retiro de dinero de una cuenta bancaria. */
    WITHDRAWAL,

    /** Pago de saldo adeudado en una tarjeta de crédito. */
    CARD_PAYMENT,

    /** Consumo o cargo realizado con una tarjeta de crédito. */
    CARD_CHARGE,

    /** Pago de cuota de un producto de crédito. */
    CREDIT_PAYMENT,

    /** Transferencia de dinero entre cuentas bancarias. */
    TRANSFER,
}
