package com.bnk.creditservice.dto;

import com.bnk.creditservice.model.CreditType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de entrada para crear un crédito ({@code POST /credits}).
 *
 * <p>Incluye {@code clientType} como scaffold de la Parte I: en lugar de llamar a
 * {@code bnk-client-service} para conocer el tipo del cliente, se exige que venga en el
 * cuerpo de la petición. En la Parte II este campo se reemplazará por la llamada real a
 * {@code GET /clients/{clientId}} vía WebClient.</p>
 *
 * @author BNK service-builder
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditCreateRequestDto {

    /** Identificador del cliente titular (obligatorio). */
    @NotBlank(message = "Client id is required")
    private String clientId;

    /**
     * Tipo del cliente (obligatorio). Scaffold de la Parte I; en la Parte II se obtendrá
     * desde bnk-client-service.
     */
    @NotNull(message = "Client type is required")
    private CreditType clientType;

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
}
