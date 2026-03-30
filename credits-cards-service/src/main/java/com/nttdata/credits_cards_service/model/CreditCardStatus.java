package com.nttdata.credits_cards_service.model;

/**
 * Estados posibles de una tarjeta de crédito en el sistema bancario.
 *
 * <ul>
 *   <li><b>ACTIVE:</b> Tarjeta operativa, permite cargos y pagos</li>
 *   <li><b>INACTIVE:</b> Tarjeta desactivada (soft delete), no permite operaciones</li>
 *   <li><b>BLOCKED:</b> Tarjeta bloqueada temporalmente; permite pagos pero no nuevos cargos</li>
 * </ul>
 */
public enum CreditCardStatus {
    /** Tarjeta activa y operativa. */
    ACTIVE,
    /** Tarjeta inactiva (soft delete). */
    INACTIVE,
    /** Tarjeta bloqueada temporalmente. */
    BLOCKED
}
