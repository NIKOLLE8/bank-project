package com.nttdata.credits_cards_service.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nttdata.credits_cards_service.exception.BusinessRuleException;
import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;

public class CreditCardValidatorTest {
    private CreditCardValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CreditCardValidator();
    }

    @Test
    void validateUpdate_shouldPass_whenSameStatusAndValidLimit() {
        CreditCard current = buildBaseCard();
        CreditCard updated = new CreditCard();
        updated.setCreditLimit(new BigDecimal("6000.00"));
        updated.setStatus(CreditCardStatus.ACTIVE);

        assertDoesNotThrow(() -> validator.validateUpdate(current, updated));
    }

    @Test
    void validateUpdate_shouldThrow_whenCreditLimitLessThanCurrentBalance() {
        CreditCard current = buildBaseCard();
        current.setCurrentBalance(new BigDecimal("2000.00"));

        CreditCard updated = new CreditCard();
        updated.setCreditLimit(new BigDecimal("1500.00"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateUpdate(current, updated));

        assertTrue(ex.getMessage().contains("Credit limit cannot be less than current balance"));
    }

    @Test
    void validateUpdate_shouldThrow_whenStatusChangesToInactive() {
        CreditCard current = buildBaseCard();

        CreditCard updated = new CreditCard();
        updated.setStatus(CreditCardStatus.INACTIVE);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateUpdate(current, updated));

        assertEquals("INACTIVE status can only be set when deleting the card.", ex.getMessage());
    }

    @Test
    void validateUpdate_shouldPass_whenStatusChangesFromActiveToBlocked() {
        CreditCard current = buildBaseCard();
        current.setStatus(CreditCardStatus.ACTIVE);

        CreditCard updated = new CreditCard();
        updated.setStatus(CreditCardStatus.BLOCKED);

        assertDoesNotThrow(() -> validator.validateUpdate(current, updated));
    }

    @Test
    void validateUpdate_shouldPass_whenStatusChangesFromBlockedToActive() {
        CreditCard current = buildBaseCard();
        current.setStatus(CreditCardStatus.BLOCKED);

        CreditCard updated = new CreditCard();
        updated.setStatus(CreditCardStatus.ACTIVE);

        assertDoesNotThrow(() -> validator.validateUpdate(current, updated));
    }

    @Test
    void validateUpdate_shouldPass_whenStatusDoesNotChange() {
        CreditCard current = buildBaseCard();
        current.setStatus(CreditCardStatus.BLOCKED);

        CreditCard updated = new CreditCard();
        updated.setStatus(CreditCardStatus.BLOCKED);

        assertDoesNotThrow(() -> validator.validateUpdate(current, updated));
    }

    @Test
    void validateDelete_shouldPass_whenBalanceIsZero() {
        CreditCard current = buildBaseCard();
        current.setCurrentBalance(BigDecimal.ZERO);

        assertDoesNotThrow(() -> validator.validateDelete(current));
    }

    @Test
    void validateDelete_shouldThrow_whenBalanceIsPositive() {
        CreditCard current = buildBaseCard();
        current.setCurrentBalance(new BigDecimal("100.00"));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> validator.validateDelete(current));

        assertTrue(ex.getMessage().contains("Cannot delete credit card with outstanding balance"));
    }

    private CreditCard buildBaseCard() {
        CreditCard card = new CreditCard();
        card.setId("card-1");
        card.setCreditLimit(new BigDecimal("5000.00"));
        card.setCurrentBalance(new BigDecimal("1000.00"));
        card.setAvailableCredit(new BigDecimal("4000.00"));
        card.setStatus(CreditCardStatus.ACTIVE);
        return card;
    }
}
