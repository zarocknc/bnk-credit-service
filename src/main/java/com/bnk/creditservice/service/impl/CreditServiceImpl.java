package com.bnk.creditservice.service.impl;

import com.bnk.creditservice.dto.CreditCreateRequestDto;
import com.bnk.creditservice.dto.UpdateBalanceDto;
import com.bnk.creditservice.exception.BusinessException;
import com.bnk.creditservice.messaging.CreditEventPublisher;
import com.bnk.creditservice.model.Credit;
import com.bnk.creditservice.model.CreditState;
import com.bnk.creditservice.model.CreditType;
import com.bnk.creditservice.repository.CreditRepository;
import com.bnk.creditservice.service.CreditService;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Implementación del {@link CreditService}.
 *
 * <p>Adapta los tipos Reactor del repositorio ({@code Mono}/{@code Flux}) a RxJava 3
 * ({@code Single}/{@code Flowable}/{@code Completable}) en la frontera repositorio
 * ↔ servicio:</p>
 *
 * <ul>
 *   <li>{@code Mono<T>} → {@code Single<T>}: {@code Single.fromPublisher(...)}</li>
 *   <li>{@code Flux<T>} → {@code Flowable<T>}: {@code Flowable.fromPublisher(...)}</li>
 *   <li>{@code Mono<Void>} → {@code Completable}: {@code Completable.fromPublisher(...)}</li>
 * </ul>
 *
 * <p><b>Reglas de negocio de la Parte I:</b></p>
 *
 * <ul>
 *   <li>Cliente PERSONAL → máximo 1 crédito PERSONAL (rechaza el segundo con 400).</li>
 *   <li>Cliente EMPRESARIAL → N créditos EMPRESARIALES (sin límite).</li>
 *   <li>Al pagar: se reduce {@code remaining}; si llega a 0 el crédito pasa a PAID.</li>
 * </ul>
 *
 * <p><b>TODOs Parte III (eventos Kafka):</b></p>
 *
 * <ul>
 *   <li>Al crear: emitir evento {@code CreditCreated}.</li>
 *   <li>Al quedar {@code remaining == 0}: emitir evento {@code CreditPaid}.</li>
 *   <li>Job programado que detecta vencidos ({@code dueDate < hoy && remaining > 0}):
 *       marcar {@code state = OVERDUE} y emitir {@code CreditOverdue} (lo consumen
 *       account-service / creditcard-service para bloquear nuevas adquisiciones).</li>
 * </ul>
 *
 * @author BNK service-builder
 */
@Service
@RequiredArgsConstructor
public class CreditServiceImpl implements CreditService {

    private final CreditRepository repository;
    private final CreditEventPublisher publisher;

    /**
     * {@inheritDoc}
     *
     * <p>TODO (Parte II): reemplazar {@code clientType} del DTO por la llamada real a
     * {@code GET /clients/{clientId}} vía WebClient para obtener el tipo del cliente.</p>
     *
     * <p><b>Regla Parte III:</b> un cliente con crédito {@code OVERDUE} no puede adquirir
     * nuevos productos; se rechaza con 400 antes de persistir.</p>
     */
    @Override
    public Single<Credit> create(CreditCreateRequestDto dto) {
        return Single.fromPublisher(
                repository.existsByClientIdAndState(dto.getClientId(), CreditState.OVERDUE))
            .flatMap(hasOverdue -> {
                if (hasOverdue) {
                    return Single.error(new BusinessException(
                        "Client has an overdue credit and cannot acquire new products"));
                }
                if (dto.getClientType() == CreditType.PERSONAL) {
                    return Single.fromPublisher(
                            repository.countByClientIdAndType(dto.getClientId(),
                                CreditType.PERSONAL))
                        .flatMap(count -> {
                            if (count >= 1) {
                                return Single.error(
                                    new BusinessException("Personal client: only 1 credit"));
                            }
                            return persist(dto);
                        });
                }
                // Cliente EMPRESARIAL: múltiples créditos permitidos en la Parte I.
                return persist(dto);
            });
    }

