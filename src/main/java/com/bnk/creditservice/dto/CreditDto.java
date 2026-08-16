package com.bnk.creditservice.dto;

import com.bnk.creditservice.model.Credit;
import com.bnk.creditservice.model.CreditType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de entrada para actualizar un crédito ({@code PUT /credits/{id}}).
 *
 * <p>Solo expone los campos mutables del crédito: {@code type}, {@code amount} y
 * {@code dueDate}. Los campos {@code remaining} y {@code state} no se modifican por
 * aquí; se gestionan a través de {@code PUT /credits/{id}/balance} y del job de vencidos
 * de la Parte III.</p>
 *
 * @author BNK service-builder
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditDto {

    /** Tipo de crédito (obligatorio). */
    @NotNull(message = "Credit type is required")
    private CreditType type;

    /** Monto total del crédito (obligatorio, positivo). */
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;

    /** Fecha de vencimiento (obligatoria, presente o futura). */
    @NotNull(message = "Due date is required")
    @FutureOrPresent(message = "Due date must be today or in the future")
    private LocalDate dueDate;

    /**
     * Convierte este DTO en una entidad {@link Credit} parcial (solo campos mutables,
     * sin {@code id}, {@code remaining} ni {@code state}).
     *
     * @return la entidad {@link Credit} equivalente
     */
    public Credit toEntity() {
        return Credit.builder()
            .type(type)
            .amount(amount)
            .dueDate(dueDate)
            .build();
    }
}
