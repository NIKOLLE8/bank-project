package com.nttdata.transactions_service.exception;

/**
 * Excepción lanzada cuando una transacción o recurso solicitado no se encuentra
 * en el sistema.
 *
 * <p>Se utiliza cuando una consulta por ID no retorna ningún resultado,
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
     * @param message descripción del recurso que no fue encontrado,
     *                que se incluirá en la respuesta de error al cliente
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
