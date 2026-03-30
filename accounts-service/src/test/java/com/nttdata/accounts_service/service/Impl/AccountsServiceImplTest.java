package com.nttdata.accounts_service.service.Impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
//Importaciones de JUnit 5
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nttdata.accounts_service.client.CreditCardClient;
import com.nttdata.accounts_service.client.CustomerClient;
import com.nttdata.accounts_service.client.TransactionClient;
import com.nttdata.accounts_service.exception.BusinessRuleException;
import com.nttdata.accounts_service.exception.ResourceNotFoundException;
import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.model.AccountType;
import com.nttdata.accounts_service.model.ProductType;
import com.nttdata.accounts_service.model.SavingsAccountDetails;
import com.nttdata.accounts_service.model.TransactionType;
import com.nttdata.accounts_service.repository.AccountsRepository;
import com.nttdata.accounts_service.validator.AccountValidator;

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
public class AccountsServiceImplTest {

    @Mock
    private AccountsRepository accountsRepository;

    @Mock
    private TransactionClient transactionClient;

    @Mock
    private CustomerClient customerClient;

    @Mock
    private AccountValidator accountValidator;

    @Mock
    private CreditCardClient creditCardClient;

    @InjectMocks
    private AccountsServiceImpl accountsService;

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setId("acc-1");
        account.setCustomerId("cust-1");
        account.setAccountType(AccountType.SAVINGS);
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setAccountBalance(new BigDecimal("1000.00"));

        SavingsAccountDetails details = new SavingsAccountDetails();
        details.setMovements(0);
        details.setMaxMovements(10);
        details.setFreeTransactions(5);
        details.setTransactionFee(new BigDecimal("2.00"));
        details.setMinimumDailyAverage(new BigDecimal("500.00"));
        account.setAccountDetails(details);

