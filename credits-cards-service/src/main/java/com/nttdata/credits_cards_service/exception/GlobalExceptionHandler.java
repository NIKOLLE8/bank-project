package com.nttdata.credits_cards_service.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Manejador global de excepciones para el servicio de tarjetas de crédito.
 *
 * <p>Intercepta las excepciones lanzadas por los controladores REST y las
 * transforma en respuestas HTTP estructuradas con información legible para
 * el cliente de la API.
 *
 * <p>Estructura de la respuesta de error:
 * <pre>
 * {
 *   "timestamp": "2024-01-01T12:00:00",
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "Descripción del error"
 * }
 * </pre>
 *
 * @see BusinessRuleException
 * @see ResourceNotFoundException
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Maneja las excepciones de tipo {@link BusinessRuleException}.
     *
     * <p>Lanzada cuando se viola una regla de negocio (cargo inválido,
     * estado no permitido, etc.).
     *
     * @param ex la excepción capturada
     * @return {@link ResponseEntity} con estado HTTP 400 y el detalle del error
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRule(
            BusinessRuleException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Maneja las excepciones de tipo {@link ResourceNotFoundException}.
     *
     * <p>Lanzada cuando no se encuentra una tarjeta de crédito con el ID indicado.
     *
     * @param ex la excepción capturada
     * @return {@link ResponseEntity} con estado HTTP 404 y el detalle del error
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            ResourceNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Construye el cuerpo estándar de la respuesta de error con los campos
     * {@code timestamp}, {@code status}, {@code error} y {@code message}.
     *
     * @param status  código de estado HTTP
     * @param message descripción del error
     * @return {@link ResponseEntity} con el cuerpo de error construido
     */
    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
