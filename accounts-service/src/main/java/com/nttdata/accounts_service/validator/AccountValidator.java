package com.nttdata.accounts_service.validator;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.nttdata.accounts_service.exception.BusinessRuleException;
import com.nttdata.accounts_service.model.Account;
import com.nttdata.accounts_service.model.AccountDetails;
import com.nttdata.accounts_service.model.AccountStatus;
import com.nttdata.accounts_service.model.AccountType;

import lombok.extern.slf4j.Slf4j;

//Clase que valida las reglas de negocio para las cuentas
@Component

// Log para depuración
@Slf4j

public class AccountValidator {

    // Metodo que valida las reglas de negocio para actualizar una cuenta
    public void validateUpdate(Account current, Account updated) {

        // Validacion de que la cuenta actual no sea nula
        if (current == null) {
            throw new BusinessRuleException("Current account cannot be null.");
        }

        // Validacion de que la cuenta actualizada no sea nula
        if (updated == null) {
            throw new BusinessRuleException("Updated account cannot be null.");
        }

        // Validacion de que el estado de la cuenta no sea nulo
        if (updated.getAccountStatus() == null) {
            throw new BusinessRuleException("Account status cannot be null.");
        }

        // Validacion de que los detalles de la cuenta no sean nulos
        if (updated.getAccountDetails() == null) {
            throw new BusinessRuleException("Account details cannot be null.");
        }

        // Validacion de que el cambio de estado de la cuenta sea valido
        validateStatusChange(current, updated);
        // Validacion de que el cambio de tipo de cuenta sea valido
        validateAccountDetailsType(current, updated);
    }

    // Metodo que valida las reglas de negocio para eliminar una cuenta
    public void validateDelete(Account current) {

        // Validacion de que la cuenta no sea nula
        if (current == null) {
            throw new BusinessRuleException("Account cannot be null.");
        }

        log.info("Validating account deletion for account: {}", current.getId());

        // Validacion de que el saldo de la cuenta no sea nulo
        if (current.getAccountBalance() == null) {
            throw new BusinessRuleException("Account balance cannot be null.");
        }

        // Validacion de que el saldo de la cuenta sea 0
        if (current.getAccountBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessRuleException(
                    "Account cannot be deleted because it has a balance of "
                            + current.getAccountBalance() + ". It must be 0 to delete.");
        }
    }

    // Metodo que valida las reglas de negocio para el cambio de estado de una
    // cuenta
    private void validateStatusChange(Account current, Account updated) {

        log.info("Validating status change for account: {}", current.getId());

        // Obtener el nuevo estado de la cuenta
        AccountStatus newStatus = updated.getAccountStatus();

        // Validacion de que el estado de la cuenta no sea inactivo
        if (newStatus == AccountStatus.INACTIVE) {
            throw new BusinessRuleException(
                    "Status INACTIVE can only be set by deleting the account.");
        }

        // Validacion de que el tipo de cuenta no sea fijo
        if (current.getAccountType() == AccountType.FIXED_TERM
                && newStatus == AccountStatus.BLOCKED) {
            throw new BusinessRuleException(
                    "FIXED_TERM accounts cannot be BLOCKED.");
        }

        // Validacion de que el tipo de cuenta no sea de ahorro o corriente
        if ((current.getAccountType() == AccountType.SAVINGS
                || current.getAccountType() == AccountType.CHECKING)
                && newStatus != AccountStatus.ACTIVE
                && newStatus != AccountStatus.BLOCKED) {
            throw new BusinessRuleException(
                    "SAVINGS and CHECKING accounts only support ACTIVE or BLOCKED status.");
        }

        // Validacion de que el tipo de cuenta sea fijo
        if (current.getAccountType() == AccountType.FIXED_TERM
                && newStatus != AccountStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "FIXED_TERM accounts only support ACTIVE status while enabled.");
        }
    }

    // Metodo que valida las reglas de negocio para el cambio de tipo de cuenta
    private void validateAccountDetailsType(Account current, Account updated) {

        log.info("Validating account details type change for account: {}", current.getId());

        // Validacion de que los detalles de la cuenta no sean nulos
        if (current.getAccountDetails() == null) {
            throw new BusinessRuleException("Current account details cannot be null.");
        }

        // Obtener el tipo de detalles de la cuenta
        Class<? extends AccountDetails> editedAccountDetails = updated.getAccountDetails().getClass();
        Class<? extends AccountDetails> selectedAccountDetails = current.getAccountDetails().getClass();

        // Validacion de que el tipo de detalles de la cuenta no sea diferente
        if (!selectedAccountDetails.equals(editedAccountDetails)) {
            log.error("Intento fallido de cambiar tipo de cuenta de {} a {}",
                    selectedAccountDetails.getSimpleName(), editedAccountDetails.getSimpleName());

            throw new BusinessRuleException(
                    "No es posible cambiar el tipo de detalles de la cuenta. La cuenta es de tipo "
                            + selectedAccountDetails.getSimpleName());
        }
    }

}
