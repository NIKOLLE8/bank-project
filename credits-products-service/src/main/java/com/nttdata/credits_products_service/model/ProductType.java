package com.nttdata.credits_products_service.model;

/**
 * Tipos de productos bancarios utilizados para clasificar transacciones
 * dentro del {@code credits-products-service}.
 *
 * <ul>
 *   <li><b>ACCOUNT:</b> Cuenta bancaria (ahorros o corriente)</li>
 *   <li><b>CREDIT:</b> Producto de crédito (préstamo personal o empresarial)</li>
 *   <li><b>CREDIT_CARD:</b> Tarjeta de crédito</li>
 * </ul>
 */
public enum ProductType {
    /** Cuenta bancaria. */
    ACCOUNT,
    /** Producto de crédito. */
    CREDIT,
    /** Tarjeta de crédito. */
    CREDIT_CARD
}
