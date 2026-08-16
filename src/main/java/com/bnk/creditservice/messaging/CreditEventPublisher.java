package com.bnk.creditservice.messaging;

import com.bnk.creditservice.config.KafkaConfig;
import com.bnk.creditservice.model.Credit;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publicador de eventos de dominio del microservicio de créditos (Parte III).
 *
 * <p>Serializa el payload a JSON-String con {@link ObjectMapper} y lo envía vía
 * {@link KafkaTemplate} (clave {@code clientId}). El envío es no bloqueante: se ignora el
 * {@code CompletableFuture} resultante.</p>
 *
 * @author BNK event-builder
 */
@Component
@RequiredArgsConstructor
public class CreditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    /** Formato ISO {@code YYYY-MM-DD} para el campo {@code dueDate}. */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Publica el evento {@code bnk.credit.overdue} con el contrato
     * {@code {"creditId","clientId","dueDate"}}.
     *
     * @param credit crédito que acaba de ser marcado como {@code OVERDUE}
     */
    public void publishOverdue(Credit credit) {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("creditId", credit.getId());
        payload.put("clientId", credit.getClientId());
        payload.put("dueDate", credit.getDueDate().format(DATE_FORMATTER));
        try {
            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(KafkaConfig.CREDIT_OVERDUE_TOPIC, credit.getClientId(), json);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize bnk.credit.overdue event for credit {}",
                credit.getId(), e);
        }
    }
}
