package com.nttdata.credits_cards_service.service.Impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nttdata.credits_cards_service.client.CustomerClient;
import com.nttdata.credits_cards_service.client.TransactionClient;
import com.nttdata.credits_cards_service.exception.BusinessRuleException;
import com.nttdata.credits_cards_service.exception.ResourceNotFoundException;
import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;
import com.nttdata.credits_cards_service.model.CreditCardType;
import com.nttdata.credits_cards_service.model.ProductType;
import com.nttdata.credits_cards_service.model.TransactionType;
import com.nttdata.credits_cards_service.repository.CreditsCardsRepository;
import com.nttdata.credits_cards_service.validator.CreditCardValidator;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
public class CreditsCardsServiceImplTest {

    @Mock
    private CreditsCardsRepository creditsCardsRepository;

    @Mock
    private TransactionClient transactionClient;

    @Mock
    private CustomerClient customerClient;

    @Mock
    private CreditCardValidator creditCardValidator;

    @InjectMocks
    private CreditsCardsServiceImpl service;

    private CreditCard card;

    @BeforeEach
    void setUp() {
        card = new CreditCard();
        card.setId("card-1");
        card.setCustomerId("cust-1");
        card.setCardType(CreditCardType.PERSONAL);
        card.setCardNumber("1234567890123456");
        card.setCreditLimit(new BigDecimal("5000.00"));
        card.setCurrentBalance(new BigDecimal("1000.00"));
        card.setAvailableCredit(new BigDecimal("4000.00"));
        card.setStatus(CreditCardStatus.ACTIVE);
    }

    @Test
    void createCreditCard_shouldSaveCard_whenValid() {
        CreditCard newCard = new CreditCard();
        newCard.setCustomerId("cust-1");
        newCard.setCardType(CreditCardType.PERSONAL);
        newCard.setCreditLimit(new BigDecimal("5000.00"));

        when(creditsCardsRepository.save(any(CreditCard.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.createCreditCard(newCard, "PERSONAL"))
                .assertNext(saved -> {
                    org.junit.jupiter.api.Assertions.assertEquals(BigDecimal.ZERO, saved.getCurrentBalance());
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("5000.00"),
                            saved.getAvailableCredit());
                    org.junit.jupiter.api.Assertions.assertEquals(CreditCardStatus.ACTIVE, saved.getStatus());
                    org.junit.jupiter.api.Assertions.assertNotNull(saved.getCreatedAt());
                })
                .verifyComplete();

        verify(creditsCardsRepository).save(any(CreditCard.class));
    }

    @Test
    void findAllCreditCards_shouldReturnFlux() {
        when(creditsCardsRepository.findAll()).thenReturn(Flux.just(card));

        StepVerifier.create(service.findAllCreditCards())
                .expectNext(card)
                .verifyComplete();
    }

    @Test
    void findCreditCardById_shouldReturnCard_whenExists() {
        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));

