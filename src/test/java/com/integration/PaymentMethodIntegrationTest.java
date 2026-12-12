package com.integration;

import com.abstract_test_class.BaseIntegrationTest;
import com.dto.paymentmethod.PaymentMethodCreationDTO;
import com.dto.paymentmethod.PaymentMethodInfoDTO;
import com.dto.paymentmethod.PaymentMethodUpdateDTO;
import com.enums.PaymentMethodModifierType;
import com.enums.PaymentMethodStatus;
import com.exceptions.paymentmethod.DuplicatedPaymentMethodNameException;
import com.exceptions.paymentmethod.PaymentMethodNotFoundException;
import com.model.PaymentMethod;
import com.repository.PaymentMethodRepository;
import com.service.interfaces.PaymentMethodService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.Arguments;

import java.util.List;
import java.util.stream.Stream;

import static com.factory.PaymentMethodTestDataFactory.*;
import static com.test_constant.PaymentMethodTestConstants.ActiveInactiveTestConstants.*;
import static com.test_constant.PaymentMethodTestConstants.ListTestConstants.*;
import static com.test_constant.PaymentMethodTestConstants.LiveSearchConstants.LIVE_SEARCH_NAME_ACTIVA;
import static com.test_constant.PaymentMethodTestConstants.LiveSearchConstants.MASTERCARD_SEARCH_NAME;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.ALL_PRICE_MODIFIERS;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.SPECIFIC_DESCUENTO_DESCRIPTION;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.SPECIFIC_DESCUENTO_NAME;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.SPECIFIC_NINGUNO_DESCRIPTION;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.SPECIFIC_NINGUNO_NAME;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.SPECIFIC_RECARGO_DESCRIPTION;
import static com.test_constant.PaymentMethodTestConstants.PriceModifierValuesConstants.SPECIFIC_RECARGO_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