        account.setCreatedAC(LocalDateTime.now());
    }

    private CustomerClient.CustomerResponse buildCustomer(String id, String type, String profile) {
        CustomerClient.CustomerResponse response = new CustomerClient.CustomerResponse();
        response.setId(id);
        response.setType(type);
        response.setProfile(profile);
        return response;
    }

    @Test
    void findAllAccountsShouldReturnFlux() {
        when(accountsRepository.findAll()).thenReturn(Flux.just(account));

        StepVerifier.create(accountsService.findAllAccounts())
                .expectNext(account)
                .verifyComplete();

        verify(accountsRepository).findAll();
    }

    @Test
    void findAccountByIdShouldReturnAccountWhenExists() {
        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));

        StepVerifier.create(accountsService.findAccountById("acc-1"))
                .expectNext(account)
                .verifyComplete();
    }

    @Test
    void findAccountByIdShouldThrowWhenNotExists() {
        when(accountsRepository.findById("acc-1")).thenReturn(Mono.empty());

        StepVerifier.create(accountsService.findAccountById("acc-1"))
                .expectError(ResourceNotFoundException.class)
                .verify();
    }

    @Test
    void createAccountShouldSaveWhenPersonalNormalAndNoExistingSavings() {
        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "PERSONAL", "NORMAL")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(false));
        when(accountsRepository.countByCustomerIdAndAccountType("cust-1", AccountType.SAVINGS))
                .thenReturn(Mono.just(0L));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(accountsService.createAccount(account, "PERSONAL"))
                .assertNext(saved -> {
                    assertEquals(AccountStatus.ACTIVE, saved.getAccountStatus());
                    assertNotNull(saved.getCreatedAC());
                })
                .verifyComplete();

        verify(accountsRepository).save(any(Account.class));
    }

    @Test
    void createAccountShouldFailWhenPersonalAlreadyHasSavings() {
        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "PERSONAL", "NORMAL")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(false));
        when(accountsRepository.countByCustomerIdAndAccountType("cust-1", AccountType.SAVINGS))
                .thenReturn(Mono.just(1L));

        StepVerifier.create(accountsService.createAccount(account, "PERSONAL"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountsRepository, never()).save(any());
    }

    @Test
    void createAccountShouldSaveVipSavingsWhenHasCreditCard() {
        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "PERSONAL", "VIP")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(true));
        when(accountsRepository.countByCustomerIdAndAccountType("cust-1", AccountType.SAVINGS))
                .thenReturn(Mono.just(0L));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(accountsService.createAccount(account, "PERSONAL"))
                .assertNext(saved -> {
                    assertEquals(AccountStatus.ACTIVE, saved.getAccountStatus());
                    assertNotNull(saved.getCreatedAC());
                })
                .verifyComplete();
    }

    @Test
    void createAccountShouldFailVipWhenNoCreditCard() {
        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "PERSONAL", "VIP")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(false));
        when(accountsRepository.countByCustomerIdAndAccountType("cust-1", AccountType.SAVINGS))
                .thenReturn(Mono.just(0L));

        StepVerifier.create(accountsService.createAccount(account, "PERSONAL"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountsRepository, never()).save(any());
    }

    @Test
    void createAccountShouldFailVipWhenNoMinimumDailyAverage() {
        // VIP savings sin minimumDailyAverage configurado → error de negocio
        SavingsAccountDetails details = (SavingsAccountDetails) account.getAccountDetails();
        details.setMinimumDailyAverage(null);

        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "PERSONAL", "VIP")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(true));
        when(accountsRepository.countByCustomerIdAndAccountType("cust-1", AccountType.SAVINGS))
                .thenReturn(Mono.just(0L));

        StepVerifier.create(accountsService.createAccount(account, "PERSONAL"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountsRepository, never()).save(any());
    }

    @Test
    void createAccountShouldSavePymeCheckingWhenHasCreditCard() {
        // Configura una cuenta corriente para el cliente PYME
        com.nttdata.accounts_service.model.CheckingAccountDetails checkingDetails =
                new com.nttdata.accounts_service.model.CheckingAccountDetails();
        checkingDetails.setMaintenanceFee(new BigDecimal("10.00")); // Será forzado a 0
        checkingDetails.setFreeTransactions(5);
        checkingDetails.setTransactionFee(new BigDecimal("1.50"));
        checkingDetails.setMovements(0);

        Account pymeAccount = new Account();
        pymeAccount.setId("acc-pyme");
        pymeAccount.setCustomerId("cust-1");
        pymeAccount.setAccountType(AccountType.CHECKING);
        pymeAccount.setAccountStatus(AccountStatus.ACTIVE);
        pymeAccount.setAccountBalance(BigDecimal.ZERO);
        pymeAccount.setAccountDetails(checkingDetails);
        pymeAccount.setCreatedAC(LocalDateTime.now());

        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "BUSINESS", "PYME")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(true));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(accountsService.createAccount(pymeAccount, "BUSINESS"))
                .assertNext(saved -> {
                    assertEquals(AccountStatus.ACTIVE, saved.getAccountStatus());
                    // El beneficio PYME fuerza la comisión de mantenimiento a 0
                    com.nttdata.accounts_service.model.CheckingAccountDetails savedDetails =
                            (com.nttdata.accounts_service.model.CheckingAccountDetails) saved.getAccountDetails();
                    assertEquals(BigDecimal.ZERO, savedDetails.getMaintenanceFee());
                })
                .verifyComplete();
    }

    @Test
    void createAccountShouldFailPymeWhenNoCreditCard() {
        // PYME sin tarjeta de crédito → error de negocio
        com.nttdata.accounts_service.model.CheckingAccountDetails checkingDetails =
                new com.nttdata.accounts_service.model.CheckingAccountDetails();
        checkingDetails.setMaintenanceFee(new BigDecimal("10.00"));
        checkingDetails.setFreeTransactions(5);
        checkingDetails.setTransactionFee(new BigDecimal("1.50"));
        checkingDetails.setMovements(0);

        Account pymeAccount = new Account();
        pymeAccount.setId("acc-pyme");
        pymeAccount.setCustomerId("cust-1");
        pymeAccount.setAccountType(AccountType.CHECKING);
        pymeAccount.setAccountStatus(AccountStatus.ACTIVE);
        pymeAccount.setAccountBalance(BigDecimal.ZERO);
        pymeAccount.setAccountDetails(checkingDetails);

        when(customerClient.getCustomer("cust-1"))
                .thenReturn(Mono.just(buildCustomer("cust-1", "BUSINESS", "PYME")));
        when(creditCardClient.hasCreditCard("cust-1")).thenReturn(Mono.just(false));

        StepVerifier.create(accountsService.createAccount(pymeAccount, "BUSINESS"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountsRepository, never()).save(any());
    }

    @Test
    void updateAccountShouldUpdateAndSave() {
        Account updated = new Account();
        updated.setAccountStatus(AccountStatus.ACTIVE);
        updated.setAccountDetails(account.getAccountDetails());

        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(accountsService.updateAccount("acc-1", updated))
                .assertNext(result -> {
                    assertEquals(AccountStatus.ACTIVE, result.getAccountStatus());
                    assertNotNull(result.getUpdatedAC());
                })
                .verifyComplete();

        verify(accountValidator).validateUpdate(account, updated);
        verify(accountsRepository).save(any(Account.class));
    }

    @Test
    void deleteAccountShouldSetInactiveWhenBalanceIsZero() {
        account.setAccountBalance(BigDecimal.ZERO);

        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(accountsService.deleteAccount("acc-1"))
                .verifyComplete();

        verify(accountValidator).validateDelete(account);
        verify(accountsRepository).save(any(Account.class));
    }

    @Test
    void depositShouldIncreaseBalanceWithoutFeeWhenFreeTransaction() {
        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("acc-1"),
                eq(ProductType.ACCOUNT),
                eq(TransactionType.DEPOSIT),
                eq(new BigDecimal("200.00")),
                eq(new BigDecimal("1000.00")),
                eq(new BigDecimal("1200.00")),
                eq("Deposit test")
        )).thenReturn(Mono.empty());

        StepVerifier.create(accountsService.deposit("acc-1", new BigDecimal("200.00"), "Deposit test"))
                .assertNext(result -> assertEquals(new BigDecimal("1200.00"), result.getAccountBalance()))
                .verifyComplete();
    }

    @Test
    void depositShouldApplyFeeWhenFreeTransactionsExceeded() {
        SavingsAccountDetails details = (SavingsAccountDetails) account.getAccountDetails();
        details.setMovements(5);

        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("acc-1"),
                eq(ProductType.ACCOUNT),
                eq(TransactionType.DEPOSIT),
                eq(new BigDecimal("200.00")),
                eq(new BigDecimal("1000.00")),
                eq(new BigDecimal("1198.00")),
                eq("Deposit with fee")
        )).thenReturn(Mono.empty());

        StepVerifier.create(accountsService.deposit("acc-1", new BigDecimal("200.00"), "Deposit with fee"))
                .assertNext(result -> assertEquals(new BigDecimal("1198.00"), result.getAccountBalance()))
                .verifyComplete();
    }

    @Test
    void withdrawalShouldDecreaseBalanceWithoutFeeWhenFreeTransaction() {
        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("acc-1"),
                eq(ProductType.ACCOUNT),
                eq(TransactionType.WITHDRAWAL),
                eq(new BigDecimal("300.00")),
                eq(new BigDecimal("1000.00")),
                eq(new BigDecimal("700.00")),
                eq("Withdrawal test")
        )).thenReturn(Mono.empty());

        StepVerifier.create(accountsService.withdrawal("acc-1", new BigDecimal("300.00"), "Withdrawal test"))
                .assertNext(result -> assertEquals(new BigDecimal("700.00"), result.getAccountBalance()))
                .verifyComplete();
    }

    @Test
    void withdrawalShouldApplyFeeWhenFreeTransactionsExceeded() {
        SavingsAccountDetails details = (SavingsAccountDetails) account.getAccountDetails();
        details.setMovements(5);

        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));
        when(accountsRepository.save(any(Account.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(transactionClient.register(
                eq("acc-1"),
                eq(ProductType.ACCOUNT),
                eq(TransactionType.WITHDRAWAL),
                eq(new BigDecimal("300.00")),
                eq(new BigDecimal("1000.00")),
                eq(new BigDecimal("698.00")),
                eq("Withdrawal with fee")
        )).thenReturn(Mono.empty());

        StepVerifier.create(accountsService.withdrawal("acc-1", new BigDecimal("300.00"), "Withdrawal with fee"))
                .assertNext(result -> assertEquals(new BigDecimal("698.00"), result.getAccountBalance()))
                .verifyComplete();
    }

    @Test
    void withdrawalShouldFailWhenInsufficientBalance() {
        when(accountsRepository.findById("acc-1")).thenReturn(Mono.just(account));

        StepVerifier.create(accountsService.withdrawal("acc-1", new BigDecimal("5000.00"), "Withdrawal test"))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountsRepository, never()).save(any());
    }

    @Test
    void findAccountsByCustomerIdShouldReturnFlux() {
        when(accountsRepository.findByCustomerId("cust-1")).thenReturn(Flux.just(account));

        StepVerifier.create(accountsService.findAccountsByCustomerId("cust-1"))
                .expectNext(account)
                .verifyComplete();
    }
}
