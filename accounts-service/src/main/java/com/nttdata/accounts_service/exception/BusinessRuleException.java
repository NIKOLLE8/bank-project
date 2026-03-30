package com.nttdata.accounts_service.exception;

/**
 * BusinessRuleException - Excepción de negocio para violaciones de reglas del dominio.
 *
 * <p>Se lanza cuando una operación infringe una regla de negocio definida
 * en el accounts-service, por ejemplo:</p>
 * <ul>
 *   <li>Un cliente PERSONAL intenta abrir más de una cuenta de ahorro.</li>
 *   <li>Un cliente EMPRESARIAL intenta abrir una cuenta de tipo no permitido.</li>
 *   <li>Se intenta realizar un retiro mayor al saldo disponible.</li>
 * </ul>
 *
 * <p>Al extender {@link RuntimeException}, no requiere ser declarada
 * en la firma de los métodos ({@code throws}), lo que simplifica el código
 * en los servicios. Es capturada globalmente por {@link GlobalExceptionHandler},
 * que la convierte en una respuesta HTTP 400 (Bad Request).</p>
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * Construye una nueva excepción de regla de negocio con el mensaje descriptivo dado.
     *
     * <p>El mensaje debe comunicar claramente qué regla fue violada,
     * ya que se devuelve directamente en el cuerpo de la respuesta HTTP al cliente.</p>
     *
     * @param message Descripción detallada de la regla de negocio incumplida.
     */
    public BusinessRuleException(String message) {
        // Propaga el mensaje a RuntimeException para que esté disponible en ex.getMessage()
        // y sea incluido en la respuesta de error por el GlobalExceptionHandler.
        super(message);
    }
}
