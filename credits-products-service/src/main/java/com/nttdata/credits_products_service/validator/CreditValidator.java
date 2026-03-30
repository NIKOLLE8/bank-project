package com.nttdata.credits_products_service.validator;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.nttdata.credits_products_service.exception.BusinessRuleException;
import com.nttdata.credits_products_service.model.Credit;
import com.nttdata.credits_products_service.model.CreditStatus;
import com.nttdata.credits_products_service.model.CreditType;

import lombok.extern.slf4j.Slf4j;

/**
 * Componente de validación que centraliza las reglas de negocio para los
 * productos de crédito.
 *
 * <p>Lanza {@link BusinessRuleException} cuando alguna regla no se cumple.
 *
 * @see BusinessRuleException
 * @see Credit
 */
@Component
@Slf4j
public class CreditValidator {

    /**
     * Valida los datos del crédito al momento de su creación.
     *
     * @param credit datos del crédito a validar
     * @throws BusinessRuleException si algún campo es inválido
     */
    public void validateCreate(Credit credit) {
        log.info("Validating credit creation");

        if (credit.getCreditAmount() == null ||
                credit.getCreditAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Credit amount must be greater than zero.");
        }
        if (credit.getInterestRate() == null ||
                credit.getInterestRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Interest rate cannot be negative.");
        }
        if (credit.getNumberOfInstallments() <= 0) {
            throw new BusinessRuleException("Installments must be greater than zero.");
        }
        if (credit.getCreditType() == null) {
            throw new BusinessRuleException("Credit type is required.");
        }
        if (credit.getCustomerId() == null || credit.getCustomerId().isBlank()) {
            throw new BusinessRuleException("Customer ID is required.");
        }
    }

    /**
     * Valida reglas de negocio del cliente antes de crear el crédito.
     *
     * <p>Un cliente {@code PERSONAL} no puede tener más de un crédito personal.
     *
     * @param existsCredit {@code true} si ya tiene un crédito del tipo indicado
     * @param customerType tipo de cliente ({@code "PERSONAL"} o {@code "BUSINESS"})
     * @param creditType   tipo de crédito que se intenta crear
     * @throws BusinessRuleException si el cliente personal ya tiene un crédito personal
     */
    public void validateCustomerRules(boolean existsCredit, String customerType, CreditType creditType) {
        log.info("Validating customer business rules");

        if ("PERSONAL".equals(customerType) && creditType == CreditType.PERSONAL && existsCredit) {
            throw new BusinessRuleException("Personal customer already has a personal credit.");
        }
    }

    /**
     * Valida los datos del crédito durante una actualización.
     *
     * @param current datos actuales del crédito
     * @param updated nuevos datos propuestos
     * @throws BusinessRuleException si alguna validación falla
     */
    public void validateUpdate(Credit current, Credit updated) {
        log.info("Validating credit update: {}", current.getId());

        if (updated.getNumberOfInstallments() < 0) {
            throw new BusinessRuleException("Installments cannot be negative.");
        }
        if (updated.getInterestRate() != null &&
                updated.getInterestRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Interest rate cannot be negative.");
        }
        if (updated.getCreditStatus() == CreditStatus.INACTIVE) {
            throw new BusinessRuleException(
                    "INACTIVE status can only be set when deleting the credit.");
        }
    }

    /**
     * Valida que el crédito pueda eliminarse (saldo debe ser cero).
     *
     * @param current crédito a eliminar
     * @throws BusinessRuleException si el crédito tiene saldo pendiente
     */
    public void validateDelete(Credit current) {
        log.info("Validating credit deletion: {}", current.getId());

        if (current.getCreditBalance().compareTo(java.math.BigDecimal.ZERO) > 0) {
            throw new BusinessRuleException(
                    "Cannot delete a credit with outstanding balance: " + current.getCreditBalance());
        }
    }

    /**
     * Valida que el pago a registrar sobre un crédito sea válido.
     *
     * @param credit crédito sobre el que se aplica el pago
     * @param amount monto del pago
     * @throws BusinessRuleException si el monto es inválido, el crédito está
     *                               inactivo o el pago excede el saldo
     */
    public void validatePayment(Credit credit, BigDecimal amount) {
        log.info("Validating payment for credit: {}", credit.getId());

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Payment amount must be greater than zero.");
        }
        if (credit.getCreditStatus() == CreditStatus.INACTIVE) {
            throw new BusinessRuleException("Cannot register a payment on an INACTIVE credit.");
        }
        if (amount.compareTo(credit.getCreditBalance()) > 0) {
            throw new BusinessRuleException(
                    "Payment exceeds remaining balance: " + credit.getCreditBalance());
        }
    }
}
