package com.bnk.creditservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de entrada para reducir el saldo pendiente de un crédito
 * ({@code PUT /credits/{id}/balance}).
 *
 * <p>Representa el monto de un pago aplicado al crédito. Lo usa
 * {@code bnk-transaction-service} vía REST cuando se registra un pago.</p>
 *
 * @author BNK service-builder
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateBalanceDto {

    /** Monto del pago a aplicar (obligatorio, positivo). */
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;
}
