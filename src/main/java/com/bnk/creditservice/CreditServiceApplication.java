package com.bnk.creditservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Punto de entrada del microservicio <b>bnk-credit-service</b>.
 *
 * <p>Expone el CRUD reactivo de créditos de la plataforma BNK, con las reglas de
 * elegibilidad de la Parte I (1 crédito PERSONAL / N créditos EMPRESARIALES) y el
 * endpoint de pago que reduce el saldo pendiente. Es un servicio WebFlux (controladores
 * con {@code Mono}/{@code Flux}) con lógica de negocio en RxJava 3
 * ({@code Single}/{@code Flowable}/{@code Completable}) y persistencia en MongoDB
 * mediante {@code ReactiveMongoRepository}.</p>
 *
 * <p>El auditing de Mongo ({@code createdAt}/{@code updatedAt}) se habilita en la clase
 * {@code config/MongoAuditingConfig}, separada para no romper los slice tests
 * ({@code @WebFluxTest}).</p>
 *
 * <p>Corre en el puerto {@code 8083} (ver {@code application.yml}).</p>
 *
 * <p>Desde la Parte II se registra en Eureka para service discovery
 * (configuración en el {@code bnk-config-repo}).</p>
 *
 * @author BNK service-builder
 */
@EnableDiscoveryClient
@SpringBootApplication
public class CreditServiceApplication {

    /**
     * Método {@code main} que arranca la aplicación Spring Boot.
     *
     * @param args argumentos de línea de comandos (opcionales)
     */
    public static void main(String[] args) {
        SpringApplication.run(CreditServiceApplication.class, args);
    }
}
