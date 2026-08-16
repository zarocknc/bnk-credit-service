package com.bnk.creditservice.service;

import com.bnk.creditservice.dto.CreditCreateRequestDto;
import com.bnk.creditservice.dto.UpdateBalanceDto;
import com.bnk.creditservice.model.Credit;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.util.List;

/**
 * Contrato del servicio de créditos (capa de negocio en RxJava 3).
 *
 * <p>Los métodos devuelven tipos reactivos de RxJava ({@code Single}/{@code Flowable}/
 * {@code Completable}). Los adaptadores hacia/desde Reactor se aplican en la frontera
 * con el repositorio (dentro de la implementación) y con el controlador.</p>
 *
 * @author BNK service-builder
 */
public interface CreditService {

    /**
     * Crea un nuevo crédito aplicando las reglas de elegibilidad de la Parte I
     * (1 crédito PERSONAL / N créditos EMPRESARIALES).
     *
     * @param dto datos del crédito a crear (incluye {@code clientType} en la Parte I)
     * @return {@code Single} con el crédito persistido, o error de negocio (400)
     */
    Single<Credit> create(CreditCreateRequestDto dto);

    /**
     * Lista todos los créditos.
     *
     * @return {@code Flowable} con todos los créditos
     */
    Flowable<Credit> findAll();

    /**
     * Lista los créditos de un cliente.
     *
     * @param clientId identificador del cliente
     * @return {@code Flowable} con los créditos del cliente
     */
    Flowable<Credit> findByClientId(String clientId);

    /**
     * Busca un crédito por id.
     *
     * @param id identificador del crédito
     * @return {@code Single} con el crédito, o error 404 si no existe
     */
    Single<Credit> findById(String id);

    /**
     * Actualiza los campos mutables de un crédito existente.
     *
     * @param id identificador del crédito
     * @param credit datos nuevos (solo {@code type}, {@code amount} y {@code dueDate})
     * @return {@code Single} con el crédito actualizado, o error 404 si no existe
     */
    Single<Credit> update(String id, Credit credit);

    /**
     * Elimina un crédito por id.
     *
     * @param id identificador del crédito
     * @return {@code Completable} que completa cuando se elimina
     */
    Completable delete(String id);

    /**
     * Reduce el saldo pendiente del crédito al recibir un pago.
     *
     * @param id identificador del crédito
     * @param dto monto del pago a aplicar
     * @return {@code Single} con el crédito actualizado (o {@code PAID} si llega a cero)
     */
    Single<Credit> updateBalance(String id, UpdateBalanceDto dto);

    /**
     * Detecta y marca los créditos vencidos (Parte III).
     *
     * <p>Busca los créditos {@code ACTIVE} con {@code dueDate < hoy} y
     * {@code remaining > 0}, los marca como {@code OVERDUE}, los persiste y publica el
     * evento {@code bnk.credit.overdue}.</p>
     *
     * @return {@code Single} con la lista de créditos marcados como vencidos
     */
    Single<List<Credit>> markOverdue();
}
