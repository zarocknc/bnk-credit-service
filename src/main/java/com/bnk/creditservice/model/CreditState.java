package com.bnk.creditservice.model;

/**
 * Estado del crédito.
 *
 * <ul>
 *   <li>{@code ACTIVE} — crédito vigente con saldo pendiente (estado por defecto).</li>
 *   <li>{@code PAID} — crédito totalmente pagado ({@code remaining == 0}).</li>
 *   <li>{@code OVERDUE} — crédito vencido ({@code dueDate < hoy} y
 *       {@code remaining > 0}).</li>
 * </ul>
 *
 * @author BNK service-builder
 */
public enum CreditState {
    ACTIVE,
    PAID,
    OVERDUE
}
