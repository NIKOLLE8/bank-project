package com.nttdata.credits_products_service.service.Impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
//Importaciones de JUnit 5
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nttdata.credits_products_service.client.CustomerClient;
import com.nttdata.credits_products_service.client.TransactionClient;
import com.nttdata.credits_products_service.exception.ResourceNotFoundException;
import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;
import com.nttdata.credits_products_service.model.ProductType;
import com.nttdata.credits_products_service.model.TransactionType;
import com.nttdata.credits_products_service.repository.CreditsRepository;
import com.nttdata.credits_products_service.validator.CreditValidator;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

//Extensión de Mockito para JUnit 5
@ExtendWith(MockitoExtension.class)

// @Mock es una anotación de Mockito que se utiliza para crear objetos simulados
// (mocks)
// Los mocks son objetos que se utilizan para simular el comportamiento de
// objetos reales
// En este caso, se utilizan para simular el comportamiento de las dependencias
// del servicio

// @InjectMocks es una anotación de Mockito que se utiliza para crear objetos
// simulados (mocks)
// Los mocks son objetos que se utilizan para simular el comportamiento de
// objetos reales
// En este caso, se utilizan para simular el comportamiento de las dependencias
// del servicio

// StepVerifier es una herramienta de testing de Reactor que se utiliza para
// verificar el comportamiento de flujos reactivos
// En este caso, se utiliza para verificar el comportamiento del servicio de
// cuentas

// verify es una anotación de Mockito que se utiliza para verificar el
// comportamiento de los mocks
// En este caso, se utiliza para verificar el comportamiento de las dependencias
// del servicio

// Clase de prueba para el servicio de cuentas
public class CreditsProductsServiceImplTest {

    @Mock
    private CreditsRepository creditsRepository;

    @Mock
    private TransactionClient transactionClient;

    @Mock
    private CustomerClient customerClient;

    @Mock
    private CreditValidator validator;

    @InjectMocks
    private CreditsProductsServiceImpl service;

    private Credit credit;

    @BeforeEach
    void setUp() {
        credit = new Credit();
        credit.setId("cred-1");
        credit.setCustomerId("cust-1");
        credit.setCreditType(CreditType.PERSONAL);
        credit.setCreditAmount(new BigDecimal("10000.00"));
        credit.setInterestRate(new BigDecimal("0.02"));
        credit.setNumberOfInstallments(12);
        credit.setCreditBalance(new BigDecimal("10000.00"));
        credit.setTotalPaid(BigDecimal.ZERO);
        credit.setCreditStatus(CreditStatus.ACTIVE);
    }

    @Test
    void findAllCredits_shouldReturnFlux() {
        when(creditsRepository.findAll()).thenReturn(Flux.just(credit));

        StepVerifier.create(service.findAllCredits())
                .expectNext(credit)
                .verifyComplete();

        verify(creditsRepository).findAll();
    }

    @Test
    void findCreditsByStatus_shouldReturnFlux() {
        when(creditsRepository.findByCreditStatus(CreditStatus.ACTIVE)).thenReturn(Flux.just(credit));

        StepVerifier.create(service.findCreditsByStatus(CreditStatus.ACTIVE))
                .expectNext(credit)
                .verifyComplete();
    }

    @Test
    void findCreditById_shouldReturnCredit_whenExists() {
        when(creditsRepository.findById("cred-1")).thenReturn(Mono.just(credit));

        StepVerifier.create(service.findCreditById("cred-1"))
                .expectNext(credit)
                .verifyComplete();
    }

    @Test
    void findCreditById_shouldThrow_whenNotExists() {
        when(creditsRepository.findById("cred-1")).thenReturn(Mono.empty());

        StepVerifier.create(service.findCreditById("cred-1"))
                .expectError(ResourceNotFoundException.class)
                .verify();
    }

    @Test
    void findCreditsByCustomerId_shouldReturnFlux() {
        when(creditsRepository.findByCustomerId("cust-1")).thenReturn(Flux.just(credit));

        StepVerifier.create(service.findCreditsByCustomerId("cust-1"))
                .expectNext(credit)
                .verifyComplete();
    }

    @Test
    void findCreditsByCustomerIdAndStatus_shouldReturnFlux() {
        when(creditsRepository.findByCustomerIdAndCreditStatus("cust-1", CreditStatus.ACTIVE))
                .thenReturn(Flux.just(credit));

        StepVerifier.create(service.findCreditsByCustomerIdAndStatus("cust-1", CreditStatus.ACTIVE))
                .expectNext(credit)
                .verifyComplete();
    }

    @Test
    void findCreditsByCustomerIdAndType_shouldReturnFlux() {
        when(creditsRepository.findByCustomerIdAndCreditType("cust-1", CreditType.PERSONAL))
                .thenReturn(Flux.just(credit));

        StepVerifier.create(service.findCreditsByCustomerIdAndType("cust-1", CreditType.PERSONAL))
                .expectNext(credit)
                .verifyComplete();
    }

    @Test
    void updateCredit_shouldUpdateAndSave() {
        Credit updated = new Credit();
        updated.setInterestRate(new BigDecimal("0.03"));
        updated.setNumberOfInstallments(10);

        when(creditsRepository.findById("cred-1")).thenReturn(Mono.just(credit));
        when(creditsRepository.save(any(Credit.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.updateCredit("cred-1", updated))
                .assertNext(result -> {
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("0.03"), result.getInterestRate());
                    org.junit.jupiter.api.Assertions.assertEquals(10, result.getNumberOfInstallments());
                    org.junit.jupiter.api.Assertions.assertNotNull(result.getUpdatedCP());
                })
                .verifyComplete();

        verify(validator).validateUpdate(credit, updated);
        verify(creditsRepository).save(any(Credit.class));
    }

    @Test
    void deleteCredit_shouldSetInactive_whenBalanceIsZero() {
        credit.setCreditBalance(BigDecimal.ZERO);

        when(creditsRepository.findById("cred-1")).thenReturn(Mono.just(credit));
        when(creditsRepository.save(any(Credit.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.deleteCredit("cred-1"))
                .verifyComplete();

        verify(validator).validateDelete(credit);
        verify(creditsRepository).save(any(Credit.class));
    }

    @Test
    void payment_shouldReduceBalance_andRegisterTransaction() {
        credit.setCreditBalance(new BigDecimal("1000.00"));
        credit.setTotalPaid(new BigDecimal("200.00"));

        when(creditsRepository.findById("cred-1")).thenReturn(Mono.just(credit));
        when(creditsRepository.save(any(Credit.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("cred-1"),
                eq(ProductType.CREDIT),
                eq(TransactionType.CREDIT_PAYMENT),
                eq(new BigDecimal("100.00")),
                eq(new BigDecimal("1000.00")),
                eq(new BigDecimal("900.00")),
                eq("Payment test"))).thenReturn(Mono.empty());

        StepVerifier.create(service.payment("cred-1", new BigDecimal("100.00"), "Payment test"))
                .assertNext(result -> {
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("900.00"), result.getCreditBalance());
                    org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("300.00"), result.getTotalPaid());
                })
                .verifyComplete();
    }

    @Test
    void payment_shouldThrow_whenCreditNotExists() {
        when(creditsRepository.findById("cred-1")).thenReturn(Mono.empty());

        StepVerifier.create(service.payment("cred-1", new BigDecimal("100.00"), "Payment test"))
                .expectError(ResourceNotFoundException.class)
                .verify();
    }

}
