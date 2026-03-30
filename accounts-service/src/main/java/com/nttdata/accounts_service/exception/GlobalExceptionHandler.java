package com.nttdata.accounts_service.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * GlobalExceptionHandler - Manejador centralizado de excepciones para el accounts-service.
 *
 * <p>Intercepta las excepciones lanzadas en cualquier parte del flujo de la aplicación
 * (controladores, servicios, validadores) y las transforma en respuestas HTTP estructuradas
 * con un cuerpo JSON consistente, evitando que el stack trace sea expuesto al cliente.</p>
 *
 * <p>Estructura JSON de la respuesta de error:</p>
 * <pre>
 * {
 *   "timestamp": "2025-03-26T19:00:00",
 *   "status":    400,
 *   "error":     "Bad Request",
 *   "message":   "Descripción del error"
 * }
 * </pre>
 *
 * <p>Extiende su alcance a todos los {@code @RestController} del servicio gracias a
 * {@code @RestControllerAdvice}, sin necesidad de duplicar el manejo de errores
 * en cada controlador individualmente.</p>
 */

// @RestControllerAdvice: Combina @ControllerAdvice y @ResponseBody.
// Actúa como un interceptor global que se aplica a todos los @RestController del contexto.
// Permite definir en un solo lugar cómo manejar cada tipo de excepción.
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Maneja las excepciones de tipo {@link BusinessRuleException}.
     *
     * <p>Se activa cuando una operación viola una regla de negocio del dominio,
     * como límites de cuentas por tipo de cliente o balances insuficientes.
     * Retorna HTTP 400 (Bad Request) indicando que la solicitud es semánticamente incorrecta.</p>
     *
     * @param ex Excepción capturada con el mensaje descriptivo de la regla violada.
     * @return {@code ResponseEntity} con estado 400 y cuerpo JSON estandarizado.
     */
    // @ExceptionHandler: Registra este método como manejador para el tipo de excepción indicado.
    // Spring lo invoca automáticamente cuando se lanza BusinessRuleException en cualquier controlador.
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRule(
            BusinessRuleException ex) {
        // Delega la construcción de la respuesta al método utilitario buildResponse
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Maneja las excepciones de tipo {@link ResourceNotFoundException}.
     *
     * <p>Se activa cuando se intenta acceder a un recurso (cuenta, cliente, etc.)
     * que no existe en la base de datos. Retorna HTTP 404 (Not Found).</p>
     *
     * @param ex Excepción capturada con el mensaje indicando qué recurso no fue encontrado.
     * @return {@code ResponseEntity} con estado 404 y cuerpo JSON estandarizado.
     */
    // @ExceptionHandler: Captura específicamente ResourceNotFoundException.
    // Permite separar la lógica de respuesta por tipo de error sin condicionales.
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            ResourceNotFoundException ex) {
        // Delega la construcción de la respuesta al método utilitario buildResponse
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Construye el cuerpo estándar de la respuesta de error.
     *
     * <p>Centraliza la creación del mapa JSON de error, garantizando que todas las
     * respuestas de error del servicio tengan el mismo formato, independientemente
     * del tipo de excepción que las originó.</p>
     *
     * @param status  Código de estado HTTP a retornar (e.g., 400, 404).
     * @param message Mensaje descriptivo del error a incluir en la respuesta.
     * @return {@code ResponseEntity<Map<String, Object>>} con el cuerpo y estado HTTP indicados.
     */
    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status, String message) {

        // HashMap mutable para construir el cuerpo de la respuesta campo a campo
        Map<String, Object> body = new HashMap<>();

        // Marca temporal del momento en que ocurrió el error (útil para correlación de logs)
        body.put("timestamp", LocalDateTime.now());

        // Valor numérico del código HTTP (e.g., 400, 404) para facilitar el procesamiento en el cliente
        body.put("status", status.value());

        // Frase estándar del código HTTP (e.g., "Bad Request", "Not Found")
        body.put("error", status.getReasonPhrase());

        // Mensaje descriptivo proveniente de la excepción, legible para el consumidor de la API
        body.put("message", message);

        // Ensambla el ResponseEntity con el cuerpo construido y el estado HTTP correspondiente
        return ResponseEntity.status(status).body(body);
    }
}
