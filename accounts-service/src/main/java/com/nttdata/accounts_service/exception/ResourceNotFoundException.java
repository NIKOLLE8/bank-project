package com.nttdata.accounts_service.exception;

/**
 * ResourceNotFoundException - Excepción para recursos no encontrados en la base de datos.
 *
 * <p>Se lanza cuando una operación busca un recurso por ID u otro criterio
 * y no lo encuentra en la fuente de datos. Ejemplos comunes:</p>
 * <ul>
 *   <li>Consultar una cuenta que no existe ({@code GET /api/accounts/{id}}).</li>
 *   <li>Intentar actualizar o eliminar una cuenta inexistente.</li>
 *   <li>Realizar un depósito/retiro sobre una cuenta que no está registrada.</li>
 * </ul>
 *
 * <p>Al extender {@link RuntimeException}, no requiere declaración en la firma
 * de los métodos. Es interceptada por {@link GlobalExceptionHandler}, que la transforma
 * en una respuesta HTTP 404 (Not Found) con un cuerpo JSON estandarizado.</p>
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Construye una nueva excepción de recurso no encontrado con el mensaje descriptivo dado.
     *
     * <p>El mensaje debe identificar claramente qué recurso no fue encontrado
     * (e.g., "Account not found with id: abc123"), ya que se incluye directamente
     * en la respuesta HTTP enviada al cliente.</p>
     *
     * @param message Descripción detallada del recurso no encontrado.
     */
    public ResourceNotFoundException(String message) {
        // Propaga el mensaje a RuntimeException para que esté disponible en ex.getMessage()
        // y sea incluido en la respuesta de error por el GlobalExceptionHandler.
        super(message);
    }
}
