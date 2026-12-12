package com.factory;

import com.dto.paymentmethod.PaymentMethodCreationDTO;
import com.dto.paymentmethod.PaymentMethodUpdateDTO;
import com.enums.PaymentMethodModifierType;
import com.model.PaymentMethod;

import static com.test_constant.PaymentMethodTestConstants.CreationValidData.*;
import static com.test_constant.PaymentMethodTestConstants.UpdateValidData.*;

public class PaymentMethodTestDataFactory {

    public static PaymentMethodCreationDTO buildValidPaymentMethodCreationDTO() {

        return PaymentMethodCreationDTO.builder()
                .name(PAYMENT_METHOD_NAME)
                .description(PAYMENT_METHOD_DESCRIPTION)
                .priceModifierType(PAYMENT_METHOD_MODIFIER_TYPE)
                .priceModifier(PAYMENT_METHOD_PRICE_MODIFIER_VALUE)
                .build();
    }

    public static PaymentMethodUpdateDTO buildValidPaymentMethodUpdateDTO() {

        return PaymentMethodUpdateDTO.builder()
                .newName(UPDATED_PAYMENT_METHOD_NAME)
                .newDescription(UPDATED_PAYMENT_METHOD_DESCRIPTION)
                .isActive(PAYMENT_METHOD_IS_ACTIVE)
                .newModifierType(UPDATED_PAYMENT_METHOD_MODIFIER_TYPE)
                .priceModifier(UPDATED_PRICE_MODIFIER_VALUE)
                .build();
    }

    public static PaymentMethod buildValidPaymentMethod() {

        return PaymentMethod.builder()
                .paymentMethodID(PAYMENT_METHOD_ID)
                .name(PAYMENT_METHOD_NAME)
                .description(PAYMENT_METHOD_DESCRIPTION)
                .isActive(PAYMENT_METHOD_IS_ACTIVE)
                .createdAt(REGISTERED_DATE)
                .modifierType(PAYMENT_METHOD_MODIFIER_TYPE)
                .priceModifier(PAYMENT_METHOD_PRICE_MODIFIER_VALUE)
                .build();
    }

    /**
     * Metodo parametrizado para crear PaymentMethodCreationDTO con todos los campos específicos.
     * Consumen las constantes de PaymentMethodTestConstants para reducir duplicación en tests.
     *
     * @param name Nombre del metodo de pago
     * @param description Descripción del metodo de pago
     * @param modifierType Tipo de modificador de precio
     * @param priceModifier Valor del modificador de precio
     * @return DTO de creación de metodo de pago
     */
    public static PaymentMethodCreationDTO buildPaymentMethodCreationDTO(
            String name,
            String description,
            PaymentMethodModifierType modifierType,
            Double priceModifier) {

        return PaymentMethodCreationDTO.builder()
                .name(name)
                .description(description)
                .priceModifierType(modifierType)
                .priceModifier(priceModifier)
                .build();
    }
}