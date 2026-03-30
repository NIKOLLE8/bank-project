package com.nttdata.credits_products_service.model;

/**
 * Estados posibles de un producto de crédito en el sistema bancario.
 *
 * <ul>
 *   <li><b>ACTIVE:</b> Crédito vigente, con saldo pendiente de pago</li>
 *   <li><b>INACTIVE:</b> Crédito cancelado o pagado completamente (soft delete)</li>
 * </ul>
 */
public enum CreditStatus {
    /** Crédito activo y vigente. */
    ACTIVE,
    /** Crédito inactivo, cancelado o liquidado. */
    INACTIVE,
}
