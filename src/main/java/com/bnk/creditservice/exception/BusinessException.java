package com.bnk.creditservice.exception;

/**
 * Excepción de negocio del microservicio de créditos.
 *
 * <p>Se lanza cuando se viola una regla de negocio (p. ej. el límite de 1 crédito
 * PERSONAL por cliente o un pago que excede el saldo pendiente). El
 * {@code GlobalExceptionHandler} la traduce a una respuesta HTTP 400.</p>
 *
 * @author BNK service-builder
 */
public class BusinessException extends RuntimeException {

    /**
     * Crea una excepción de negocio con el mensaje indicado.
     *
     * @param message descripción del error de negocio
     */
    public BusinessException(String message) {
        super(message);
    }
}
