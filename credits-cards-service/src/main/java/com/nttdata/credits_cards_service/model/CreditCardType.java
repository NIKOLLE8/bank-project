package com.nttdata.credits_cards_service.model;

/**
 * Tipos de tarjeta de crédito disponibles en el sistema bancario.
 *
 * <ul>
 *   <li><b>PERSONAL:</b> Tarjeta destinada a personas naturales</li>
 *   <li><b>BUSINESS:</b> Tarjeta destinada a personas jurídicas o empresas</li>
 * </ul>
 */
public enum CreditCardType {
    /** Tarjeta de crédito personal. */
    PERSONAL,
    /** Tarjeta de crédito empresarial. */
    BUSINESS
}
