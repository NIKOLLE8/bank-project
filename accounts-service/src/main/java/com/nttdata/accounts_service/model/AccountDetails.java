package com.nttdata.accounts_service.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * AccountDetails - Interfaz marcadora para los detalles específicos de cada tipo de cuenta.
 *
 * <p>Permite que el campo {@code accountDetails} en {@link Account} sea polimórfico:
 * una misma clase puede contener datos específicos de cuentas de ahorro, corriente o plazo fijo,
 * dependiendo del {@code accountType} del documento.</p>
 *
 * <p>Usa las anotaciones de Jackson {@code @JsonTypeInfo} y {@code @JsonSubTypes} para que
 * la serialización/deserialización JSON funcione correctamente con el tipo concreto adecuado,
 * incluyendo el campo discriminador {@code "accountType"} en el JSON.</p>
 *
 * <p>Implementaciones:</p>
 * <ul>
 *   <li>{@link SavingsAccountDetails} — para cuentas de ahorro (SAVINGS)</li>
 *   <li>{@link CheckingAccountDetails} — para cuentas corrientes (CHECKING)</li>
 *   <li>{@link FixedTermAccountDetails} — para depósitos a plazo fijo (FIXED_TERM)</li>
 * </ul>
 */

// @JsonTypeInfo: Indica a Jackson que incluya metadatos de tipo en el JSON.
// - use = Id.NAME: usa el nombre lógico (string) como discriminador, no el nombre completo de la clase.
// - property = "accountType": nombre del campo JSON que actúa como discriminador de tipo.
//   Al deserializar, Jackson lee este campo para determinar qué clase concreta instanciar.
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "accountType")

// @JsonSubTypes: Mapa de nombres lógicos → clases concretas que implementan esta interfaz.
// Cada @JsonSubTypes.Type asocia un nombre (el valor del discriminador) con su clase Java.
@JsonSubTypes({
        // "CHECKING" en el JSON → instancia CheckingAccountDetails
        @JsonSubTypes.Type(value = CheckingAccountDetails.class, name = "CHECKING"),
        // "SAVINGS" en el JSON → instancia SavingsAccountDetails
        @JsonSubTypes.Type(value = SavingsAccountDetails.class, name = "SAVINGS"),
        // "FIXED_TERM" en el JSON → instancia FixedTermAccountDetails
        @JsonSubTypes.Type(value = FixedTermAccountDetails.class, name = "FIXED_TERM")
})
public interface AccountDetails {
    // Interfaz vacía: su propósito es servir de tipo común para los detalles de cualquier cuenta.
    // El polimorfismo se maneja completamente a través de las anotaciones Jackson anteriores.
}
