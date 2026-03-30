package com.nttdata.customers_service.model;

/**
 * Tipos de documentos de identidad soportados por el servicio de clientes.
 *
 * <p>Esta enumeración define las categorías de documentos que pueden ser
 * utilizados para identificar a los clientes en el sistema bancario.
 *
 * <ul>
 *   <li><b>DNI:</b> Documento Nacional de Identidad (Perú)</li>
 *   <li><b>PASSPORT:</b> Pasaporte</li>
 *   <li><b>CE:</b> Carnet de Extranjería</li>
 *   <li><b>RUC:</b> Registro Único de Contribuyentes (Perú)</li>
 * </ul>
 */
public enum DocumentType {
    DNI,
    PASSPORT,
    CE,
    RUC
}
