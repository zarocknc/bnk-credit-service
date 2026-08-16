package com.bnk.creditservice.controller;

import com.bnk.creditservice.dto.CreditCreateRequestDto;
import com.bnk.creditservice.dto.CreditDto;
import com.bnk.creditservice.dto.UpdateBalanceDto;
import com.bnk.creditservice.model.Credit;
import com.bnk.creditservice.service.CreditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Controlador REST reactivo del recurso {@code /credits}.
 *
 * <p>Expone el CRUD de créditos más el filtro por cliente y el endpoint de pago. Devuelve
 * únicamente tipos Reactor ({@code Mono}/{@code Flux}); la conversión desde RxJava
 * (servicio) se hace aquí con los adaptadores {@code Mono.from(single.toFlowable())} y
 * {@code Flux.from(flowable)}.</p>
 *
 * @author BNK service-builder
 */
@RestController
@RequestMapping("/credits")
@RequiredArgsConstructor
@Tag(name = "Credits", description = "CRUD y pagos de créditos del banco BNK")
public class CreditController {

    private final CreditService service;

    /**
     * Crea un nuevo crédito (valida elegibilidad: 1 PERSONAL / N EMPRESARIAL).
     *
     * @param dto datos del crédito (incluye {@code clientType} en la Parte I)
     * @return {@code 201 Created} con el crédito persistido y cabecera {@code Location}
     */
    @PostMapping
    @Operation(summary = "Crear un crédito",
        description = "Registra un crédito validando las reglas de elegibilidad")
    public Mono<ResponseEntity<Credit>> create(
        @Valid @RequestBody CreditCreateRequestDto dto) {
        return Mono.from(service.create(dto).toFlowable())
            .map(saved -> ResponseEntity
                .created(URI.create("/credits/" + saved.getId()))
                .body(saved));
    }

    /**
     * Lista todos los créditos, o filtra por cliente si se pasa {@code clientId}.
     *
     * @param clientId identificador opcional del cliente
     * @return {@code 200 OK} con la lista de créditos
     */
    @GetMapping
    @Operation(summary = "Listar créditos",
        description = "Devuelve todos los créditos, o los de un cliente si se pasa clientId")
    public Flux<Credit> findAll(@RequestParam(required = false) String clientId) {
        if (clientId == null || clientId.isBlank()) {
            return Flux.from(service.findAll());
        }
        return Flux.from(service.findByClientId(clientId));
    }

    /**
     * Busca un crédito por id.
     *
     * @param id identificador del crédito
     * @return {@code 200 OK} con el crédito, o {@code 404 Not Found} si no existe
     */
    @GetMapping("/{id}")
    @Operation(summary = "Buscar crédito por id", description = "Devuelve 404 si no existe")
    public Mono<Credit> findById(@PathVariable String id) {
        return Mono.from(service.findById(id).toFlowable());
    }

    /**
     * Actualiza los campos mutables de un crédito existente.
     *
     * @param id identificador del crédito
     * @param dto datos nuevos (type, amount, dueDate)
     * @return {@code 200 OK} con el crédito actualizado, o {@code 404 Not Found}
     */
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar crédito",
        description = "Actualiza un crédito; 404 si no existe")
    public Mono<Credit> update(@PathVariable String id, @Valid @RequestBody CreditDto dto) {
        return Mono.from(service.update(id, dto.toEntity()).toFlowable());
    }

    /**
     * Elimina un crédito.
     *
     * @param id identificador del crédito
     * @return {@code 204 No Content}
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar crédito", description = "Elimina un crédito y devuelve 204")
    public Mono<Void> delete(@PathVariable String id) {
        return Mono.from(service.delete(id).toMaybe().toFlowable()).then();
    }

    /**
     * Reduce el saldo pendiente del crédito al recibir un pago.
     *
     * @param id identificador del crédito
     * @param dto monto del pago
     * @return {@code 200 OK} con el crédito actualizado (o {@code PAID}), o {@code 404}
     */
    @PutMapping("/{id}/balance")
    @Operation(summary = "Pagar crédito",
        description = "Reduce el saldo pendiente; si llega a 0 el crédito pasa a PAID")
    public Mono<Credit> updateBalance(@PathVariable String id,
        @Valid @RequestBody UpdateBalanceDto dto) {
        return Mono.from(service.updateBalance(id, dto).toFlowable());
    }

    /**
     * Disparo manual del job de detección de créditos vencidos (Parte III).
     *
     * <p>Busca créditos {@code ACTIVE} con {@code dueDate < hoy} y {@code remaining > 0},
     * los marca como {@code OVERDUE} y publica el evento {@code bnk.credit.overdue}.
     * Devuelve 200 con la lista de créditos marcados.</p>
     *
     * @return {@code 200 OK} con la lista de créditos marcados como vencidos
     */
    @PostMapping("/check-overdue")
    @Operation(summary = "Detectar créditos vencidos",
        description = "Ejecuta manualmente el job de vencidos; devuelve los créditos marcados")
    public Mono<List<Credit>> checkOverdue() {
        return Mono.from(service.markOverdue().toFlowable());
    }
}
