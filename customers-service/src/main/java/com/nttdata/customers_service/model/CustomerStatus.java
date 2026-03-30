package com.nttdata.customers_service.model;

/**
 * Estados posibles de un cliente en el sistema bancario.
 *
 * <p>Esta enumeración define los diferentes estados en los que puede encontrarse
 * un cliente, reflejando su situación actual en el sistema.</p>
 *
 * <ul>
 *   <li><b>ACTIVE:</b> Cliente activo y habilitado para operar</li>
 *   <li><b>INACTIVE:</b> Cliente inactivo, puede requerir reactivación</li>
 *   <li><b>BLOCKED:</b> Cliente bloqueado, no puede realizar operaciones</li>
 * </ul>
 */
public enum CustomerStatus {
    ACTIVE,
    INACTIVE,
    BLOCKED,
}
