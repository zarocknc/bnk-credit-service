package com.bnk.creditservice.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.bnk.creditservice.dto.CreditCreateRequestDto;
import com.bnk.creditservice.dto.UpdateBalanceDto;
import com.bnk.creditservice.exception.BusinessException;
import com.bnk.creditservice.messaging.CreditEventPublisher;
import com.bnk.creditservice.model.Credit;
import com.bnk.creditservice.model.CreditState;
import com.bnk.creditservice.model.CreditType;
import com.bnk.creditservice.repository.CreditRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * Pruebas unitarias de {@link CreditServiceImpl} (Mockito + StepVerifier).
 *
 * <p>Cubre las reglas de elegibilidad de la Parte I (1 PERSONAL / N EMPRESARIAL), el
 * pago que reduce el saldo y los caminos de error. La cobertura completa la completa el
 * subagente {@code test-writer}.</p>
 *
 * @author BNK service-builder
 */
@ExtendWith(MockitoExtension.class)
class CreditServiceImplTest {

    @Mock
    private CreditRepository repository;

    @Mock
    private CreditEventPublisher publisher;

    @InjectMocks
    private CreditServiceImpl service;

    /** stub que indica que el cliente no tiene créditos OVERDUE (común a la mayoría de tests). */
    private void givenNoOverdueCredits(String clientId) {
        given(repository.existsByClientIdAndState(clientId, CreditState.OVERDUE))
            .willReturn(Mono.just(false));
    }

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

    private CreditCreateRequestDto personalDto() {
        return CreditCreateRequestDto.builder()
            .clientId("cl1")
            .clientType(CreditType.PERSONAL)
            .type(CreditType.PERSONAL)
            .amount(new BigDecimal("1000"))
            .dueDate(LocalDate.now().plusDays(30))
            .build();
    }

    @Test
    void createShouldSavePersonalCreditWhenNoneExists() {
        givenNoOverdueCredits("cl1");
        given(repository.countByClientIdAndType("cl1", CreditType.PERSONAL))
            .willReturn(Mono.just(0L));
        given(repository.save(any(Credit.class)))
            .willAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.create(personalDto()).toFlowable())
            .expectNextMatches(c -> "cl1".equals(c.getClientId())
                && c.getState() == CreditState.ACTIVE
                && c.getRemaining().compareTo(new BigDecimal("1000")) == 0)
            .verifyComplete();

