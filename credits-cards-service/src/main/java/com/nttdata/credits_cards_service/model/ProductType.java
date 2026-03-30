package com.nttdata.credits_cards_service.model;

/**
 * Tipos de productos bancarios usados para clasificar transacciones
 * dentro del {@code credits-cards-service}.
 *
 * <ul>
 *   <li><b>ACCOUNT:</b> Cuenta bancaria</li>
 *   <li><b>CREDIT:</b> Producto de crédito</li>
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
