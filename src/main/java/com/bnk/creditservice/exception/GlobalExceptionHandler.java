package com.bnk.creditservice.exception;

import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Manejador global de excepciones del microservicio de créditos.
 *
 * <p>Traduce las excepciones de negocio y de recurso no encontrado a respuestas HTTP
 * coherentes (formato RFC 7807 {@code ProblemDetail}):</p>
 *
 * <ul>
 *   <li>{@link BusinessException} → {@code 400 Bad Request}.</li>
 *   <li>{@link NoSuchElementException} → {@code 404 Not Found} (recurso inexistente).</li>
 * </ul>
 *
 * @author BNK service-builder
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Maneja las violaciones de reglas de negocio.
     *
     * @param ex excepción de negocio
     * @return respuesta {@code 400} con el detalle del error
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusiness(BusinessException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
            ex.getMessage());
        problem.setTitle("Business rule violation");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    /**
     * Maneja los recursos no encontrados.
     *
     * @param ex excepción de recurso no encontrado
     * @return respuesta {@code 404} con el detalle del error
     */
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(NoSuchElementException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
            "Resource not found");
        problem.setTitle("Not found");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }
}
