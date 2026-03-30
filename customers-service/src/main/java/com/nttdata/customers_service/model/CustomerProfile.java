package com.nttdata.customers_service.model;

/**
 * Perfiles de clientes soportados por el servicio de clientes.
 *
 * <p>Esta enumeración define las categorías de perfiles que pueden ser
 * utilizados para identificar a los clientes en el sistema bancario.</p>
 *
 * <ul>
 *   <li><b>NORMAL:</b> Cliente normal</li>
 *   <li><b>VIP:</b> Cliente VIP</li>
 *   <li><b>PYME:</b> Cliente PYME</li>
 * </ul>
 */
public enum CustomerProfile {
    NORMAL,
    VIP,
    PYME
}
