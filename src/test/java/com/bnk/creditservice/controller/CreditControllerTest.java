package com.bnk.creditservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.bnk.creditservice.dto.CreditCreateRequestDto;
import com.bnk.creditservice.dto.CreditDto;
import com.bnk.creditservice.dto.UpdateBalanceDto;
import com.bnk.creditservice.exception.BusinessException;
import com.bnk.creditservice.model.Credit;
import com.bnk.creditservice.model.CreditState;
import com.bnk.creditservice.model.CreditType;
import com.bnk.creditservice.service.CreditService;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Pruebas del {@link CreditController} con {@code @WebFluxTest} + {@code WebTestClient}.
 *
 * <p>Cubre las respuestas 2xx del CRUD, el pago y los casos 4xx (404 de búsqueda y 400 de
 * regla de negocio). La cobertura completa la completa {@code test-writer}.</p>
 *
 * @author BNK service-builder
 */
@WebFluxTest(CreditController.class)
class CreditControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CreditService service;

    private Credit sampleCredit() {
        return Credit.builder()
            .id("cr1")
            .clientId("cl1")
            .type(CreditType.PERSONAL)
            .amount(new BigDecimal("1000"))
            .remaining(new BigDecimal("1000"))
            .dueDate(LocalDate.now().plusDays(30))
            .state(CreditState.ACTIVE)
            .build();
    }

    private CreditCreateRequestDto validCreateDto() {
        return CreditCreateRequestDto.builder()
            .clientId("cl1")
            .clientType(CreditType.PERSONAL)
            .type(CreditType.PERSONAL)
            .amount(new BigDecimal("1000"))
            .dueDate(LocalDate.now().plusDays(30))
            .build();
    }

    @Test
    void createShouldReturn201WithLocation() {
        given(service.create(any(CreditCreateRequestDto.class)))
            .willReturn(Single.just(sampleCredit()));

        webTestClient.post().uri("/credits")
            .bodyValue(validCreateDto())
            .exchange()
            .expectStatus().isCreated()
            .expectHeader().valueEquals("Location", "/credits/cr1")
            .expectBody()
            .jsonPath("$.id").isEqualTo("cr1")
            .jsonPath("$.clientId").isEqualTo("cl1");
    }

    @Test
    void createShouldReturn400OnBusinessError() {
        given(service.create(any(CreditCreateRequestDto.class)))
            .willReturn(Single.error(new BusinessException("Personal client: only 1 credit")));

        webTestClient.post().uri("/credits")
            .bodyValue(validCreateDto())
            .exchange()
            .expectStatus().isBadRequest();
    }

    @Test
    void findAllShouldReturn200WithList() {
        Credit a = sampleCredit();
        Credit b = sampleCredit();
        b.setId("cr2");
        given(service.findAll()).willReturn(Flowable.just(a, b));

        webTestClient.get().uri("/credits")
            .exchange()
            .expectStatus().isOk()
            .expectBodyList(Credit.class)
            .hasSize(2);
    }

    @Test
    void findAllByClientShouldReturn200WithList() {
        given(service.findByClientId("cl1")).willReturn(Flowable.just(sampleCredit()));

        webTestClient.get().uri("/credits?clientId=cl1")
            .exchange()
            .expectStatus().isOk()
            .expectBodyList(Credit.class)
            .hasSize(1);
    }

    @Test
    void findAllShouldReturn200WhenClientIdBlank() {
        given(service.findAll()).willReturn(Flowable.just(sampleCredit()));

        webTestClient.get().uri("/credits?clientId=")
            .exchange()
            .expectStatus().isOk()
            .expectBodyList(Credit.class)
            .hasSize(1);
    }

    @Test
    void findByIdShouldReturn200() {
        given(service.findById("cr1")).willReturn(Single.just(sampleCredit()));

        webTestClient.get().uri("/credits/cr1")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.id").isEqualTo("cr1");
    }

    @Test
    void findByIdShouldReturn404WhenMissing() {
        given(service.findById("missing"))
            .willReturn(Single.error(new NoSuchElementException("missing")));

        webTestClient.get().uri("/credits/missing")
            .exchange()
            .expectStatus().isNotFound();
    }

    @Test
    void updateBalanceShouldReturn200() {
        Credit updated = sampleCredit();
        updated.setRemaining(new BigDecimal("500"));
        given(service.updateBalance(eq("cr1"), any(UpdateBalanceDto.class)))
            .willReturn(Single.just(updated));

        webTestClient.put().uri("/credits/cr1/balance")
            .bodyValue(UpdateBalanceDto.builder().amount(new BigDecimal("500")).build())
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.remaining").isEqualTo(500);
    }

    @Test
    void deleteShouldReturn204() {
        given(service.delete("cr1")).willReturn(Completable.complete());

        webTestClient.delete().uri("/credits/cr1")
            .exchange()
            .expectStatus().isNoContent();
    }

    @Test
    void updateShouldReturn200() {
        Credit updated = sampleCredit();
        updated.setType(CreditType.EMPRESARIAL);
        given(service.update(eq("cr1"), any(Credit.class)))
            .willReturn(Single.just(updated));

        webTestClient.put().uri("/credits/cr1")
            .bodyValue(CreditDto.builder()
                .type(CreditType.EMPRESARIAL)
                .amount(new BigDecimal("1000"))
                .dueDate(LocalDate.now().plusDays(30))
                .build())
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.type").isEqualTo("EMPRESARIAL");
    }

    @Test
    void updateShouldReturn404WhenMissing() {
        given(service.update(eq("missing"), any(Credit.class)))
            .willReturn(Single.error(new NoSuchElementException("missing")));

        webTestClient.put().uri("/credits/missing")
            .bodyValue(CreditDto.builder()
                .type(CreditType.EMPRESARIAL)
                .amount(new BigDecimal("1000"))
                .dueDate(LocalDate.now().plusDays(30))
                .build())
            .exchange()
            .expectStatus().isNotFound();
    }

    @Test
    void updateBalanceShouldReturn404WhenMissing() {
        given(service.updateBalance(eq("missing"), any(UpdateBalanceDto.class)))
            .willReturn(Single.error(new NoSuchElementException("missing")));

        webTestClient.put().uri("/credits/missing/balance")
            .bodyValue(UpdateBalanceDto.builder().amount(new BigDecimal("100")).build())
            .exchange()
            .expectStatus().isNotFound();
    }

    @Test
    void updateBalanceShouldReturn400OnOverPayment() {
        given(service.updateBalance(eq("cr1"), any(UpdateBalanceDto.class)))
            .willReturn(Single.error(new BusinessException("Payment exceeds remaining balance")));

        webTestClient.put().uri("/credits/cr1/balance")
            .bodyValue(UpdateBalanceDto.builder().amount(new BigDecimal("1500")).build())
            .exchange()
            .expectStatus().isBadRequest();
    }

    @Test
    void createShouldReturn400OnInvalidBody() {
        // Sin clientId -> @NotBlank falla y no se invoca al servicio.
        CreditCreateRequestDto invalid = CreditCreateRequestDto.builder()
            .clientType(CreditType.PERSONAL)
            .type(CreditType.PERSONAL)
            .amount(new BigDecimal("1000"))
            .dueDate(LocalDate.now().plusDays(30))
            .build();

        webTestClient.post().uri("/credits")
            .bodyValue(invalid)
            .exchange()
            .expectStatus().isBadRequest();
    }

    @Test
    void checkOverdueShouldReturn200WithMarkedCredits() {
        Credit overdue = sampleCredit();
        overdue.setState(CreditState.OVERDUE);
        overdue.setRemaining(new BigDecimal("500"));
        given(service.markOverdue())
            .willReturn(Single.just(List.of(overdue)));

        webTestClient.post().uri("/credits/check-overdue")
            .exchange()
            .expectStatus().isOk()
            .expectBodyList(Credit.class)
            .hasSize(1);
    }

    @Test
    void checkOverdueShouldReturn200WithEmptyList() {
        given(service.markOverdue())
            .willReturn(Single.just(List.of()));

        webTestClient.post().uri("/credits/check-overdue")
            .exchange()
            .expectStatus().isOk()
            .expectBodyList(Credit.class)
            .hasSize(0);
    }

    @Test
    void createShouldReturn400WhenClientHasOverdueCredit() {
        given(service.create(any(CreditCreateRequestDto.class)))
            .willReturn(Single.error(new BusinessException(
                "Client has an overdue credit and cannot acquire new products")));

        webTestClient.post().uri("/credits")
            .bodyValue(validCreateDto())
            .exchange()
            .expectStatus().isBadRequest();
    }
}
