package com.nttdata.credits_cards_service.exception;

/**
 * Excepción lanzada cuando se viola una regla de negocio en el servicio
 * de tarjetas de crédito.
 *
 * <p>Se utiliza para comunicar condiciones de error del dominio, como intentar
 * realizar un cargo que excede el crédito disponible, o modificar el estado
 * de una tarjeta de forma inválida.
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
     * @param message descripción de la regla violada,
     *                que se incluirá en la respuesta de error al cliente
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
