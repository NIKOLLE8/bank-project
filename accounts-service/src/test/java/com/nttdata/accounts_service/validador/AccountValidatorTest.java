package com.nttdata.accounts_service.validador;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nttdata.accounts_service.exception.BusinessRuleException;
import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.model.AccountType;
import com.nttdata.accounts_service.model.CheckingAccountDetails;
import com.nttdata.accounts_service.model.FixedTermAccountDetails;
import com.nttdata.accounts_service.model.SavingsAccountDetails;
import com.nttdata.accounts_service.validator.AccountValidator;

public class AccountValidatorTest {

    // Instancia del validador
    private AccountValidator accountValidator;

    // Método que se ejecuta antes de cada test
    @BeforeEach
    void setUp() {
        accountValidator = new AccountValidator();
    }

    // Test para validar que se puede eliminar una cuenta con saldo cero
    @Test
    void validateDelete_shouldPass_whenBalanceIsZero() {
        Account account = new Account();
        account.setId("acc-1");
        account.setAccountBalance(BigDecimal.ZERO);

        assertDoesNotThrow(() -> accountValidator.validateDelete(account));
    }

    // Test para validar que no se puede eliminar una cuenta con saldo distinto de
    // cero
    @Test
    void validateDelete_shouldThrow_whenBalanceIsNotZero() {
        Account account = new Account();
        account.setId("acc-1");
        account.setAccountBalance(new BigDecimal("100.00"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> accountValidator.validateDelete(account));

        assertTrue(ex.getMessage().contains("must be 0"));
    }

    // Test para validar que no se puede actualizar una cuenta con saldo distinto de
    // cero
    @Test
    void validateUpdate_shouldThrow_whenUpdatedIsNull() {
        Account current = baseSavingsAccount();

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> accountValidator.validateUpdate(current, null));

        assertEquals("Updated account cannot be null.", ex.getMessage());
    }

    // Test para validar que no se puede actualizar una cuenta con saldo distinto de
    // cero
    @Test
    void validateUpdate_shouldThrow_whenStatusIsInactive() {
        Account current = baseSavingsAccount();
        Account updated = baseSavingsAccount();
        updated.setAccountStatus(AccountStatus.INACTIVE);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> accountValidator.validateUpdate(current, updated));

        assertTrue(ex.getMessage().contains("INACTIVE"));
    }

    // Test para validar que no se puede actualizar una cuenta con saldo distinto de
    // cero
    @Test
    void validateUpdate_shouldThrow_whenFixedTermIsBlocked() {
        Account current = new Account();
        current.setId("acc-1");
        current.setAccountType(AccountType.FIXED_TERM);
        current.setAccountDetails(new FixedTermAccountDetails());

        Account updated = new Account();
        updated.setAccountStatus(AccountStatus.BLOCKED);
        updated.setAccountDetails(new FixedTermAccountDetails());

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> accountValidator.validateUpdate(current, updated));

        assertTrue(ex.getMessage().contains("FIXED_TERM accounts cannot be BLOCKED"));
    }

    // Test para validar que no se puede actualizar una cuenta con saldo distinto de
    // cero
    @Test
    void validateUpdate_shouldThrow_whenAccountDetailsTypeChanges() {
        Account current = baseSavingsAccount();

        Account updated = new Account();
        updated.setAccountStatus(AccountStatus.ACTIVE);
        updated.setAccountDetails(new CheckingAccountDetails());

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> accountValidator.validateUpdate(current, updated));

        assertTrue(ex.getMessage().contains("No es posible cambiar el tipo de detalles"));
    }

    // Test para validar que se puede actualizar una cuenta con saldo distinto de
    // cero
    @Test
    void validateUpdate_shouldPass_whenSavingsStaysActiveAndSameDetailsType() {
        Account current = baseSavingsAccount();
        Account updated = baseSavingsAccount();
        updated.setAccountStatus(AccountStatus.ACTIVE);

        assertDoesNotThrow(() -> accountValidator.validateUpdate(current, updated));
    }

    // Método auxiliar para crear una cuenta de ahorros base
    private Account baseSavingsAccount() {
        Account account = new Account();
        account.setId("acc-1");
        account.setAccountType(AccountType.SAVINGS);
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setAccountBalance(BigDecimal.ZERO);
        account.setAccountDetails(new SavingsAccountDetails());
        return account;
    }
}
