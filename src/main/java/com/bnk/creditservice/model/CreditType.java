package com.bnk.creditservice.model;

/**
 * Tipo de crédito.
 *
 * <ul>
 *   <li>{@code PERSONAL} — crédito para persona natural.</li>
 *   <li>{@code EMPRESARIAL} — crédito para persona jurídica / empresa.</li>
 * </ul>
 *
 * <p>En la Parte I el {@code CreditType} se reutiliza también como tipo de cliente
 * ({@code clientType}) dentro del {@code CreditCreateRequestDto}, a la espera de que la
 * Parte II lo reemplace por la llamada real a {@code GET /clients/{clientId}}.</p>
 *
 * @author BNK service-builder
 */
public enum CreditType {
    PERSONAL,
    EMPRESARIAL
}
