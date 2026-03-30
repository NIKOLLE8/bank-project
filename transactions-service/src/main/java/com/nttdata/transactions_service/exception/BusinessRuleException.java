package com.nttdata.transactions_service.exception;

/**
 * Excepción lanzada cuando se viola una regla de negocio en el servicio de transacciones.
 *
 * <p>Se utiliza para comunicar condiciones de error relacionadas con la lógica
 * del dominio, como intentar realizar una transacción inválida o con datos
 * inconsistentes.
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