        verify(repository).save(any(Credit.class));
    }

    @Test
    void createShouldRejectPersonalCreditWhenOneExists() {
        givenNoOverdueCredits("cl1");
        given(repository.countByClientIdAndType("cl1", CreditType.PERSONAL))
            .willReturn(Mono.just(1L));

        StepVerifier.create(service.create(personalDto()).toFlowable())
            .expectErrorSatisfies(err -> {
                assertThat(err).isInstanceOf(BusinessException.class);
                assertThat(err.getMessage()).isEqualTo("Personal client: only 1 credit");
            })
            .verify();

        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void createShouldSaveEmpresarialCreditWithoutLimit() {
        CreditCreateRequestDto dto = personalDto();
        dto.setClientType(CreditType.EMPRESARIAL);
        dto.setType(CreditType.EMPRESARIAL);
        givenNoOverdueCredits("cl1");
        given(repository.save(any(Credit.class)))
            .willAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.create(dto).toFlowable())
            .expectNextMatches(c -> c.getType() == CreditType.EMPRESARIAL)
            .verifyComplete();

        verify(repository, never()).countByClientIdAndType(anyString(), any(CreditType.class));
    }

    @Test
    void findByIdShouldReturnCreditWhenExists() {
        given(repository.findById("cr1")).willReturn(Mono.just(sampleCredit()));

        StepVerifier.create(service.findById("cr1").toFlowable())
            .expectNextMatches(c -> "cr1".equals(c.getId()))
            .verifyComplete();
    }

    @Test
    void findAllShouldReturnAllCredits() {
        Credit a = sampleCredit();
        Credit b = sampleCredit();
        b.setId("cr2");
        given(repository.findAll()).willReturn(Flux.just(a, b));

        StepVerifier.create(service.findAll())
            .expectNextCount(2)
            .verifyComplete();
    }

    @Test
    void updateBalanceShouldSetPaidWhenRemainingReachesZero() {
        Credit existing = sampleCredit();
        existing.setRemaining(new BigDecimal("500"));
        given(repository.findById("cr1")).willReturn(Mono.just(existing));
        given(repository.save(any(Credit.class)))
            .willAnswer(inv -> Mono.just(inv.getArgument(0)));

        UpdateBalanceDto dto = UpdateBalanceDto.builder().amount(new BigDecimal("500")).build();

        StepVerifier.create(service.updateBalance("cr1", dto).toFlowable())
            .expectNextMatches(c -> c.getState() == CreditState.PAID
                && c.getRemaining().compareTo(BigDecimal.ZERO) == 0)
            .verifyComplete();
    }

    @Test
    void updateBalanceShouldReduceRemainingWithoutPayingOff() {
        Credit existing = sampleCredit();
        given(repository.findById("cr1")).willReturn(Mono.just(existing));
        given(repository.save(any(Credit.class)))
            .willAnswer(inv -> Mono.just(inv.getArgument(0)));

        UpdateBalanceDto dto = UpdateBalanceDto.builder().amount(new BigDecimal("400")).build();

        StepVerifier.create(service.updateBalance("cr1", dto).toFlowable())
            .expectNextMatches(c -> c.getState() == CreditState.ACTIVE
                && c.getRemaining().compareTo(new BigDecimal("600")) == 0)
            .verifyComplete();
    }

    @Test
    void updateBalanceShouldRejectWhenAmountExceedsRemaining() {
        given(repository.findById("cr1")).willReturn(Mono.just(sampleCredit()));

        UpdateBalanceDto dto = UpdateBalanceDto.builder().amount(new BigDecimal("1500")).build();

        StepVerifier.create(service.updateBalance("cr1", dto).toFlowable())
            .expectErrorSatisfies(err -> {
                assertThat(err).isInstanceOf(BusinessException.class);
                assertThat(err.getMessage()).isEqualTo("Payment exceeds remaining balance");
            })
            .verify();

        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void updateBalanceShouldRejectWhenAlreadyPaid() {
        Credit paid = sampleCredit();
        paid.setRemaining(BigDecimal.ZERO);
        paid.setState(CreditState.PAID);
        given(repository.findById("cr1")).willReturn(Mono.just(paid));

        UpdateBalanceDto dto = UpdateBalanceDto.builder().amount(new BigDecimal("100")).build();

        StepVerifier.create(service.updateBalance("cr1", dto).toFlowable())
            .expectErrorSatisfies(err -> {
                assertThat(err).isInstanceOf(BusinessException.class);
                assertThat(err.getMessage()).isEqualTo("Credit is already paid");
            })
            .verify();

        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void updateBalanceShouldErrorWhenCreditMissing() {
        given(repository.findById("missing")).willReturn(Mono.empty());

        UpdateBalanceDto dto = UpdateBalanceDto.builder().amount(new BigDecimal("100")).build();

        StepVerifier.create(service.updateBalance("missing", dto).toFlowable())
            .expectError(NoSuchElementException.class)
            .verify();

        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void findByIdShouldErrorWhenMissing() {
        given(repository.findById("missing")).willReturn(Mono.empty());

        StepVerifier.create(service.findById("missing").toFlowable())
            .expectError(NoSuchElementException.class)
            .verify();
    }

    @Test
    void findByClientIdShouldReturnClientCredits() {
        given(repository.findByClientId("cl1")).willReturn(Flux.just(sampleCredit()));

        StepVerifier.create(service.findByClientId("cl1"))
            .expectNextMatches(c -> "cl1".equals(c.getClientId()))
            .verifyComplete();
    }

    @Test
    void findAllShouldReturnEmptyWhenNoCredits() {
        given(repository.findAll()).willReturn(Flux.empty());

        StepVerifier.create(service.findAll()).verifyComplete();
    }

    @Test
    void updateShouldModifyMutableFieldsAndKeepRemainingAndState() {
        Credit existing = sampleCredit();
        given(repository.findById("cr1")).willReturn(Mono.just(existing));
        given(repository.save(any(Credit.class)))
            .willAnswer(inv -> Mono.just(inv.getArgument(0)));

        Credit changes = Credit.builder()
            .type(CreditType.EMPRESARIAL)
            .amount(new BigDecimal("2000"))
            .dueDate(LocalDate.now().plusDays(60))
            .build();

        StepVerifier.create(service.update("cr1", changes).toFlowable())
            .expectNextMatches(c -> c.getType() == CreditType.EMPRESARIAL
                && c.getAmount().compareTo(new BigDecimal("2000")) == 0
                && c.getDueDate().isAfter(LocalDate.now().plusDays(30))
                && c.getRemaining().compareTo(new BigDecimal("1000")) == 0
                && c.getState() == CreditState.ACTIVE)
            .verifyComplete();

        verify(repository).save(existing);
    }

    @Test
    void updateShouldErrorWhenCreditMissing() {
        given(repository.findById("missing")).willReturn(Mono.empty());

        StepVerifier.create(service.update("missing", Credit.builder().build()).toFlowable())
            .expectError(NoSuchElementException.class)
            .verify();

        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void deleteShouldCompleteAndDeleteById() {
        given(repository.deleteById("cr1")).willReturn(Mono.empty());

        StepVerifier.create(service.delete("cr1").toMaybe().toFlowable())
            .verifyComplete();

        verify(repository).deleteById("cr1");
    }

    // -------------------------------------------------------------------
    // Tests Parte III: bloqueo por OVERDUE + markOverdue
    // -------------------------------------------------------------------

    @Test
    void createShouldRejectWhenClientHasOverdueCredit() {
        given(repository.existsByClientIdAndState("cl1", CreditState.OVERDUE))
            .willReturn(Mono.just(true));

        StepVerifier.create(service.create(personalDto()).toFlowable())
            .expectErrorSatisfies(err -> {
                assertThat(err).isInstanceOf(BusinessException.class);
                assertThat(err.getMessage())
                    .isEqualTo("Client has an overdue credit and cannot acquire new products");
            })
            .verify();

        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void markOverdueShouldMarkCreditsWithPastDueDateAndPositiveRemaining() {
        Credit overdue = Credit.builder()
            .id("cr1")
            .clientId("cl1")
            .type(CreditType.PERSONAL)
            .amount(new BigDecimal("1000"))
            .remaining(new BigDecimal("500"))
            .dueDate(LocalDate.now().minusDays(5))
            .state(CreditState.ACTIVE)
            .build();

        given(repository.findByStateAndDueDateBefore(CreditState.ACTIVE, LocalDate.now()))
            .willReturn(Flux.just(overdue));
        given(repository.save(any(Credit.class)))
            .willAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.markOverdue().toFlowable())
            .expectNextMatches(list -> list.size() == 1
                && list.get(0).getState() == CreditState.OVERDUE)
            .verifyComplete();

        verify(publisher).publishOverdue(any(Credit.class));
    }

    @Test
    void markOverdueShouldNotMarkCreditWhenRemainingIsZero() {
        Credit paid = Credit.builder()
            .id("cr1")
            .clientId("cl1")
            .type(CreditType.PERSONAL)
            .amount(new BigDecimal("1000"))
            .remaining(BigDecimal.ZERO)
            .dueDate(LocalDate.now().minusDays(5))
            .state(CreditState.ACTIVE)
            .build();

        given(repository.findByStateAndDueDateBefore(CreditState.ACTIVE, LocalDate.now()))
            .willReturn(Flux.just(paid));

        StepVerifier.create(service.markOverdue().toFlowable())
            .expectNextMatches(List::isEmpty)
            .verifyComplete();

        verify(publisher, never()).publishOverdue(any(Credit.class));
        verify(repository, never()).save(any(Credit.class));
    }

    @Test
    void markOverdueShouldReturnEmptyListWhenNoCreditsFound() {
        given(repository.findByStateAndDueDateBefore(CreditState.ACTIVE, LocalDate.now()))
            .willReturn(Flux.empty());

        StepVerifier.create(service.markOverdue().toFlowable())
            .expectNextMatches(List::isEmpty)
            .verifyComplete();

        verify(publisher, never()).publishOverdue(any(Credit.class));
    }
}
