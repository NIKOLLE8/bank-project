package com.nttdata.credits_products_service.validador;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nttdata.credits_products_service.exception.BusinessRuleException;
import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;
import com.nttdata.credits_products_service.validator.CreditValidator;

public class CreditValidatorTest {

    private CreditValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CreditValidator();
    }

    @Test
    void validateCreate_shouldPass_whenCreditIsValid() {
        Credit credit = buildValidCredit();

        assertDoesNotThrow(() -> validator.validateCreate(credit));
    }

    @Test
    void validateCreate_shouldThrow_whenAmountIsZero() {
        Credit credit = buildValidCredit();
        credit.setCreditAmount(BigDecimal.ZERO);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateCreate(credit));

        assertEquals("Credit amount must be greater than zero.", ex.getMessage());
    }

    @Test
    void validateCreate_shouldThrow_whenInterestRateIsNegative() {
        Credit credit = buildValidCredit();
        credit.setInterestRate(new BigDecimal("-0.01"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateCreate(credit));

        assertEquals("Interest rate cannot be negative.", ex.getMessage());
    }

    @Test
    void validateCreate_shouldThrow_whenInstallmentsAreInvalid() {
        Credit credit = buildValidCredit();
        credit.setNumberOfInstallments(0);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateCreate(credit));

        assertEquals("Installments must be greater than zero.", ex.getMessage());
    }

    @Test
    void validateCustomerRules_shouldThrow_whenPersonalAlreadyHasPersonalCredit() {
        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateCustomerRules(true, "PERSONAL", CreditType.PERSONAL));

        assertEquals("Personal customer already has a personal credit.", ex.getMessage());
    }

    @Test
    void validateCustomerRules_shouldPass_whenBusinessCustomer() {
        assertDoesNotThrow(() -> validator.validateCustomerRules(true, "BUSINESS", CreditType.PERSONAL));
    }

    @Test
    void validateUpdate_shouldThrow_whenInstallmentsAreNegative() {
        Credit current = buildValidCredit();
        Credit updated = new Credit();
        updated.setNumberOfInstallments(-1);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateUpdate(current, updated));

        assertEquals("Installments cannot be negative.", ex.getMessage());
    }

    @Test
    void validateUpdate_shouldThrow_whenInterestRateIsNegative() {
        Credit current = buildValidCredit();
        Credit updated = new Credit();
        updated.setNumberOfInstallments(12);
        updated.setInterestRate(new BigDecimal("-0.01"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateUpdate(current, updated));

        assertEquals("Interest rate cannot be negative.", ex.getMessage());
    }

    @Test
    void validateUpdate_shouldThrow_whenStatusIsInactive() {
        Credit current = buildValidCredit();
        Credit updated = new Credit();
        updated.setNumberOfInstallments(12);
        updated.setCreditStatus(CreditStatus.INACTIVE);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateUpdate(current, updated));

        assertEquals("INACTIVE status can only be set when deleting the credit.", ex.getMessage());
    }

    @Test
    void validateDelete_shouldThrow_whenBalanceIsPositive() {
        Credit current = buildValidCredit();
        current.setCreditBalance(new BigDecimal("500.00"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateDelete(current));

        assertTrue(ex.getMessage().contains("Cannot delete a credit with outstanding balance"));
    }

    @Test
    void validateDelete_shouldPass_whenBalanceIsZero() {
        Credit current = buildValidCredit();
        current.setCreditBalance(BigDecimal.ZERO);

        assertDoesNotThrow(() -> validator.validateDelete(current));
    }

    @Test
    void validatePayment_shouldThrow_whenAmountIsInvalid() {
        Credit credit = buildValidCredit();

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validatePayment(credit, BigDecimal.ZERO));

        assertEquals("Payment amount must be greater than zero.", ex.getMessage());
    }

    @Test
    void validatePayment_shouldThrow_whenCreditIsInactive() {
        Credit credit = buildValidCredit();
        credit.setCreditStatus(CreditStatus.INACTIVE);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validatePayment(credit, new BigDecimal("50.00")));

        assertEquals("Cannot register a payment on an INACTIVE credit.", ex.getMessage());
    }

    @Test
    void validatePayment_shouldThrow_whenPaymentExceedsBalance() {
        Credit credit = buildValidCredit();
        credit.setCreditBalance(new BigDecimal("100.00"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validatePayment(credit, new BigDecimal("150.00")));

        assertTrue(ex.getMessage().contains("Payment exceeds remaining balance"));
    }

    private Credit buildValidCredit() {
        Credit credit = new Credit();
        credit.setId("cred-1");
        credit.setCustomerId("cust-1");
        credit.setCreditType(CreditType.PERSONAL);
        credit.setCreditAmount(new BigDecimal("10000.00"));
        credit.setInterestRate(new BigDecimal("0.02"));
        credit.setNumberOfInstallments(12);
        credit.setCreditBalance(new BigDecimal("10000.00"));
        credit.setTotalPaid(BigDecimal.ZERO);
        credit.setCreditStatus(CreditStatus.ACTIVE);
        return credit;
    }
}
