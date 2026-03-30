package com.nttdata.customers_service.validator;

import org.springframework.stereotype.Component;

import com.nttdata.customers_service.exception.BusinessRuleException;
import com.nttdata.customers_service.model.Customer;
import com.nttdata.customers_service.model.CustomerStatus;
import com.nttdata.customers_service.model.CustomerType;
import com.nttdata.customers_service.model.DocumentType;

/**
 * Componente de validación que centraliza las reglas de negocio aplicables
 * a los datos del cliente.
 *
 * <p>Realiza validaciones síncronas antes de persistir cualquier cambio,
 * lanzando {@link BusinessRuleException} cuando alguna regla no se cumple.
 * Se integra con el flujo reactivo del servicio siendo invocado antes de
 * las operaciones reactivas del repositorio.
 *
 * @see BusinessRuleException
 * @see Customer
 */
@Component
public class CustomerValidator {

    /**
     * Ejecuta todas las validaciones necesarias al crear un nuevo cliente.
     *
     * <p>Valida en orden:
     * <ol>
     *   <li>Campos requeridos no nulos ni vacíos</li>
     *   <li>Compatibilidad del tipo de documento con el tipo de cliente</li>
     *   <li>Formato y longitud del número de documento</li>
     *   <li>Formato del correo electrónico</li>
     *   <li>Formato del número de teléfono</li>
     * </ol>
     *
     * @param customer datos del cliente a validar
     * @throws BusinessRuleException si alguna validación falla
     */
    public void validateCreate(Customer customer) {
        validateRequiredFields(customer);
        validateDocumentByType(customer);
        validateDocumentDigits(customer);
        validateEmail(customer.getEmail());
        validatePhone(customer.getPhone());
    }

    /**
     * Ejecuta todas las validaciones necesarias al actualizar un cliente existente.
     *
     * <p>Adicionalmente a las validaciones de creación, verifica que el tipo de
     * cliente y el estado no hayan cambiado de formas no permitidas.
     *
     * @param current datos actuales del cliente almacenados en la base de datos
     * @param updated nuevos datos que se desean aplicar al cliente
     * @throws BusinessRuleException si alguna validación falla
     */
    public void validateUpdate(Customer current, Customer updated) {
        validateTypeChange(current, updated);
        validateStatusChange(updated);
        validateDocumentByType(updated);
        validateDocumentDigits(updated);
        validateEmail(updated.getEmail());
        validatePhone(updated.getPhone());
    }

    /**
     * Valida que todos los campos obligatorios del cliente estén presentes
     * y no sean nulos ni vacíos.
     *
     * <p>Campos requeridos: objeto {@code customer}, {@code document},
     * tipo de documento, número de documento, tipo de cliente y nombre completo.
     *
     * @param customer objeto del cliente a validar
     * @throws BusinessRuleException si algún campo requerido es nulo o vacío
     */
    private void validateRequiredFields(Customer customer) {
        if (customer == null) {
            throw new BusinessRuleException("Customer cannot be null.");
        }

        if (customer.getDocument() == null) {
            throw new BusinessRuleException("Document cannot be null.");
        }

        if (customer.getDocument().getType() == null) {
            throw new BusinessRuleException("Document type cannot be null.");
        }

        if (customer.getDocument().getNumber() == null || customer.getDocument().getNumber().isBlank()) {
            throw new BusinessRuleException("Document number cannot be null or blank.");
        }

        if (customer.getType() == null) {
            throw new BusinessRuleException("Customer type cannot be null.");
        }

        if (customer.getFullName() == null || customer.getFullName().isBlank()) {
            throw new BusinessRuleException("Full name cannot be null or blank.");
        }
    }

    /**
     * Valida que el tipo de documento sea compatible con el tipo de cliente.
     *
     * <p>Reglas aplicadas:
     * <ul>
     *   <li>Un cliente {@code PERSONAL} no puede tener documento de tipo {@code RUC}</li>
     *   <li>Un cliente {@code BUSINESS} debe tener obligatoriamente documento de tipo {@code RUC}</li>
     * </ul>
     *
     * @param customer objeto del cliente a validar
     * @throws BusinessRuleException si el documento es incompatible con el tipo de cliente
     */
    private void validateDocumentByType(Customer customer) {
        DocumentType docType = customer.getDocument().getType();
        CustomerType customerType = customer.getType();

        if (customerType == CustomerType.PERSONAL && docType == DocumentType.RUC) {
            throw new BusinessRuleException(
                    "Personal customer cannot have a RUC document.");
        }

        if (customerType == CustomerType.BUSINESS && docType != DocumentType.RUC) {
            throw new BusinessRuleException(
                    "Business customer must have a RUC document.");
        }
    }

