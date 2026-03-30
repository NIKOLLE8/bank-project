package com.nttdata.credits_cards_service.validator;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.nttdata.credits_cards_service.exception.BusinessRuleException;
import com.nttdata.credits_cards_service.model.CreditCard;
import com.nttdata.credits_cards_service.model.CreditCardStatus;

import lombok.extern.slf4j.Slf4j;

/**
 * Componente de validación que centraliza las reglas de negocio para las
 * tarjetas de crédito.
 *
 * <p>Realiza validaciones síncronas, lanzando {@link BusinessRuleException}
 * cuando alguna regla no se cumple. Se integra con el flujo reactivo siendo
 * invocado antes de las operaciones del repositorio.
 *
 * <p>Reglas cubiertas:
 * <ul>
 *   <li>El límite de crédito no puede ser menor al saldo actual</li>
 *   <li>El estado {@code INACTIVE} solo puede establecerse mediante soft delete</li>
 *   <li>Solo son válidas las transiciones: ACTIVE ↔ BLOCKED</li>
 *   <li>No se puede eliminar una tarjeta con saldo pendiente</li>
 * </ul>
 *
 * @see BusinessRuleException
 * @see CreditCard
 */
@Component
@Slf4j
public class CreditCardValidator {

    /**
     * Valida los datos de la tarjeta durante una operación de actualización.
     *
     * <p>Delega en {@link #validateCreditLimit} y {@link #validateStatusChange}
     * para cubrir todas las reglas de negocio de la actualización.
     *
     * @param current datos actuales de la tarjeta en base de datos
     * @param updated nuevos datos propuestos para la actualización
     * @throws BusinessRuleException si alguna regla de negocio falla
     */
    public void validateUpdate(CreditCard current, CreditCard updated) {

        log.info("Validating update for credit card: {}", current.getId());

        validateCreditLimit(current, updated);
        validateStatusChange(current, updated);
    }

    /**
     * Valida que la tarjeta pueda ser eliminada (soft delete).
     *
     * <p>Solo se permite eliminar tarjetas con saldo cero (sin deuda pendiente).
     *
     * @param current datos actuales de la tarjeta a eliminar
     * @throws BusinessRuleException si la tarjeta tiene saldo pendiente
     */
    public void validateDelete(CreditCard current) {

        log.info("Validating delete for credit card: {}", current.getId());

        if (current.getCurrentBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessRuleException(
                    "Cannot delete credit card with outstanding balance: "
                            + current.getCurrentBalance());
        }
    }

    /**
     * Valida que el nuevo límite de crédito no sea menor al saldo actual.
     *
     * <p>Si el nuevo límite es menor al saldo actual, el crédito disponible
     * sería negativo, lo cual no está permitido.
     *
     * @param current datos actuales de la tarjeta
     * @param updated nuevos datos propuestos. Si {@code creditLimit} es {@code null},
     *                la validación se omite
     * @throws BusinessRuleException si el nuevo límite es menor al saldo actual
     */
    private void validateCreditLimit(CreditCard current, CreditCard updated) {

        if (updated.getCreditLimit() != null) {
            if (updated.getCreditLimit().compareTo(current.getCurrentBalance()) < 0) {
                throw new BusinessRuleException(
                        "Credit limit cannot be less than current balance: "
                                + current.getCurrentBalance());
            }
        }
    }

    /**
     * Valida que la transición de estado de la tarjeta sea válida.
     *
     * <p>Transiciones permitidas:
     * <ul>
     *   <li>{@code ACTIVE} → {@code BLOCKED}</li>
     *   <li>{@code BLOCKED} → {@code ACTIVE}</li>
     * </ul>
     *
     * <p>El estado {@code INACTIVE} solo puede establecerse mediante el
     * soft delete (endpoint DELETE).
     *
     * @param current datos actuales de la tarjeta
     * @param updated nuevos datos propuestos. Si {@code status} es {@code null},
     *                la validación se omite
     * @throws BusinessRuleException si la transición de estado no es válida
     */
    private void validateStatusChange(CreditCard current, CreditCard updated) {

        if (updated.getStatus() == null) {
            return;
        }

        CreditCardStatus newStatus = updated.getStatus();
        CreditCardStatus currentStatus = current.getStatus();

        // Si no hay cambio real de estado, no es necesario validar
        if (newStatus == currentStatus) {
            return;
        }

        // El estado INACTIVE solo puede asignarse mediante soft delete
        if (newStatus == CreditCardStatus.INACTIVE) {
            throw new BusinessRuleException(
                    "INACTIVE status can only be set when deleting the card.");
        }

        // Solo son válidas las transiciones ACTIVE ↔ BLOCKED
        boolean validTransition =
                (currentStatus == CreditCardStatus.ACTIVE && newStatus == CreditCardStatus.BLOCKED) ||
                (currentStatus == CreditCardStatus.BLOCKED && newStatus == CreditCardStatus.ACTIVE);

        if (!validTransition) {
            throw new BusinessRuleException("Invalid status transition.");
        }
    }
}
