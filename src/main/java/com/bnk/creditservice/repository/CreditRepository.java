package com.bnk.creditservice.repository;

import com.bnk.creditservice.model.Credit;
import com.bnk.creditservice.model.CreditState;
import com.bnk.creditservice.model.CreditType;
import java.time.LocalDate;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Repositorio reactivo de {@link Credit}.
 *
 * <p>Hereda los métodos CRUD derivados de {@link ReactiveMongoRepository} y añade
 * consultas derivadas (sin {@code @Query}):</p>
 *
 * <ul>
 *   <li>{@link #countByClientIdAndType(String, CreditType)} — cuenta los créditos de un
 *       cliente de un tipo dado (devuelve {@code Mono<Long>} por ser repositorio
 *       reactivo).</li>
 *   <li>{@link #findByClientId(String)} — lista los créditos de un cliente.</li>
 *   <li>{@link #findByStateAndDueDateBefore(CreditState, LocalDate)} — créditos en un
 *       estado dado vencidos antes de una fecha (para el job de vencidos).</li>
 *   <li>{@link #existsByClientIdAndState(String, CreditState)} — indica si el cliente
 *       tiene un crédito en un estado dado (para bloquear nuevas adquisiciones).</li>
 * </ul>
 *
 * @author BNK service-builder
 */
public interface CreditRepository extends ReactiveMongoRepository<Credit, String> {

    /**
     * Cuenta los créditos de un cliente de un tipo determinado.
     *
     * @param clientId identificador del cliente
     * @param type tipo de crédito
     * @return {@code Mono<Long>} con la cantidad de créditos
     */
    Mono<Long> countByClientIdAndType(String clientId, CreditType type);

    /**
     * Lista los créditos de un cliente.
     *
     * @param clientId identificador del cliente
     * @return {@code Flux<Credit>} con los créditos del cliente
     */
    Flux<Credit> findByClientId(String clientId);

    /**
     * Lista los créditos en un estado dado cuya fecha de vencimiento es anterior a la
     * fecha indicada.
     *
     * @param state estado del crédito
     * @param date fecha límite (exclusiva)
     * @return {@code Flux<Credit>} con los créditos vencidos en ese estado
     */
    Flux<Credit> findByStateAndDueDateBefore(CreditState state, LocalDate date);

    /**
     * Indica si existe al menos un crédito de un cliente en un estado dado.
     *
     * @param clientId identificador del cliente
     * @param state estado del crédito
     * @return {@code Mono<Boolean>} {@code true} si existe al menos uno
     */
    Mono<Boolean> existsByClientIdAndState(String clientId, CreditState state);
}
