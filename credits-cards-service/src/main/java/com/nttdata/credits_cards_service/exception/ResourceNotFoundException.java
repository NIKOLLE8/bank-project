package com.nttdata.credits_cards_service.exception;

/**
 * Excepción lanzada cuando una tarjeta de crédito o recurso solicitado
 * no existe en el sistema.
 *
 * <p>Se utiliza cuando una búsqueda por ID no retorna ningún resultado,
 * indicando que el recurso buscado no existe en la base de datos.
 *
 * <p>Resulta en una respuesta HTTP {@code 404 Not Found} cuando es
 * capturada por el {@link GlobalExceptionHandler}.
 *
 * @see GlobalExceptionHandler
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Construye una nueva excepción de recurso no encontrado con el mensaje indicado.
     *
     * @param message descripción del recurso no encontrado,
     *                que se incluirá en la respuesta de error al cliente
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
