package com.nttdata.credits_products_service.model;

/**
 * Tipos de crédito disponibles en el sistema bancario.
 *
 * <ul>
 *   <li><b>PERSONAL:</b> Crédito destinado a personas naturales. Un cliente
 *       personal solo puede tener un crédito de este tipo.</li>
 *   <li><b>BUSINESS:</b> Crédito destinado a personas jurídicas o empresas.
 *       Sin límite de cantidad por cliente empresarial.</li>
 * </ul>
 */
public enum CreditType {
    /** Crédito personal para personas naturales. */
    PERSONAL,
    /** Crédito empresarial para personas jurídicas. */
    BUSINESS
}
