package com.bnk.creditservice.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Habilita el auditing de MongoDB (llenado automático de {@code @CreatedDate} y
 * {@code @LastModifiedDate}) en una clase de configuración separada.
 *
 * <p>Se evita anotar la clase principal con {@link EnableMongoAuditing} para no romper
 * los slice tests ({@code @WebFluxTest}), que no cargan la infraestructura de Mongo
 * (bean {@code mongoMappingContext}).</p>
 *
 * @author BNK service-builder
 */
@Configuration
@EnableMongoAuditing
public class MongoAuditingConfig {
}
