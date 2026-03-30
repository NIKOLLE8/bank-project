package com.nttdata.customers_service.exception;

/**
 * Excepción lanzada cuando se viola una regla de negocio en el sistema.
 *
 * <p>Se utiliza para comunicar condiciones de error relacionadas con
 * la lógica del dominio, como intentar crear un cliente con un número
 * de documento ya existente, o asignar un tipo de documento incompatible
 * con el tipo de cliente.
 *
 * <p>Resulta en una respuesta HTTP {@code 400 Bad Request} cuando es
 * capturada por el {@link GlobalExceptionHandler}.
 *
 * @see GlobalExceptionHandler
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * Construye una nueva excepción de regla de negocio con el mensaje indicado.
     *
     * @param message descripción detallada de la regla de negocio violada,
     *                que se incluirá en la respuesta de error al cliente
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
