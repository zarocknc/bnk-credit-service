package com.bnk.creditservice.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Documento Mongo que representa un crédito otorgado por el banco.
 *
 * <p>Colección: {@code db_credit.credits}. Los campos {@code createdAt} y
 * {@code updatedAt} se gestionan automáticamente por Spring Data Mongo Auditing
 * (habilitado en {@code config/MongoAuditingConfig}). El campo {@code remaining} inicia
 * con el mismo valor que {@code amount} y decrece a medida que llegan pagos; cuando
 * llega a cero el {@code state} pasa a {@code PAID}.</p>
 *
 * @author BNK service-builder
 */
@Document(collection = "credits")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Credit {

    /** Identificador único del crédito (asignado por Mongo). */
    @Id
    private String id;

    /** Identificador del cliente titular del crédito (referencia a {@code db_client}). */
    private String clientId;

    /** Tipo de crédito: PERSONAL o EMPRESARIAL. */
    private CreditType type;

    /** Monto total del crédito. */
    private BigDecimal amount;

    /** Saldo pendiente por pagar (inicia igual a {@code amount}). */
    private BigDecimal remaining;

    /** Fecha de vencimiento del crédito. */
    private LocalDate dueDate;

    /** Estado del crédito: ACTIVE (por defecto), PAID u OVERDUE. */
    private CreditState state;

    /** Fecha de creación (auto-gestionada). */
    @CreatedDate
    private Instant createdAt;

    /** Fecha de última modificación (auto-gestionada). */
    @LastModifiedDate
    private Instant updatedAt;
}
