package com.nttdata.customers_service.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Manejador global de excepciones para el servicio de clientes.
 *
 * <p>Intercepta las excepciones lanzadas por cualquier controlador REST y las
 * transforma en respuestas HTTP estructuradas con información legible para el
 * cliente de la API. Utiliza {@code @RestControllerAdvice} para aplicarse
 * de forma global a todos los controladores.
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
     * <p>Se lanza cuando se incumple una regla de negocio, como intentar
     * crear un cliente con un documento duplicado o con datos inválidos.
     *
     * @param ex la excepción de regla de negocio capturada
     * @return {@link ResponseEntity} con estado HTTP 400 y el detalle del error
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRule(BusinessRuleException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Maneja las excepciones de tipo {@link ResourceNotFoundException}.
     *
     * <p>Se lanza cuando no se encuentra un cliente por ID o número de documento.
     *
     * @param ex la excepción de recurso no encontrado capturada
     * @return {@link ResponseEntity} con estado HTTP 404 y el detalle del error
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Maneja cualquier excepción no controlada que no tenga un handler específico.
     *
     * <p>Actúa como fallback de seguridad para evitar exponer detalles internos
     * del sistema. Retorna un mensaje genérico con estado HTTP 500.
     *
     * @param ex la excepción genérica capturada
     * @return {@link ResponseEntity} con estado HTTP 500 y mensaje genérico
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected internal server error.");
    }

    /**
     * Construye el cuerpo estándar de la respuesta de error.
     *
     * <p>Compone un mapa con los campos {@code timestamp}, {@code status},
     * {@code error} y {@code message} para uniformizar todas las respuestas de error.
     *
     * @param status  código de estado HTTP de la respuesta
     * @param message descripción del error a incluir en la respuesta
     * @return {@link ResponseEntity} con el cuerpo de error construido
     */
    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
