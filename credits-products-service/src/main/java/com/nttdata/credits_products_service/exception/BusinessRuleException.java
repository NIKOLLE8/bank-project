package com.nttdata.credits_products_service.exception;

/**
 * Excepción lanzada cuando se viola una regla de negocio en el servicio de créditos.
 *
 * <p>Se utiliza para comunicar condiciones de error del dominio, como intentar
 * crear un crédito personal duplicado, realizar un pago que excede el saldo
 * o definir parámetros financieros inválidos.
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
     * @param message descripción detallada de la regla violada,
     *                que se incluirá en la respuesta de error al cliente
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
