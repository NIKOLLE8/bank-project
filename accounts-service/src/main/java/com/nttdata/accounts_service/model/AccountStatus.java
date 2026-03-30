package com.nttdata.accounts_service.model;

/**
 * AccountStatus - Estado operativo de una cuenta bancaria.
 *
 * <p>Controla qué operaciones puede realizar una cuenta en un momento dado.
 * Es usado en consultas de filtrado ({@code ?status=ACTIVE}) y en validaciones
 * de negocio previas a depósitos, retiros y transferencias.</p>
 */
public enum AccountStatus {
    /** La cuenta opera con normalidad y acepta depósitos, retiros y transferencias. */
    ACTIVE,

    /** La cuenta fue cerrada o desactivada; no realiza ni acepta operaciones financieras. */
    INACTIVE,

    /** La cuenta está suspendida temporalmente (e.g., por fraude o incumplimiento);
     *  no puede operar hasta que sea desbloqueada manualmente. */
    BLOCKED
}
