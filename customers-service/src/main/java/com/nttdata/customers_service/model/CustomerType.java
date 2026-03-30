package com.nttdata.customers_service.model;

/**
 * Tipos de documentos de identidad soportados por el servicio de clientes.
 * 
 * <p>Esta enumeración define las categorías de documentos que pueden ser
 * utilizados para identificar a los clientes en el sistema bancario.
 *
 * <ul>
 *   <li><b>PERSONAL:</b> Cliente persona natural</li>
 *   <li><b>BUSINESS:</b> Cliente persona jurídica</li>
 * </ul>
 */
public enum CustomerType {
    PERSONAL,
    BUSINESS
}
