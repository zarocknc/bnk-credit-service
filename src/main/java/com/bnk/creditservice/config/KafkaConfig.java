package com.bnk.creditservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declaración de los tópicos Kafka del microservicio de créditos (Parte III).
 *
 * <p>Cada tópico se declara con 1 partición y factor de replicación 1 (entorno de
 * desarrollo). El servicio:</p>
 *
 * <ul>
 *   <li>PRODUCE {@code bnk.credit.overdue} cuando un crédito vence (job programado o
 *       disparo manual {@code POST /credits/check-overdue}). Lo consumen
 *       account-service / creditcard-service para bloquear la adquisición de nuevos
 *       productos por clientes con deuda vencida.</li>
 * </ul>
 *
 * @author BNK event-builder
 */
@Configuration
public class KafkaConfig {

    /** Tópico producido: evento de crédito vencido (deuda vencida). */
    public static final String CREDIT_OVERDUE_TOPIC = "bnk.credit.overdue";

    /**
     * Tópico {@code bnk.credit.overdue}.
     *
     * @return definición del tópico
     */
    @Bean
    public NewTopic creditOverdueTopic() {
        return new NewTopic(CREDIT_OVERDUE_TOPIC, 1, (short) 1);
    }
}