public class PaymentMethodIntegrationTest extends BaseIntegrationTest<
        PaymentMethodRepository,
        PaymentMethodCreationDTO,
        PaymentMethodUpdateDTO,
        PaymentMethodInfoDTO,
        PaymentMethodService,
        PaymentMethod> {

    protected static Stream<Arguments> modifierTypesTestData() {
        return Stream.of(
                Arguments.of(SPECIFIC_RECARGO_NAME, SPECIFIC_RECARGO_DESCRIPTION, PaymentMethodModifierType.RECARGO, ALL_PRICE_MODIFIERS[2]),
                Arguments.of(SPECIFIC_DESCUENTO_NAME, SPECIFIC_DESCUENTO_DESCRIPTION, PaymentMethodModifierType.DESCUENTO, ALL_PRICE_MODIFIERS[1]),
                Arguments.of(SPECIFIC_NINGUNO_NAME, SPECIFIC_NINGUNO_DESCRIPTION, PaymentMethodModifierType.NINGUNO, ALL_PRICE_MODIFIERS[0])
        );
    }

    protected static Stream<Arguments> activeInactiveTestData() {
        return Stream.of(
                Arguments.of(ACTIVE_TEST_NAMES[0], true),
                Arguments.of(INACTIVE_TEST_NAMES[1], false)
        );
    }

    protected static Stream<Arguments> deleteTestNames() {
        return Stream.of(
                Arguments.of(LIST_TEST_NAMES[0]),
                Arguments.of(LIST_TEST_NAMES[1]),
                Arguments.of(LIST_TEST_NAMES[2])
        );
    }

    protected static Stream<Arguments> updateTestData() {
        return Stream.of(
                Arguments.of("Visa Original", "Mastercard", true, "Mastercard"),
                Arguments.of("Visa Dup", "Visa Dup", true, "Visa Dup"),
                Arguments.of("Visa Original", "Mastercard Dup", false, "Mastercard Dup")
        );
    }

    protected static Stream<Arguments> toggleTestData() {
        return Stream.of(
                Arguments.of(true, false),
                Arguments.of(false, true)
        );
    }

    protected static Stream<Arguments> liveSearchNameTestData() {
        return Stream.of(
                Arguments.of(LIST_TEST_NAMES[0], LIST_TEST_NAMES[0], PaymentMethodModifierType.TODOS, ALL_PRICE_MODIFIERS[0], LIST_TEST_NAMES[0], null, null, 1),
                Arguments.of(LIST_TEST_NAMES[1], LIST_TEST_NAMES[1], PaymentMethodModifierType.DESCUENTO, ALL_PRICE_MODIFIERS[1], LIST_TEST_NAMES[1], null, null, 1),
                Arguments.of(LIST_TEST_NAMES[2], LIST_TEST_NAMES[2], PaymentMethodModifierType.RECARGO, ALL_PRICE_MODIFIERS[2], null, null, null, 0),
                Arguments.of("Vis", LIST_TEST_NAMES[0], PaymentMethodModifierType.TODOS, ALL_PRICE_MODIFIERS[0], LIST_TEST_NAMES[0], null, null, 1)
        );
    }

    protected static Stream<Arguments> liveSearchStatusTestData() {
        return Stream.of(
                Arguments.of(ACTIVE_TEST_NAMES[0], ACTIVE_TEST_NAMES[0], PaymentMethodModifierType.TODOS, ALL_PRICE_MODIFIERS[0], ACTIVE_TEST_NAMES[0], PaymentMethodStatus.ACTIVO, PaymentMethodStatus.ACTIVO, 1),
                Arguments.of(INACTIVE_TEST_NAMES[1], INACTIVE_TEST_NAMES[1], PaymentMethodModifierType.DESCUENTO, ALL_PRICE_MODIFIERS[1], INACTIVE_TEST_NAMES[1], PaymentMethodStatus.INACTIVO, PaymentMethodStatus.INACTIVO, 1)
        );
    }

    protected static Stream<Arguments> liveSearchModifierTestData() {
        return Stream.of(
                Arguments.of("Visa Recargo", SPECIFIC_RECARGO_DESCRIPTION, PaymentMethodModifierType.RECARGO, ALL_PRICE_MODIFIERS[2], "Visa Recargo", null, PaymentMethodModifierType.RECARGO, 1),
                Arguments.of("Mastercard Descuento", SPECIFIC_DESCUENTO_DESCRIPTION, PaymentMethodModifierType.DESCUENTO, ALL_PRICE_MODIFIERS[1], "Mastercard Descuento", null, PaymentMethodModifierType.DESCUENTO, 1),
                Arguments.of("PayPal Ninguno", SPECIFIC_NINGUNO_DESCRIPTION, PaymentMethodModifierType.NINGUNO, ALL_PRICE_MODIFIERS[0], "PayPal Ninguno", null, PaymentMethodModifierType.NINGUNO, 1)
        );
    }

    @Override
    protected void init() {
        creationDTO = buildValidPaymentMethodCreationDTO();
        updateDTO = buildValidPaymentMethodUpdateDTO();
    }

    @Override
    protected void createDefaultEntity() {

        service.registerNewPaymentMethod(creationDTO);
    }

    @Override
    protected void deleteDefaultEntity(Long id) {

        service.deletePaymentMethod(id);
    }

    @Override
    protected void updateEntity(Long id, PaymentMethodUpdateDTO dto) {

    }

    @Override
    protected PaymentMethodInfoDTO getInfoDTO(Long id) {

        return null;
    }

    @BeforeEach
    public void beforeEach() {

        init();
    }

    protected void setupEmptyRepository() {

        repository.deleteAll();
    }

    protected void registerPaymentMethod(
            String name,
            String description,
            PaymentMethodModifierType modifierType,
            Double priceModifier
    ) {

        var dto = buildPaymentMethodCreationDTO(name, description, modifierType, priceModifier);
        service.registerNewPaymentMethod(dto);
    }

    protected Long getFirstPaymentMethodId() {

        var list = service.getPaymentMethodsList();

        assertEquals(1, list.size());

        return list.getFirst().getId();
    }

    protected PaymentMethodUpdateDTO createUpdateDTO(
            String newName,
            PaymentMethodModifierType modifierType,
            Double priceModifier,
            Boolean isActive
    ) {

        return PaymentMethodUpdateDTO.builder()
                .newName(newName)
                .newModifierType(modifierType)
                .priceModifier(priceModifier)
                .isActive(isActive)
                .build();
    }

    protected void toggleStatusAndVerify(Long id, Boolean expectedState) {

        service.togglePaymentMethodStatus(id);

        var result = service.getPaymentMethodsList();

        assertEquals(1, result.size());
        assertEquals(expectedState, result.getFirst().getIsActive());
    }

    @Test
    @DisplayName("Dado repositorio con métodos de pago, al obtener lista completa, deberá retornar todos los métodos de pago")
    void givenRepositoryWithPaymentMethods_WhenGettingFullList_ThenReturnsAllPaymentMethods() {
        setupEmptyRepository();

        registerPaymentMethod(
                LIST_TEST_NAMES[0],
                LIST_TEST_DESCRIPTIONS[0],
                LIST_TEST_MODIFIER_TYPES[0],
                LIST_TEST_PRICE_MODIFIERS[0]
        );
        registerPaymentMethod(
                LIST_TEST_NAMES[1],
                LIST_TEST_DESCRIPTIONS[1],
                LIST_TEST_MODIFIER_TYPES[1],
                LIST_TEST_PRICE_MODIFIERS[1]
        );
        registerPaymentMethod(
                LIST_TEST_NAMES[2],
                LIST_TEST_DESCRIPTIONS[2],
                LIST_TEST_MODIFIER_TYPES[2],
                LIST_TEST_PRICE_MODIFIERS[2]
        );

        List<PaymentMethodInfoDTO> fullList = service.getPaymentMethodsList();

        assertEquals(3, fullList.size());

        assertEquals(LIST_TEST_NAMES[0], fullList.get(0).getName());
        assertEquals(LIST_TEST_NAMES[1], fullList.get(1).getName());
        assertEquals(LIST_TEST_NAMES[2], fullList.get(2).getName());
    }

    @Test
    @DisplayName("Dado repositorio con métodos de pago activos e inactivos, al obtener conteo de métodos de pago activos, deberá retornar cantidad correcta desde BD")
    void givenEmptyRepository_WhenGettingActivePaymentMethodCount_ThenReturnsCorrectCountFromDb() {

        setupEmptyRepository();

        Long activeCount = service.getPaymentMethodCountMarkedAsActive();

        assertEquals(0, activeCount);
    }

    @Test
    @DisplayName("Dado nombre de método de pago que ya existe, al intentar registrar nuevo método con ese nombre, deberá lanzar DuplicatedPaymentMethodNameException")
    void givenExistingPaymentMethod_WhenRegisteringNewPaymentMethodWithDuplicateName_ThenThrowsDuplicatedPaymentMethodNameException() {

        setupEmptyRepository();

        service.registerNewPaymentMethod(creationDTO);

        assertThrows(
                DuplicatedPaymentMethodNameException.class,
                () -> service.registerNewPaymentMethod(creationDTO)
        );
    }

    @Test
    @DisplayName("Dado repositorio vacío, al registrar método de pago con diferentes tipos de modificadores, deberá permitir registro exitoso")
    void givenEmptyRepository_WhenRegisteringPaymentMethodWithDifferentModifierTypes_ThenAllowsSuccessfulRegistration() {

        setupEmptyRepository();

        registerPaymentMethod(
                SPECIFIC_RECARGO_NAME,
                SPECIFIC_RECARGO_DESCRIPTION,
                PaymentMethodModifierType.RECARGO,
                10.0
        );
        registerPaymentMethod(
                SPECIFIC_DESCUENTO_NAME,
                SPECIFIC_DESCUENTO_DESCRIPTION,
                PaymentMethodModifierType.DESCUENTO,
                5.0
        );
        registerPaymentMethod(
                SPECIFIC_NINGUNO_NAME,
                SPECIFIC_NINGUNO_DESCRIPTION,
                PaymentMethodModifierType.NINGUNO,
                0.0
        );

        assertEquals(3, repository.count());
    }

    @Test
    @DisplayName("Dado repositorio vacío, al obtener lista de métodos de pago, deberá retornar lista vacía")
    void givenEmptyRepository_WhenGettingPaymentMethodsList_ThenReturnsEmptyList() {

        setupEmptyRepository();

        List<PaymentMethodInfoDTO> emptyList = service.getPaymentMethodsList();
        assertEquals(0, emptyList.size());
    }

    @Test
    @DisplayName("Dado repositorio con métodos de pago activos e inactivos, al obtener lista completa, deberá incluir todos independientemente de estado")
    void givenRepositoryWithActiveAndInactivePaymentMethods_WhenGettingFullList_ThenReturnsAllRegardlessOfStatus() {

        setupEmptyRepository();

        registerPaymentMethod(
                ACTIVE_TEST_NAMES[0],
                ACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.TODOS,
                0.0
        );
        registerPaymentMethod(
                INACTIVE_TEST_NAMES[1],
                INACTIVE_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                5.0
        );

        List<PaymentMethodInfoDTO> fullList = service.getPaymentMethodsList();

        assertEquals(2, fullList.size());

        assertEquals(ACTIVE_TEST_NAMES[0], fullList.get(0).getName());
        assertEquals(INACTIVE_TEST_NAMES[1], fullList.get(1).getName());
    }

    @Test
    @DisplayName("Dado filtros de nombre y estado, al buscar en vivo, deberá retornar resultados filtrados correctamente por nombre")
    void givenFilters_WhenLiveSearchingWithPartialName_ThenReturnsFilteredResultsByName() {

        setupEmptyRepository();

        registerPaymentMethod(
                LIST_TEST_NAMES[0],
                LIST_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.TODOS,
                LIST_TEST_PRICE_MODIFIERS[0]
        );
        registerPaymentMethod(
                LIST_TEST_NAMES[1],
                LIST_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                LIST_TEST_PRICE_MODIFIERS[1]
        );
        registerPaymentMethod(
                LIST_TEST_NAMES[2],
                LIST_TEST_DESCRIPTIONS[2],
                PaymentMethodModifierType.RECARGO,
                LIST_TEST_PRICE_MODIFIERS[2]
        );
        registerPaymentMethod(
                LIST_TEST_NAMES[3],
                LIST_TEST_DESCRIPTIONS[3],
                PaymentMethodModifierType.NINGUNO,
                LIST_TEST_PRICE_MODIFIERS[3]
        );

        List<PaymentMethodInfoDTO> filteredList = service.liveSearch(LIST_TEST_NAMES[0], null, null);

        assertEquals(1, filteredList.size());
        assertEquals(LIST_TEST_NAMES[0], filteredList.getFirst().getName());
    }

    @Test
    @DisplayName("Dado filtros de nombre y estado ACTIVO, al buscar en vivo, deberá retornar solo métodos de pago activos")
    void givenFilters_WhenLiveSearchingWithActiveStatus_ThenReturnsOnlyActivePaymentMethods() {
        setupEmptyRepository();

        registerPaymentMethod(
                ACTIVE_TEST_NAMES[0],
                ACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.TODOS,
                0.0
        );
        registerPaymentMethod(
                ACTIVE_TEST_NAMES[1],
                ACTIVE_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                5.0
        );
        registerPaymentMethod(
                INACTIVE_TEST_NAMES[2],
                INACTIVE_TEST_DESCRIPTIONS[2],
                PaymentMethodModifierType.RECARGO,
                10.0
        );
        registerPaymentMethod(
                INACTIVE_TEST_NAMES[3],
                INACTIVE_TEST_DESCRIPTIONS[3],
                PaymentMethodModifierType.NINGUNO,
                0.0
        );

        List<PaymentMethodInfoDTO> activeResults = service.liveSearch(
                LIVE_SEARCH_NAME_ACTIVA,
                PaymentMethodStatus.ACTIVO,
                null
        );

        assertEquals(1, activeResults.size());
        assertEquals(ACTIVE_TEST_NAMES[0], activeResults.getFirst().getName());
    }

    @Test
    @DisplayName("Dado filtros de nombre y estado INACTIVO, al buscar en vivo, deberá retornar solo métodos de pago inactivos")
    void givenFilters_WhenLiveSearchingWithInactiveStatus_ThenReturnsOnlyInactivePaymentMethods() {
        setupEmptyRepository();

        registerPaymentMethod(
                INACTIVE_TEST_NAMES[1],
                INACTIVE_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                ALL_PRICE_MODIFIERS[5]
        );
        registerPaymentMethod(
                ACTIVE_TEST_NAMES[1],
                ACTIVE_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                ALL_PRICE_MODIFIERS[4]
        );
        registerPaymentMethod(
                INACTIVE_TEST_NAMES[0],
                INACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.RECARGO,
                ALL_PRICE_MODIFIERS[5]
        );
        registerPaymentMethod(
                ACTIVE_TEST_NAMES[0],
                ACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.NINGUNO,
                ALL_PRICE_MODIFIERS[3]
        );

        List<PaymentMethodInfoDTO> createdMethods = service.getPaymentMethodsList();
        assertEquals(4, createdMethods.size());

        for (PaymentMethodInfoDTO method : createdMethods) {
            if (method.getName().contains("Inactiva")) {
                PaymentMethodUpdateDTO deactivateDTO = PaymentMethodUpdateDTO.builder()
                        .isActive(false)
                        .build();
                service.updatePaymentMethod(method.getId(), deactivateDTO);
            }
        }

        List<PaymentMethodInfoDTO> inactiveResults = service.liveSearch(
                MASTERCARD_SEARCH_NAME,
                PaymentMethodStatus.INACTIVO,
                null
        );

        assertEquals(1, inactiveResults.size());
        assertEquals(INACTIVE_TEST_NAMES[1], inactiveResults.getFirst().getName());
    }

    @Test
    @DisplayName("Dado filtros de nombre y modificador específico, al buscar en vivo, deberá filtrar por tipo de modificador")
    void givenFilters_WhenLiveSearchingWithSpecificModifierType_ThenFiltersByModifierType() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Recargo",
                SPECIFIC_RECARGO_DESCRIPTION,
                PaymentMethodModifierType.RECARGO,
                ALL_PRICE_MODIFIERS[2]
        );
        registerPaymentMethod(
                "Mastercard Descuento",
                SPECIFIC_DESCUENTO_DESCRIPTION,
                PaymentMethodModifierType.DESCUENTO,
                ALL_PRICE_MODIFIERS[1]
        );
        registerPaymentMethod(
                "PayPal Ninguno",
                SPECIFIC_NINGUNO_DESCRIPTION,
                PaymentMethodModifierType.NINGUNO,
                ALL_PRICE_MODIFIERS[0]
        );

        List<PaymentMethodInfoDTO> filteredResults = service.liveSearch(
                LIST_TEST_NAMES[0],
                null,
                PaymentMethodModifierType.RECARGO
        );

        assertEquals(1, filteredResults.size());
        assertEquals("Visa Recargo", filteredResults.getFirst().getName());
        assertEquals(PaymentMethodModifierType.RECARGO, filteredResults.getFirst().getModifierType());
    }

    @Test
    @DisplayName("Dado solo filtros de estado y modificador (nombre vacío), al buscar en vivo, deberá retornar todos que coincidan con filtros")
    void givenOnlyStatusAndModifierFilters_WhenLiveSearchingWithEmptyName_ThenReturnsAllMatchingStatusAndModifier() {
        setupEmptyRepository();

        registerPaymentMethod(
                ACTIVE_TEST_NAMES[0],
                ACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.RECARGO,
                ALL_PRICE_MODIFIERS[2]
        );
        registerPaymentMethod(
                ACTIVE_TEST_NAMES[1],
                ACTIVE_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                ALL_PRICE_MODIFIERS[1]
        );
        registerPaymentMethod(
                ACTIVE_TEST_NAMES[3],
                ACTIVE_TEST_DESCRIPTIONS[3],
                PaymentMethodModifierType.NINGUNO,
                ALL_PRICE_MODIFIERS[0]
        );
        registerPaymentMethod(
                INACTIVE_TEST_NAMES[0],
                INACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.RECARGO,
                ALL_PRICE_MODIFIERS[5]
        );

        List<PaymentMethodInfoDTO> createdMethods = service.getPaymentMethodsList();
        assertEquals(4, createdMethods.size());

        for (PaymentMethodInfoDTO method : createdMethods) {
            if (method.getName().contains("Inactiva")) {
                PaymentMethodUpdateDTO deactivateDTO = PaymentMethodUpdateDTO.builder()
                        .isActive(false)
                        .build();
                service.updatePaymentMethod(method.getId(), deactivateDTO);
            }
        }

        List<PaymentMethodInfoDTO> results = service.liveSearch(
                "",
                PaymentMethodStatus.ACTIVO,
                PaymentMethodModifierType.RECARGO
        );

        assertEquals(1, results.size());
        assertEquals(LIVE_SEARCH_NAME_ACTIVA, results.getFirst().getName());
        assertThat(results.getFirst().getIsActive()).isTrue();
        assertEquals(PaymentMethodModifierType.RECARGO, results.getFirst().getModifierType());
    }

    @Test
    @DisplayName("Dado nombre que coincide con múltiples métodos de pago, al buscar en vivo, deberá retornar todos los resultados")
    void givenNameMatchingMultiplePaymentMethods_WhenLiveSearching_ThenReturnsAllMatchingResults() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Classic",
                LIST_TEST_DESCRIPTIONS[0],
                LIST_TEST_MODIFIER_TYPES[0],
                LIST_TEST_PRICE_MODIFIERS[0]
        );
        registerPaymentMethod(
                "Visa Gold",
                LIST_TEST_DESCRIPTIONS[1],
                LIST_TEST_MODIFIER_TYPES[1],
                LIST_TEST_PRICE_MODIFIERS[1]
        );
        registerPaymentMethod(
                "Visa Infinite",
                LIST_TEST_DESCRIPTIONS[2],
                LIST_TEST_MODIFIER_TYPES[2],
                LIST_TEST_PRICE_MODIFIERS[2]
        );

        List<PaymentMethodInfoDTO> matchingResults = service.liveSearch(LIST_TEST_NAMES[0], null, null);

        assertEquals(3, matchingResults.size());

        assertEquals("Visa Classic", matchingResults.get(0).getName());
        assertEquals("Visa Gold", matchingResults.get(1).getName());
        assertEquals("Visa Infinite", matchingResults.get(2).getName());
    }

    @Test
    @DisplayName("Dado método de pago existente y DTO válido de actualización, al actualizar método de pago, deberá persistir los cambios en BD")
    void givenExistingPaymentMethod_WhenUpdatingWithValidDTO_ThenPersistsChangesInDb() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Original",
                "Tarjeta Visa original",
                PaymentMethodModifierType.TODOS,
                0.0
        );
        Long id = getFirstPaymentMethodId();

        PaymentMethodUpdateDTO updateDTO = buildValidPaymentMethodUpdateDTO();

        service.updatePaymentMethod(id, updateDTO);

        List<PaymentMethodInfoDTO> updatedMethods = service.getPaymentMethodsList();
        assertEquals(1, updatedMethods.size());

        PaymentMethodInfoDTO updatedMethod = updatedMethods.getFirst();
        assertEquals("Paypal", updatedMethod.getName());
        assertEquals("Pasarela de pagos global", updatedMethod.getDescription());
        assertEquals(PaymentMethodModifierType.DESCUENTO, updatedMethod.getModifierType());
        assertEquals(0.10, updatedMethod.getPriceModifier(), 0.001);
        assertTrue(true);
    }

    @Test
    @DisplayName("Dado método de pago existente y nuevo nombre que ya existe en otro método, al actualizar, deberá lanzar DuplicatedPaymentMethodNameException")
    void givenExistingPaymentMethod_WhenUpdatingWithDuplicateName_ThenThrowsDuplicatedPaymentMethodNameException() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Dup",
                "Tarjeta Visa dup",
                PaymentMethodModifierType.TODOS,
                0.0
        );
        registerPaymentMethod(
                "Mastercard Dup",
                "Tarjeta Mastercard dup",
                PaymentMethodModifierType.DESCUENTO,
                5.0
        );

        List<PaymentMethodInfoDTO> createdMethods = service.getPaymentMethodsList();
        assertEquals(2, createdMethods.size());
        Long firstId = createdMethods.getFirst().getId();

        PaymentMethodUpdateDTO updateDTO = PaymentMethodUpdateDTO.builder()
                .newName("Mastercard Dup")
                .build();

        assertThrows(
                DuplicatedPaymentMethodNameException.class,
                () -> service.updatePaymentMethod(firstId, updateDTO)
        );
    }

    @Test
    @DisplayName("Dado método de pago existente y nuevo nombre igual al actual, al actualizar, deberá permitir la actualización sin lanzar excepción")
    void givenExistingPaymentMethod_WhenUpdatingWithSameName_ThenAllowsUpdateWithoutThrowingException() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Original",
                "Tarjeta Visa original",
                PaymentMethodModifierType.TODOS,
                0.0
        );
        Long id = getFirstPaymentMethodId();

        PaymentMethodUpdateDTO updateDTO = PaymentMethodUpdateDTO.builder()
                .newName("Visa Original")
                .build();

        assertDoesNotThrow(() -> service.updatePaymentMethod(id, updateDTO));

        List<PaymentMethodInfoDTO> updatedMethods = service.getPaymentMethodsList();
        assertEquals(1, updatedMethods.size());
        assertEquals("Visa Original", updatedMethods.getFirst().getName());
    }

    @Test
    @DisplayName("Dado método de pago existente, al actualizar todos sus campos, deberá persistir todos los cambios")
    void givenExistingPaymentMethod_WhenUpdatingAllFields_ThenPersistsAllChanges() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Original",
                "Tarjeta Visa original",
                PaymentMethodModifierType.TODOS,
                0.0
        );
        Long id = getFirstPaymentMethodId();

        PaymentMethodUpdateDTO updateDTO = PaymentMethodUpdateDTO.builder()
                .newName("Mastercard Nueva")
                .newDescription("Tarjeta Mastercard nueva")
                .newModifierType(PaymentMethodModifierType.RECARGO)
                .priceModifier(15.0)
                .isActive(false)
                .build();

        service.updatePaymentMethod(id, updateDTO);

        List<PaymentMethodInfoDTO> updatedMethods = service.getPaymentMethodsList();
        assertEquals(1, updatedMethods.size());

        PaymentMethodInfoDTO updatedMethod = updatedMethods.getFirst();
        assertEquals("Mastercard Nueva", updatedMethod.getName());
        assertEquals("Tarjeta Mastercard nueva", updatedMethod.getDescription());
        assertEquals(PaymentMethodModifierType.RECARGO, updatedMethod.getModifierType());
        assertEquals(15.0, updatedMethod.getPriceModifier(), 0.001);
        assertEquals(false, updatedMethod.getIsActive());
    }

    @Test
    @DisplayName("Dado método de pago existente, al actualizar solo campos obligatorios dejando opcionales nulos, deberá permitir actualización parcial")
    void givenExistingPaymentMethod_WhenUpdatingWithNullableOptionalFields_ThenAllowsPartialUpdate() {
        setupEmptyRepository();

        registerPaymentMethod(
                "Visa Original",
                "Tarjeta Visa original",
                PaymentMethodModifierType.TODOS,
                0.0
        );
        Long id = getFirstPaymentMethodId();

        PaymentMethodInfoDTO originalMethod = service.getPaymentMethodsList().getFirst();
        String originalDescription = originalMethod.getDescription();
        PaymentMethodModifierType originalModifierType = originalMethod.getModifierType();
        Double originalPriceModifier = originalMethod.getPriceModifier();
        Boolean originalIsActive = originalMethod.getIsActive();

        PaymentMethodUpdateDTO updateDTO = PaymentMethodUpdateDTO.builder()
                .newName("Visa Actualizada")
                .build();

        service.updatePaymentMethod(id, updateDTO);

        List<PaymentMethodInfoDTO> updatedMethods = service.getPaymentMethodsList();
        assertEquals(1, updatedMethods.size());

        PaymentMethodInfoDTO updatedMethod = updatedMethods.getFirst();
        assertEquals("Visa Actualizada", updatedMethod.getName());
        assertEquals(originalDescription, updatedMethod.getDescription());
        assertEquals(originalModifierType, updatedMethod.getModifierType());
        assertEquals(originalPriceModifier, updatedMethod.getPriceModifier());
        assertEquals(originalIsActive, updatedMethod.getIsActive());
    }

    @Test
    @DisplayName("Dado método de pago existente, al eliminarlo, deberá eliminarlo correctamente de BD")
    void givenExistingPaymentMethod_WhenDeleting_ThenDeletesItCorrectlyFromDb() {
        setupEmptyRepository();

        registerPaymentMethod(
                LIST_TEST_NAMES[0],
                LIST_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.TODOS,
                LIST_TEST_PRICE_MODIFIERS[0]
        );
        Long id = getFirstPaymentMethodId();

        service.deletePaymentMethod(id);

        List<PaymentMethodInfoDTO> deletedMethods = service.getPaymentMethodsList();
        assertEquals(0, deletedMethods.size());
    }

    @Test
    @DisplayName("Dado ID de método de pago que no existe, al intentar eliminarlo, deberá lanzar PaymentMethodNotFoundException")
    void givenNonExistingPaymentMethodID_WhenTryingToDelete_ThenThrowsPaymentMethodNotFoundException() {
        setupEmptyRepository();

        Long nonExistingId = 999L;

        assertThrows(
                PaymentMethodNotFoundException.class,
                () -> service.deletePaymentMethod(nonExistingId)
        );
    }

    @Test
    @DisplayName("Dado método de pago activo existente por nombre, al hacer toggle de estado, deberá cambiarlo a inactivo")
    void givenActivePaymentMethodByName_WhenTogglingStatus_ThenChangesToInactive() {
        setupEmptyRepository();

        registerPaymentMethod(
                ACTIVE_TEST_NAMES[0],
                ACTIVE_TEST_DESCRIPTIONS[0],
                PaymentMethodModifierType.TODOS,
                ALL_PRICE_MODIFIERS[0]
        );
        Long id = getFirstPaymentMethodId();

        service.togglePaymentMethodStatus(id);

        List<PaymentMethodInfoDTO> toggledMethods = service.getPaymentMethodsList();
        assertEquals(1, toggledMethods.size());
        assertEquals(false, toggledMethods.getFirst().getIsActive());
    }

    @Test
    @DisplayName("Dado método de pago inactivo existente por nombre, al hacer toggle de estado, deberá cambiarlo a activo")
    void givenInactivePaymentMethodByName_WhenTogglingStatus_ThenChangesToActive() {
        setupEmptyRepository();

        registerPaymentMethod(
                INACTIVE_TEST_NAMES[1],
                INACTIVE_TEST_DESCRIPTIONS[1],
                PaymentMethodModifierType.DESCUENTO,
                ALL_PRICE_MODIFIERS[1]
        );
        Long id = getFirstPaymentMethodId();

        PaymentMethodUpdateDTO inactiveDTO = PaymentMethodUpdateDTO.builder()
                .isActive(false)
                .build();
        service.updatePaymentMethod(id, inactiveDTO);

        service.togglePaymentMethodStatus(id);

        List<PaymentMethodInfoDTO> toggledMethods = service.getPaymentMethodsList();
        assertEquals(1, toggledMethods.size());
        assertEquals(true, toggledMethods.getFirst().getIsActive());
    }

    @Test
    @DisplayName("Dado método de pago activo existente por ID, al hacer toggle de estado, deberá cambiarlo a inactivo")
    void givenActivePaymentMethodById_WhenTogglingStatus_ThenChangesToInactive() {

    }

    @Test
    @DisplayName("Dado método de pago inactivo existente por ID, al hacer toggle de estado, deberá cambiarlo a activo")
    void givenInactivePaymentMethodById_WhenTogglingStatus_ThenChangesToActive() {

    }

    @Test
    @DisplayName("Dado nombre de método de pago que no existe, al intentar hacer toggle por nombre, deberá lanzar PaymentMethodNotFoundException")
    void givenNonExistingPaymentMethodName_WhenTryingToToggleByName_ThenThrowsPaymentMethodNotFoundException() {

    }

    @Test
    @DisplayName("Dado ID de método de pago que no existe, al intentar hacer toggle por ID, deberá lanzar PaymentMethodNotFoundException")
    void givenNonExistingPaymentMethodId_WhenTryingToToggleById_ThenThrowsPaymentMethodNotFoundException() {

    }

    @Test
    @DisplayName("Dado repositorio vacío, al obtener lista de nombres para combobox, deberá retornar solo la opción de filtro")
    void givenEmptyRepository_WhenGettingNamesForComboBox_ThenReturnsOnlyFilterOption() {

    }

    @Test
    @DisplayName("Dado repositorio con métodos de pago, al obtener lista de nombres para combobox, deberá retornar opción de filtro más todos los nombres")
    void givenRepositoryWithPaymentMethods_WhenGettingNamesForComboBox_ThenReturnsFilterOptionPlusAllNames() {

    }

    @Test
    @DisplayName("Dado repositorio con métodos de pago con nombres iguales pero diferente casing, al obtener lista de nombres, deberá incluir todos")
    void givenRepositoryWithNamesHavingDifferentCasing_WhenGettingNames_ThenIncludesAllNames() {

    }

    @Test
    @DisplayName("Dado repositorio vacío, al crear, listar y eliminar métodos de pago en secuencia, deberá funcionar correctamente")
    void givenEmptyRepository_WhenCreatingListingAndDeletingPaymentMethodsInSequence_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado método de pago, al hacer toggle, actualizar y hacer toggle nuevamente, deberá alternar correctamente el estado")
    void givenPaymentMethod_WhenTogglingUpdatingAndTogglingAgain_ThenAlternatesStatusCorrectly() {

    }

    @Test
    @DisplayName("Dado nombre duplicado, al intentar registrar, actualizar y luego eliminar, deberá manejar correctamente las excepciones")
    void givenDuplicateName_WhenTryingToRegisterUpdateAndThenDelete_ThenHandlesExceptionsCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con un solo método de pago activo, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithSingleActivePaymentMethod_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con un solo método de pago inactivo, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithSingleInactivePaymentMethod_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con múltiples métodos de pago activos, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithMultipleActivePaymentMethods_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con múltiples métodos de pago inactivos, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithMultipleInactivePaymentMethods_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con métodos de pago activos e inactivos, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithMixedActiveAndInactivePaymentMethods_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con todos los tipos de modificadores, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithAllModifierTypes_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }

    @Test
    @DisplayName("Dado repositorio con diferentes valores de priceModifier, al realizar todas las operaciones de lectura, deberá funcionar correctamente")
    void givenRepositoryWithDifferentPriceModifierValues_WhenPerformingAllReadOperations_ThenWorksCorrectly() {

    }
}