    /**
     * Valida que el número de documento tenga el formato y longitud correctos
     * según el tipo de documento.
     *
     * <p>Reglas por tipo de documento:
     * <ul>
     *   <li>{@code DNI} - exactamente 8 dígitos numéricos</li>
     *   <li>{@code CE} - exactamente 9 dígitos numéricos</li>
     *   <li>{@code RUC} - exactamente 11 dígitos numéricos</li>
     *   <li>{@code PASSPORT} - entre 6 y 9 caracteres alfanuméricos</li>
     * </ul>
     *
     * @param customer objeto del cliente a validar
     * @throws BusinessRuleException si el número de documento no cumple el formato esperado
     */
    private void validateDocumentDigits(Customer customer) {
        DocumentType docType = customer.getDocument().getType();
        String docNumber = customer.getDocument().getNumber();

        switch (docType) {
            case DNI:
                // Valida exactamente 8 dígitos numéricos
                if (!docNumber.matches("\\d{8}")) {
                    throw new BusinessRuleException(
                            "DNI must have exactly 8 numeric digits.");
                }
                break;
            case CE:
                // Valida exactamente 9 dígitos numéricos
                if (!docNumber.matches("\\d{9}")) {
                    throw new BusinessRuleException(
                            "CE must have exactly 9 numeric digits.");
                }
                break;
            case RUC:
                // Valida exactamente 11 dígitos numéricos
                if (!docNumber.matches("\\d{11}")) {
                    throw new BusinessRuleException(
                            "RUC must have exactly 11 numeric digits.");
                }
                break;
            case PASSPORT:
                // Valida entre 6 y 9 caracteres alfanuméricos
                if (!docNumber.matches("[a-zA-Z0-9]{6,9}")) {
                    throw new BusinessRuleException(
                            "Passport must have between 6 and 9 alphanumeric characters.");
                }
                break;
        }
    }

    /**
     * Valida que el correo electrónico tenga un formato básico válido.
     *
     * <p>Verifica que el correo no sea nulo y que contenga el carácter {@code @}.
     *
     * @param email correo electrónico a validar
     * @throws BusinessRuleException si el correo es nulo o no contiene {@code @}
     */
    private void validateEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new BusinessRuleException(
                    "Email must contain '@'.");
        }
    }

    /**
     * Valida que el número de teléfono tenga exactamente 9 dígitos numéricos.
     *
     * @param phone número de teléfono a validar
     * @throws BusinessRuleException si el teléfono es nulo o no tiene 9 dígitos numéricos
     */
    private void validatePhone(String phone) {
        if (phone == null || !phone.matches("\\d{9}")) {
            throw new BusinessRuleException(
                    "Phone must have a maximum of 9 numeric digits.");
        }
    }

    /**
     * Valida que el tipo de cliente no sea modificado durante una actualización.
     *
     * <p>El tipo de cliente ({@code PERSONAL} o {@code BUSINESS}) es inmutable
     * una vez que el cliente ha sido creado en el sistema.
     *
     * @param current datos actuales del cliente
     * @param updated nuevos datos propuestos para el cliente
     * @throws BusinessRuleException si se intenta cambiar el tipo de cliente
     */
    private void validateTypeChange(Customer current, Customer updated) {
        if (!current.getType().equals(updated.getType())) {
            throw new BusinessRuleException(
                    "Customer type cannot be changed from "
                            + current.getType() + " to " + updated.getType() + ".");
        }
    }

    /**
     * Valida que el estado del cliente no sea establecido como {@code INACTIVE}
     * directamente mediante una actualización.
     *
     * <p>El estado {@code INACTIVE} solo puede ser asignado internamente
     * a través de la operación de eliminación lógica (soft delete).
     *
     * @param updated datos actualizados del cliente
     * @throws BusinessRuleException si se intenta establecer el estado {@code INACTIVE}
     *                               directamente
     */
    private void validateStatusChange(Customer updated) {
        if (updated.getStatus() == CustomerStatus.INACTIVE) {
            throw new BusinessRuleException(
                    "Status INACTIVE can only be set by deleting the customer.");
        }
    }
}
