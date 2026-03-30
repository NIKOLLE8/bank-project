package com.nttdata.customers_service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// @Data genera getters, setters, equals, hashCode y toString automáticamente
@Data
// @Builder genera un constructor con parámetros para cada campo
@Builder
// @NoArgsConstructor genera un constructor sin parámetros
@NoArgsConstructor
// @AllArgsConstructor genera un constructor con todos los parámetros
@AllArgsConstructor

/**
 * Representa un documento de identidad de un cliente.
 *
 * <p>Esta clase encapsula el tipo y número de un documento de identidad
 * utilizado para identificar a un cliente en el sistema bancario.</p>
 *
 * @see DocumentType
 */
public class CustomerDocument {
    private DocumentType type;
    private String number;
}