        StepVerifier.create(service.findCreditCardById("card-1"))
                .expectNext(card)
                .verifyComplete();
    }

    @Test
    void findCreditCardById_shouldThrow_whenNotExists() {
        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.empty());

        StepVerifier.create(service.findCreditCardById("card-1"))
                .expectError(ResourceNotFoundException.class)
                .verify();
    }

    @Test
    void findCreditCardsByCustomerId_shouldReturnFlux() {
        when(creditsCardsRepository.findByCustomerId("cust-1")).thenReturn(Flux.just(card));

        StepVerifier.create(service.findCreditCardsByCustomerId("cust-1"))
                .expectNext(card)
                .verifyComplete();
    }

    @Test
    void findCreditCardsByCustomerIdAndCardType_shouldReturnFlux() {
        when(creditsCardsRepository.findByCustomerIdAndCardType("cust-1", CreditCardType.PERSONAL))
                .thenReturn(Flux.just(card));

        StepVerifier.create(service.findCreditCardsByCustomerIdAndCardType("cust-1", CreditCardType.PERSONAL))
                .expectNext(card)
                .verifyComplete();
    }

    @Test
    void findCreditCardsByStatus_shouldReturnFlux() {
        when(creditsCardsRepository.findByStatus(CreditCardStatus.ACTIVE)).thenReturn(Flux.just(card));

        StepVerifier.create(service.findCreditCardsByStatus(CreditCardStatus.ACTIVE))
                .expectNext(card)
                .verifyComplete();
    }

    @Test
    void findCreditCardsByCustomerIdAndStatus_shouldReturnFlux() {
        when(creditsCardsRepository.findByCustomerIdAndStatus("cust-1", CreditCardStatus.ACTIVE))
                .thenReturn(Flux.just(card));

        StepVerifier.create(service.findCreditCardsByCustomerIdAndStatus("cust-1", CreditCardStatus.ACTIVE))
                .expectNext(card)
                .verifyComplete();
    }

    @Test
    void updateCreditCard_shouldUpdateAndSave() {
        CreditCard updated = new CreditCard();
        updated.setCreditLimit(new BigDecimal("6000.00"));
        updated.setStatus(CreditCardStatus.BLOCKED);

        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));
        when(creditsCardsRepository.save(any(CreditCard.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.updateCreditCard("card-1", updated))
                .assertNext(result -> {
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("6000.00"), result.getCreditLimit());
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("5000.00"),
                            result.getAvailableCredit());
                    org.junit.jupiter.api.Assertions.assertEquals(CreditCardStatus.BLOCKED, result.getStatus());
                    org.junit.jupiter.api.Assertions.assertNotNull(result.getUpdatedAt());
                })
                .verifyComplete();

        verify(creditCardValidator).validateUpdate(card, updated);
        verify(creditsCardsRepository).save(any(CreditCard.class));
    }

    @Test
    void deleteCreditCard_shouldSetInactive_whenBalanceIsZero() {
        card.setCurrentBalance(BigDecimal.ZERO);

        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));
        when(creditsCardsRepository.save(any(CreditCard.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.deleteCreditCard("card-1"))
                .verifyComplete();

        verify(creditCardValidator).validateDelete(card);
        verify(creditsCardsRepository).save(any(CreditCard.class));
    }

    @Test
    void charge_shouldIncreaseBalance_andRegisterTransaction() {
        card.setCurrentBalance(new BigDecimal("1000.00"));
        card.setAvailableCredit(new BigDecimal("4000.00"));

        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));
        when(creditsCardsRepository.save(any(CreditCard.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("card-1"),
                eq(ProductType.CREDIT_CARD),
                eq(TransactionType.CARD_CHARGE),
                eq(new BigDecimal("500.00")),
                eq(new BigDecimal("4000.00")),
                eq(new BigDecimal("3500.00")),
                eq("Charge test"))).thenReturn(Mono.empty());

        StepVerifier.create(service.charge("card-1", new BigDecimal("500.00"), "Charge test"))
                .assertNext(result -> {
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("1500.00"),
                            result.getCurrentBalance());
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("3500.00"),
                            result.getAvailableCredit());
                })
                .verifyComplete();
    }

    @Test
    void charge_shouldThrow_whenInsufficientAvailableCredit() {
        card.setAvailableCredit(new BigDecimal("200.00"));

        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));

        StepVerifier.create(service.charge("card-1", new BigDecimal("500.00"), "Charge test"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(creditsCardsRepository, never()).save(any());
    }

    @Test
    void payment_shouldReduceBalance_andRegisterTransaction() {
        card.setCurrentBalance(new BigDecimal("1000.00"));
        card.setAvailableCredit(new BigDecimal("4000.00"));

        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));
        when(creditsCardsRepository.save(any(CreditCard.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("card-1"),
                eq(ProductType.CREDIT_CARD),
                eq(TransactionType.CARD_PAYMENT),
                eq(new BigDecimal("300.00")),
                eq(new BigDecimal("4000.00")),
                eq(new BigDecimal("4300.00")),
                eq("Payment test"))).thenReturn(Mono.empty());

        StepVerifier.create(service.payment("card-1", new BigDecimal("300.00"), "Payment test"))
                .assertNext(result -> {
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("700.00"), result.getCurrentBalance());
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("4300.00"),
                            result.getAvailableCredit());
                })
                .verifyComplete();
    }

    @Test
    void payment_shouldThrow_whenAmountExceedsCurrentBalance() {
        card.setCurrentBalance(new BigDecimal("200.00"));

        when(creditsCardsRepository.findById("card-1")).thenReturn(Mono.just(card));

        StepVerifier.create(service.payment("card-1", new BigDecimal("300.00"), "Payment test"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(creditsCardsRepository, never()).save(any());
    }
}
