package com.nttdata.transactions_service.model;

/**
 * Tipos de productos bancarios sobre los que pueden registrarse transacciones.
 *
 * <p>Permite clasificar cada transacción según la naturaleza del producto
 * financiero al que pertenece.
 *
 * <ul>
 *   <li><b>ACCOUNT:</b> Cuenta bancaria (ahorros o corriente)</li>
 *   <li><b>CREDIT_CARD:</b> Tarjeta de crédito</li>
 *   <li><b>CREDIT:</b> Producto de crédito (préstamo personal o empresarial)</li>
 * </ul>
 */
public enum ProductType {

    /** Cuenta bancaria de ahorros o corriente. */
    ACCOUNT,

    /** Tarjeta de crédito. */
    CREDIT_CARD,

    /** Producto de crédito (préstamo). */
    CREDIT
}