    /**
     * Construye y persiste el crédito a partir del DTO de creación.
     *
     * @param dto datos del crédito
     * @return {@code Single} con el crédito persistido
     */
    private Single<Credit> persist(CreditCreateRequestDto dto) {
        Credit credit = Credit.builder()
            .clientId(dto.getClientId())
            .type(dto.getType())
            .amount(dto.getAmount())
            .remaining(dto.getAmount())
            .dueDate(dto.getDueDate())
            .state(CreditState.ACTIVE)
            .build();
        // TODO (Parte III): emitir evento CreditCreated a Kafka.
        return Single.fromPublisher(repository.save(credit));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flowable<Credit> findAll() {
        return Flowable.fromPublisher(repository.findAll());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Flowable<Credit> findByClientId(String clientId) {
        return Flowable.fromPublisher(repository.findByClientId(clientId));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Cuando el repositorio devuelve vacío ({@code Mono.empty()}), RxJava emite un
     * {@link java.util.NoSuchElementException} que el {@code GlobalExceptionHandler}
     * traduce a un error HTTP 404.</p>
     */
    @Override
    public Single<Credit> findById(String id) {
        return Single.fromPublisher(repository.findById(id));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Preserva {@code remaining} y {@code state} (gestionados por el pago y por el
     * job de vencidos), sobreescribiendo solo {@code type}, {@code amount} y
     * {@code dueDate}.</p>
     */
    @Override
    public Single<Credit> update(String id, Credit changes) {
        return findById(id).flatMap(existing -> {
            existing.setType(changes.getType());
            existing.setAmount(changes.getAmount());
            existing.setDueDate(changes.getDueDate());
            return Single.fromPublisher(repository.save(existing));
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Completable delete(String id) {
        return Completable.fromPublisher(repository.deleteById(id));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Valida que el pago no exceda el saldo pendiente y que el crédito no esté ya
     * pagado. Si el nuevo saldo es cero, el crédito pasa a {@code PAID}.</p>
     */
    @Override
    public Single<Credit> updateBalance(String id, UpdateBalanceDto dto) {
        return findById(id).flatMap(existing -> {
            if (existing.getState() == CreditState.PAID) {
                return Single.error(new BusinessException("Credit is already paid"));
            }
            BigDecimal newRemaining = existing.getRemaining().subtract(dto.getAmount());
            if (newRemaining.compareTo(BigDecimal.ZERO) < 0) {
                return Single.error(new BusinessException("Payment exceeds remaining balance"));
            }
            existing.setRemaining(newRemaining);
            if (newRemaining.compareTo(BigDecimal.ZERO) == 0) {
                existing.setState(CreditState.PAID);
                // TODO (Parte III): emitir evento CreditPaid a Kafka.
            }
            return Single.fromPublisher(repository.save(existing));
        });
    }

    /**
     * {@inheritDoc}
     *
     * <p>Busca créditos {@code ACTIVE} con {@code dueDate < hoy}, filtra los que tienen
     * {@code remaining > 0}, los marca como {@code OVERDUE}, los persiste y publica el evento
     * {@code bnk.credit.overdue} por cada uno.</p>
     */
    @Override
    public Single<List<Credit>> markOverdue() {
        return Flowable.fromPublisher(
                repository.findByStateAndDueDateBefore(CreditState.ACTIVE, LocalDate.now()))
            .filter(credit -> credit.getRemaining().compareTo(BigDecimal.ZERO) > 0)
            .flatMapSingle(credit -> {
                credit.setState(CreditState.OVERDUE);
                return Single.fromPublisher(repository.save(credit))
                    .doOnSuccess(saved -> publisher.publishOverdue(saved));
            })
            .collectInto(new ArrayList<Credit>(), List::add);
    }
}
