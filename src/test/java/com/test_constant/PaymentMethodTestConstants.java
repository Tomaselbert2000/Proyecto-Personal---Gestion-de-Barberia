package com.test_constant;

import com.enums.PaymentMethodModifierType;
import com.utils.strings.RegexPatterns;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static com.service.helper.ServiceTestVerificationHelper.addTabs;
import static com.service.helper.ServiceTestVerificationHelper.returnAsLowercase;
import static com.test_constant.PaymentMethodTestConstants.CreationValidData.PAYMENT_METHOD_NAME;

public final class PaymentMethodTestConstants {

    public static final class CreationValidData {

        public static final Long PAYMENT_METHOD_ID = 1L;
        public static final LocalDate REGISTERED_DATE = LocalDate.of(2026, 1, 1);
        public static final String PAYMENT_METHOD_NAME = "Mercado Pago";
        public static final String PAYMENT_METHOD_DESCRIPTION = "Pasarela de pagos de Mercado Libre SRL";
        public static final PaymentMethodModifierType PAYMENT_METHOD_MODIFIER_TYPE = PaymentMethodModifierType.RECARGO;
        public static final Double PAYMENT_METHOD_PRICE_MODIFIER_VALUE = 0.06;
    }

    public static final class UpdateValidData {

        public static final String UPDATED_PAYMENT_METHOD_NAME = "PayPal";
        public static final String UPDATED_PAYMENT_METHOD_NAME_NORMALIZED = "Paypal";
        public static final String UPDATED_PAYMENT_METHOD_DESCRIPTION = "Pasarela de pagos global";
        public static final PaymentMethodModifierType UPDATED_PAYMENT_METHOD_MODIFIER_TYPE = PaymentMethodModifierType.DESCUENTO;
        public static final Double UPDATED_PRICE_MODIFIER_VALUE = 0.10;
        public static final Boolean PAYMENT_METHOD_IS_ACTIVE = true;
    }

    public static final class MapperData {

        public static final Clock PAYMENT_METHOD_TEST_CLOCK = Clock.fixed(Instant.parse("2026-01-01T15:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));
        public static final String PAYMENT_METHOD_NAME_WITH_SPACES = addTabs(PAYMENT_METHOD_NAME);
        public static final String LOWERCASE_PAYMENT_METHOD_NAME = returnAsLowercase(PAYMENT_METHOD_NAME);
    }

    public static final class InvalidData {

        public static final String PAYMENT_METHOD_INVALID_NAME = "M3rc@d0 PAgø";
        public static final String PAYMENT_METHOD_NAME_TOO_SHORT = "xyz";
        public static final String PAYMENT_METHOD_NAME_TOO_LONG = "mUGjjPTHbRqvudfetqPvuCYdAuieHfUgawyvuynycXwMnJpVnmJHKHFZQAfqhUrYEFfkTgWrxXJNgnZwJnFpdCgRLZDAweVnpDJiWkxBXRdDMeDduCuHLzSf";
        public static final String PAYMENT_METHOD_DESCRIPTION_TOO_LONG = RegexPatterns.returnLoremIpsum();
        public static final Double PAYMENT_METHOD_NEGATIVE_PRICE_MODIFIER_VALUE = -0.05;
    }

    public static final class ListTestConstants {

        public static final String[] LIST_TEST_NAMES = {
                "Visa",
                "Mastercard",
                "American Express",
                "PayPal"
        };

        public static final String[] LIST_TEST_DESCRIPTIONS = {
                "Tarjeta Visa",
                "Tarjeta Mastercard",
                "Tarjeta American Express",
                "PayPal"
        };

        public static final PaymentMethodModifierType[] LIST_TEST_MODIFIER_TYPES = {
                PaymentMethodModifierType.TODOS,
                PaymentMethodModifierType.DESCUENTO,
                PaymentMethodModifierType.RECARGO,
                PaymentMethodModifierType.NINGUNO
        };

        public static final Double[] LIST_TEST_PRICE_MODIFIERS = {
                0.0,
                5.0,
                10.0,
                0.0
        };
    }

    public static final class LiveSearchConstants {

        public static final String LIVE_SEARCH_NAME_PARTIAL = "Visa";
        public static final String LIVE_SEARCH_NAME_ACTIVA = "Visa Activa";
        public static final String LIVE_SEARCH_NAME_INACTIVA = "Visa Inactiva";

        public static final String MASTERCARD_SEARCH_NAME = "Mastercard";
        public static final String AMEX_SEARCH_NAME = "American Express";
        public static final String PAYPAL_SEARCH_NAME = "PayPal";
    }

    public static final class ActiveInactiveTestConstants {

        public static final String[] ACTIVE_TEST_NAMES = {
                "Visa Activa",
                "Mastercard Activa",
                "American Express Activa",
                "PayPal Activa"
        };

        public static final String[] ACTIVE_TEST_DESCRIPTIONS = {
                "Tarjeta Visa activa",
                "Tarjeta Mastercard activa",
                "Tarjeta American Express activa",
                "Tarjeta PayPal activa"
        };

        public static final String[] INACTIVE_TEST_NAMES = {
                "Visa Inactiva",
                "Mastercard Inactiva",
                "American Express Inactiva",
                "PayPal Inactiva"
        };

        public static final String[] INACTIVE_TEST_DESCRIPTIONS = {
                "Tarjeta Visa inactiva",
                "Tarjeta Mastercard inactiva",
                "Tarjeta American Express inactiva",
                "Tarjeta PayPal inactiva"
        };
    }

    public static final class AllModifierTypesConstants {

        public static final PaymentMethodModifierType[] ALL_MODIFIER_TYPES = {
                PaymentMethodModifierType.TODOS,
                PaymentMethodModifierType.DESCUENTO,
                PaymentMethodModifierType.RECARGO,
                PaymentMethodModifierType.NINGUNO
        };
    }

    public static final class PriceModifierValuesConstants {

        public static final Double[] ALL_PRICE_MODIFIERS = {
                0.0,
                5.0,
                10.0,
                1.0,
                1.05,
                1.1,
                1.15
        };

        public static final String SPECIFIC_RECARGO_NAME = "Visa";
        public static final String SPECIFIC_RECARGO_DESCRIPTION = "Tarjeta Visa con recargo";

        public static final String SPECIFIC_DESCUENTO_NAME = "Mastercard";
        public static final String SPECIFIC_DESCUENTO_DESCRIPTION = "Tarjeta Mastercard con descuento";

        public static final String SPECIFIC_NINGUNO_NAME = "PayPal";
        public static final String SPECIFIC_NINGUNO_DESCRIPTION = "PayPal sin modificador";
    }
}
