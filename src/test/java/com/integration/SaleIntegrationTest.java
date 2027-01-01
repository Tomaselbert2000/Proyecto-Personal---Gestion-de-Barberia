package com.integration;

import com.abstract_test_class.BaseIntegrationTestNoUpdate;
import com.dto.product.ProductItemDTO;
import com.dto.sale.SaleCreationDTO;
import com.dto.sale.SaleInfoDTO;
import com.enums.SaleCompositionFilter;
import com.exceptions.barberservice.BarberServiceNotFoundException;
import com.exceptions.client.ClientNotFoundException;
import com.exceptions.employee.EmployeeNotFoundException;
import com.exceptions.paymentmethod.PaymentMethodNotFoundException;
import com.exceptions.product.ConcurrentStockModificationException;
import com.exceptions.product.ProductNotFoundException;
import com.exceptions.sale.DuplicatedProductInSaleException;
import com.exceptions.sale.InactiveEmployeeException;
import com.exceptions.sale.InactivePaymentMethodException;
import com.exceptions.sale.InsufficientProductStockException;
import com.exceptions.sale.SaleNotFoundException;
import com.model.*;
import com.repository.*;
import com.service.interfaces.SaleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static com.factory.BarberServiceTestDataFactory.buildValidBarberService;
import static com.factory.ClientTestDataFactory.buildValidClient;
import static com.factory.EmployeeTestDataFactory.buildValidEmployee;
import static com.factory.PaymentMethodTestDataFactory.buildValidPaymentMethod;
import static com.factory.ProductTestDataFactory.buildValidProduct;
import static com.factory.SaleTestDataFactory.buildValidSaleCreationDTO;
import static org.junit.jupiter.api.Assertions.*;

public class SaleIntegrationTest extends BaseIntegrationTestNoUpdate<
        SaleRepository,
        SaleCreationDTO,
        SaleInfoDTO,
        SaleService,
        Sale
        > {

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PaymentMethodRepository paymentMethodRepository;

    private final Client client = buildValidClient();
    private final Employee employee = buildValidEmployee();
    private final Product product = buildValidProduct();
    private final BarberService barberService = buildValidBarberService();
    private final PaymentMethod paymentMethod = buildValidPaymentMethod();

    @Override
    @BeforeEach
    protected void init() {

        seedEntitiesOnRepos();

        creationDTO = buildValidSaleCreationDTO(
                client.getClientID(),
                employee.getEmployeeID(),
                barberService.getBarbershopServiceID(),
                paymentMethod.getPaymentMethodID(),
                List.of(new ProductItemDTO(product.getProductID(), 1))
        );
    }

    @Override
    protected void createDefaultEntity() {

        service.registerNewSale(creationDTO);
    }

    @Override
    protected void deleteDefaultEntity(Long id) {

        service.deleteSale(id);
    }

    @Override
    protected SaleInfoDTO getInfoDTO(Long id) {

        return null;
    }

    @Test
    @DisplayName("Dado un DTO de creación de venta válido, al registrar la venta, entonces se guarda correctamente")
    void givenValidSaleCreationDTO_WhenRegisteringSale_ThenSavesSaleSuccessfully() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        assertDoesNotThrow(() -> service.registerNewSale(creationDTO));

        assertEquals(1, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado una venta sin empleado y con servicio de barbero válido, al registrarla, entonces lanza excepción")
    void givenSaleWithNullEmployeeAndBarberService_WhenRegisteringSale_ThenThrowsException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        employeeRepository.delete(employee);

        assertThrows(EmployeeNotFoundException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dada una venta sin empleado, al registrarla, entonces permite registrar sin empleado")
    void givenSaleWithNullEmployee_WhenRegisteringSale_ThenAllowsNullEmployee() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setEmployeeID(null);

        creationDTO.setBarberServiceID(null);

        assertDoesNotThrow(() -> service.registerNewSale(creationDTO));

        assertEquals(1, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado un cliente con ID inexistente, al registrar venta, entonces lanza ClientNotFoundException")
    void givenClientWithNonExistingID_WhenRegisteringSale_ThenThrowsClientNotFoundException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setClientID(999L);

        assertThrows(ClientNotFoundException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado un empleado con ID inexistente, al registrar venta, entonces lanza EmployeeNotFoundException")
    void givenEmployeeWithNonExistingID_WhenRegisteringSale_ThenThrowsEmployeeNotFoundException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setEmployeeID(999L);

        assertThrows(EmployeeNotFoundException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado un servicio de barbero con ID inexistente, al registrar venta, entonces lanza BarberServiceNotFoundException")
    void givenBarberServiceWithNonExistingID_WhenRegisteringSale_ThenThrowsBarberServiceNotFoundException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setBarberServiceID(999L);

        assertThrows(BarberServiceNotFoundException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado un método de pago con ID inexistente, al registrar venta, entonces lanza PaymentMethodNotFoundException")
    void givenPaymentMethodWithNonExistingID_WhenRegisteringSale_ThenThrowsPaymentMethodNotFoundException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setPaymentMethodID(999L);

        assertThrows(PaymentMethodNotFoundException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado un método de pago inactivo, al registrar venta, entonces lanza InactivePaymentMethodException")
    void givenSaleWithInactivePaymentMethod_WhenRegisteringSale_ThenThrowsInactivePaymentMethodException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        paymentMethod.setIsActive(false);

        paymentMethodRepository.save(paymentMethod);

        assertThrows(InactivePaymentMethodException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado un empleado inactivo, al registrar venta, entonces lanza excepción")
    void givenEmployeeWithInactiveStatus_WhenRegisteringSale_ThenThrowsException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        employee.setActive(false);

        employeeRepository.save(employee);

        assertThrows(InactiveEmployeeException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dado stock insuficiente de producto, al registrar venta, entonces lanza InsufficientProductStockException")
    void givenInsufficientProductStock_WhenRegisteringSale_ThenThrowsInsufficientProductStockException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        Integer stockBeforeSale = product.getCurrentStockLevel();

        creationDTO.getProductsDetail().getFirst().setQuantity(5000);

        assertAll(
                () -> assertThrows(InsufficientProductStockException.class, () -> service.registerNewSale(creationDTO)),
                () -> assertEquals(0, service.getSaleList().size()),
                () -> assertEquals(stockBeforeSale, product.getCurrentStockLevel())
        );
    }

    @Test
    @DisplayName("Dado productos existentes con duplicados, al registrar venta, entonces lanza excepción")
    void givenExistingProducts_WhenRegisteringSaleWithDuplicateProduct_ThenThrowsException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setProductsDetail(List.of(
                        new ProductItemDTO(product.getProductID(), 1),
                        new ProductItemDTO(product.getProductID(), 1)
                )
        );

        assertThrows(DuplicatedProductInSaleException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dada una venta con conteo de productos no coincidente, al registrar, entonces lanza ProductNotFoundException")
    void givenSaleWithNonMatchingProductCount_WhenRegisteringSale_ThenThrowsProductNotFoundException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        creationDTO.setProductsDetail(List.of(new ProductItemDTO(999L, 1)));

        assertThrows(ProductNotFoundException.class, () -> service.registerNewSale(creationDTO));

        assertEquals(0, service.getSaleList().size());
    }

    @Test
    @DisplayName("Dada una venta, al registrarla, entonces reduce correctamente el stock de productos")
    void givenSale_WhenRegisteringSale_ThenReducesProductStockCorrectly() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        Integer stockBeforeSale = product.getCurrentStockLevel();

        creationDTO.getProductsDetail().getFirst().setQuantity(5);

        assertAll(
                () -> assertDoesNotThrow(() -> service.registerNewSale(creationDTO)),
                () -> assertEquals(1, service.getSaleList().size()),
                () -> assertEquals(stockBeforeSale - 5, product.getCurrentStockLevel())
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Dada una modificación concurrente durante registro de venta, al registrar, entonces lanza ConcurrentStockModificationException")
    void givenConcurrentModificationDuringSale_WhenRegisteringSale_ThenThrowsConcurrentStockModificationException() {

        Integer stockBeforeSale = product.getCurrentStockLevel();

        CountDownLatch startLatch = new CountDownLatch(1);

        CountDownLatch finishLatch = new CountDownLatch(2);

        List<Throwable> thrownExceptions = new ArrayList<>();

        Runnable saleTask = () -> {

            try {

                startLatch.await();

                SaleCreationDTO threadDTO = buildValidSaleCreationDTO(
                        client.getClientID(),
                        employee.getEmployeeID(),
                        barberService.getBarbershopServiceID(),
                        paymentMethod.getPaymentMethodID(),
                        List.of(new ProductItemDTO(product.getProductID(), 10))
                );

                threadDTO.setDateAndTime(LocalDateTime.now());

                service.registerNewSale(threadDTO);

            } catch (Throwable exception) {

                thrownExceptions.add(exception);

            } finally {

                finishLatch.countDown();
            }
        };

        Thread firstSaleThread = new Thread(saleTask);
        Thread secondSaleThread = new Thread(saleTask);

        firstSaleThread.start();
        secondSaleThread.start();

        startLatch.countDown();

        try {

            finishLatch.await();

        } catch (InterruptedException exception) {

            throw new RuntimeException(exception);
        }

        assertAll(
                () -> assertEquals(1, thrownExceptions.size(), "Excepciones lanzadas por las dos ventas concurrentes: " + thrownExceptions),
                () -> assertInstanceOf(ConcurrentStockModificationException.class, thrownExceptions.getFirst()),
                () -> assertEquals(1, service.getSaleList().size())
        );

        Product persistedProduct = productRepository.findById(product.getProductID()).orElseThrow();

        assertEquals(stockBeforeSale - 10, persistedProduct.getCurrentStockLevel());

        cleanupCommittedSeedData();
    }


    @Test
    @DisplayName("Dada una venta sin empleado ni servicio de barbero, al registrar, entonces permite valores nulos")
    void givenSaleWithNullEmployeeAndBarberService_WhenRegisteringSale_ThenAllowsNullValues() {

        creationDTO = buildValidSaleCreationDTO(
                client.getClientID(),
                null,
                null,
                paymentMethod.getPaymentMethodID(),
                List.of(new ProductItemDTO(product.getProductID(), 1))
        );

        creationDTO.setDateAndTime(LocalDateTime.now());

        assertDoesNotThrow(() -> service.registerNewSale(creationDTO));

        Sale persistedSale = getFirstEntityOnRepoList();

        assertAll(
                () -> assertNull(persistedSale.getEmployee()),
                () -> assertNull(persistedSale.getBarberService()),
                () -> assertNull(persistedSale.getServiceRecord()),
                () -> assertEquals(SaleCompositionFilter.SOLO_PRODUCTOS, persistedSale.getSaleComposition())
        );

        SaleInfoDTO saleInfoDTO = service.getSaleList().getFirst();

        assertEquals("Sin empleado", saleInfoDTO.getEmployeeFirstName());
        assertEquals("Sin servicio / Venta de productos", saleInfoDTO.getBarberServiceName());
    }

    @Test
    @DisplayName("Dada una venta existente, al borrarla, entonces restaura stock y la elimina")
    void givenExistingSale_WhenDeletingSale_ThenRestoresStockAndDeletes() {

        Product secondProduct = buildValidProduct();

        secondProduct.setProductID(null);
        secondProduct.setName("Pomada mate");
        secondProduct.setCurrentStockLevel(80);

        productRepository.save(secondProduct);

        Product firstProduct = productRepository.findById(product.getProductID()).orElseThrow();

        Integer firstProductStockBeforeSale = firstProduct.getCurrentStockLevel();
        Integer secondProductStockBeforeSale = secondProduct.getCurrentStockLevel();

        creationDTO = buildValidSaleCreationDTO(
                client.getClientID(),
                employee.getEmployeeID(),
                barberService.getBarbershopServiceID(),
                paymentMethod.getPaymentMethodID(),
                List.of(
                        new ProductItemDTO(product.getProductID(), 5),
                        new ProductItemDTO(secondProduct.getProductID(), 10)
                )
        );

        creationDTO.setDateAndTime(LocalDateTime.now());

        service.registerNewSale(creationDTO);

        assertAll(
                () -> assertEquals(1, service.getSaleList().size()),
                () -> assertEquals(firstProductStockBeforeSale - 5, productRepository.findById(product.getProductID()).orElseThrow().getCurrentStockLevel()),
                () -> assertEquals(secondProductStockBeforeSale - 10, productRepository.findById(secondProduct.getProductID()).orElseThrow().getCurrentStockLevel())
        );

        Sale saleToDelete = getFirstEntityOnRepoList();

        service.deleteSale(saleToDelete.getSaleID());

        assertAll(
                () -> assertEquals(firstProductStockBeforeSale, productRepository.findById(product.getProductID()).orElseThrow().getCurrentStockLevel()),
                () -> assertEquals(secondProductStockBeforeSale, productRepository.findById(secondProduct.getProductID()).orElseThrow().getCurrentStockLevel()),
                () -> assertNull(saleToDelete.getServiceRecord()),
                this::assertEntityTableIsEmpty
        );
    }

    @Test
    @DisplayName("Dada una venta sin items, al borrarla, entonces se completa sin error")
    void givenSaleWithNullItems_WhenDeletingSale_ThenSucceedsWithoutError() {

        creationDTO = buildValidSaleCreationDTO(
                client.getClientID(),
                employee.getEmployeeID(),
                barberService.getBarbershopServiceID(),
                paymentMethod.getPaymentMethodID(),
                null
        );

        creationDTO.setDateAndTime(LocalDateTime.now());

        assertDoesNotThrow(() -> service.registerNewSale(creationDTO));

        Sale persistedSale = getFirstEntityOnRepoList();

        assertAll(
                () -> assertTrue(persistedSale.getItems().isEmpty()),
                () -> assertNotNull(persistedSale.getServiceRecord()),
                () -> assertEquals(SaleCompositionFilter.SOLO_SERVICIO, persistedSale.getSaleComposition())
        );

        service.deleteSale(persistedSale.getSaleID());

        assertAll(
                () -> assertNull(persistedSale.getServiceRecord()),
                () -> assertEquals(0, service.getSaleList().size())
        );
    }

    @Test
    @DisplayName("Dada una venta con ID inexistente, al borrarla, entonces lanza SaleNotFoundException")
    void givenSaleWithNonExistingID_WhenDeletingSale_ThenThrowsSaleNotFoundException() {

        creationDTO.setDateAndTime(LocalDateTime.now());

        service.registerNewSale(creationDTO);

        Integer salesCountBeforeDelete = service.getSaleList().size();

        assertThrows(SaleNotFoundException.class, () -> service.deleteSale(999L));

        Sale untouchedSale = getFirstEntityOnRepoList();

        assertAll(
                () -> assertEquals(salesCountBeforeDelete, service.getSaleList().size()),
                () -> assertEquals(1, countEntityOcurrencesOnRepo()),
                () -> assertEquals(1, untouchedSale.getItems().size()),
                () -> assertNotNull(untouchedSale.getServiceRecord()),
                () -> assertEquals(149, productRepository.findById(product.getProductID()).orElseThrow().getCurrentStockLevel())
        );
    }

    @Test
    @DisplayName("Dada una modificación concurrente durante borrado, al borrar, entonces lanza ConcurrentStockModificationException")
    void givenConcurrentModificationDuringDelete_WhenDeletingSale_ThenThrowsConcurrentStockModificationException() {

    }

    @Test
    @DisplayName("Dada una venta existente, al obtenerla, entonces retorna SaleInfoDTO completo")
    void givenExistingSale_WhenGettingSale_ThenReturnsSaleInfoDTO() {

    }

    @Test
    @DisplayName("Dada una venta sin empleado ni servicio, al obtenerla, entonces retorna SaleInfoDTO con valores nulos")
    void givenSaleWithNullEmployeeAndBarberService_WhenGettingSale_ThenReturnsSaleInfoDTOWithNulls() {

    }

    @Test
    @DisplayName("Dada una venta con ID inexistente, al obtenerla, entonces lanza SaleNotFoundException")
    void givenSaleWithNonExistingID_WhenGettingSale_ThenThrowsSaleNotFoundException() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener lista, entonces retorna lista vacía")
    void givenNoSales_WhenGettingSaleList_ThenReturnsEmptyList() {

    }

    @Test
    @DisplayName("Dadas ventas existentes, al obtener lista, entonces retorna todos los SaleInfoDTO")
    void givenExistingSales_WhenGettingSaleList_ThenReturnsAllSaleInfoDTOs() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener método más usado, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingMostUsedPaymentMethodStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo método de pago, al obtener método más usado, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSinglePaymentMethod_WhenGettingMostUsedPaymentMethodStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples métodos de pago, al obtener método más usado, entonces retorna el principal")
    void givenExistingSalesWithMultiplePaymentMethods_WhenGettingMostUsedPaymentMethodStats_ThenReturnsTopMethod() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener método de mayor facturación, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingHighestRevenuePaymentMethodStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo método de pago, al obtener mayor facturación, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSinglePaymentMethod_WhenGettingHighestRevenuePaymentMethodStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples métodos de pago, al obtener mayor facturación, entonces retorna el principal")
    void givenExistingSalesWithMultiplePaymentMethods_WhenGettingHighestRevenuePaymentMethodStats_ThenReturnsTopMethod() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener suma de modificadores, entonces retorna cero")
    void givenNoSales_WhenGettingModifierValueSum_ThenReturnsZero() {

    }

    @Test
    @DisplayName("Dadas ventas con valores de modificadores, al obtener suma, entonces retorna suma correcta")
    void givenExistingSalesWithModifierValues_WhenGettingModifierValueSum_ThenReturnsCorrectSum() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener empleado con mayor facturación, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingEmployeeWithHighestRevenueStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo empleado, al obtener empleado con mayor facturación, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSingleEmployee_WhenGettingEmployeeWithHighestRevenueStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples empleados, al obtener empleado con mayor facturación, entonces retorna el principal")
    void givenExistingSalesWithMultipleEmployees_WhenGettingEmployeeWithHighestRevenueStats_ThenReturnsTopEmployee() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener empleado con más servicios completados, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingEmployeeWithMostServicesCompletedStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo empleado, al obtener empleado con más servicios, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSingleEmployee_WhenGettingEmployeeWithMostServicesCompletedStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples empleados, al obtener empleado con más servicios, entonces retorna el principal")
    void givenExistingSalesWithMultipleEmployees_WhenGettingEmployeeWithMostServicesCompletedStats_ThenReturnsTopEmployee() {

    }

    @Test
    @DisplayName("Dado sin empleados activos, al obtener promedio de servicios, entonces retorna cero")
    void givenNoActiveEmployees_WhenGettingActiveEmployeesAverageServices_ThenReturnsZero() {

    }

    @Test
    @DisplayName("Dados empleados activos sin ventas, al obtener promedio, entonces retorna cero")
    void givenActiveEmployeesButNoSales_WhenGettingActiveEmployeesAverageServices_ThenReturnsZero() {

    }

    @Test
    @DisplayName("Dados empleados activos con ventas, al obtener promedio, entonces retorna promedio correcto")
    void givenActiveEmployeesWithSales_WhenGettingActiveEmployeesAverageServices_ThenReturnsCorrectAverage() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener servicio de barbero más vendido, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingBarberServiceWithMostSalesStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo servicio de barbero, al obtener más vendido, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSingleBarberService_WhenGettingBarberServiceWithMostSalesStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples servicios de barbero, al obtener más vendido, entonces retorna el principal")
    void givenExistingSalesWithMultipleBarberServices_WhenGettingBarberServiceWithMostSalesStats_ThenReturnsTopService() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener servicio con mayor facturación, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingBarberServiceWithHighestRevenueStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo servicio de barbero, al obtener mayor facturación, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSingleBarberService_WhenGettingBarberServiceWithHighestRevenueStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples servicios de barbero, al obtener mayor facturación, entonces retorna el principal")
    void givenExistingSalesWithMultipleBarberServices_WhenGettingBarberServiceWithHighestRevenueStats_ThenReturnsTopService() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener servicio con menor uso, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingBarberServiceWithLowestUsageStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas con un solo servicio de barbero, al obtener menor uso, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSingleBarberService_WhenGettingBarberServiceWithLowestUsageStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas con múltiples servicios de barbero, al obtener menor uso, entonces retorna el de menor uso")
    void givenExistingSalesWithMultipleBarberServices_WhenGettingBarberServiceWithLowestUsageStats_ThenReturnsLowestService() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener estadísticas mensuales, entonces retorna estadísticas vacías con valores cero")
    void givenNoSales_WhenGettingMonthlyIncomeStats_ThenReturnsEmptyStatsWithZeroValues() {

    }

    @Test
    @DisplayName("Dadas ventas solo del mes actual, al obtener estadísticas mensuales, entonces retorna mes actual correcto")
    void givenSalesInCurrentMonthOnly_WhenGettingMonthlyIncomeStats_ThenReturnsCorrectCurrentMonth() {

    }

    @Test
    @DisplayName("Dadas ventas en el mes actual y anterior, al obtener estadísticas mensuales, entonces retorna tendencia correcta")
    void givenSalesInCurrentAndLastMonth_WhenGettingMonthlyIncomeStats_ThenReturnsCorrectTrend() {

    }

    @Test
    @DisplayName("Dado sin ventas el mes anterior, al obtener estadísticas mensuales, entonces retorna tendencia cero")
    void givenNoSalesLastMonth_WhenGettingMonthlyIncomeStats_ThenReturnsZeroTrend() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener promedio de ticket, entonces retorna estadísticas vacías")
    void givenNoSales_WhenGettingAverageTicketStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas existentes, al obtener promedio de ticket, entonces retorna promedio correcto")
    void givenExistingSales_WhenGettingAverageTicketStats_ThenReturnsCorrectAverage() {

    }

    @Test
    @DisplayName("Dado sin ventas hoy, al obtener estadísticas de hoy, entonces retorna estadísticas vacías con NO_DATA")
    void givenNoSales_WhenGettingSalesTodayStats_ThenReturnsEmptyStatsWithNO_DATA() {

    }

    @Test
    @DisplayName("Dadas ventas existentes hoy, al obtener estadísticas de hoy, entonces retorna estadísticas correctas")
    void givenExistingSalesToday_WhenGettingSalesTodayStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dado sin ventas hoy, al obtener estadísticas de hoy, entonces retorna cero ventas y NO_DATA")
    void givenNoSalesToday_WhenGettingSalesTodayStats_ThenReturnsZeroSalesAndNO_DATA() {

    }

    @Test
    @DisplayName("Dadas ventas existentes hoy con un solo servicio, al obtener estadísticas de hoy, entonces retorna estadísticas correctas")
    void givenSalesTodayWithSingleService_WhenGettingSalesTodayStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas existentes hoy con múltiples servicios, al obtener estadísticas de hoy, entonces retorna el servicio más popular")
    void givenSalesTodayWithMultipleServices_WhenGettingSalesTodayStats_ThenReturnsMostPopularService() {

    }

    @Test
    @DisplayName("Dado sin ventas, al obtener estadísticas de productos, entonces retorna estadísticas vacías con NO_DATA")
    void givenNoSales_WhenGettingProductIncomeStats_ThenReturnsEmptyStatsWithNO_DATA() {

    }

    @Test
    @DisplayName("Dadas ventas existentes con un solo producto, al obtener estadísticas de productos, entonces retorna estadísticas correctas")
    void givenExistingSalesWithSingleProduct_WhenGettingProductIncomeStats_ThenReturnsCorrectStats() {

    }

    @Test
    @DisplayName("Dadas ventas existentes con múltiples productos, al obtener estadísticas de productos, entonces retorna el más vendido")
    void givenExistingSalesWithMultipleProducts_WhenGettingProductIncomeStats_ThenReturnsMostSoldProduct() {

    }

    @Test
    @DisplayName("Dada una venta existente, al cancelarla, entonces restaura stock y la marca como cancelada")
    void givenExistingSale_WhenCancellingSale_ThenRestoresStockAndMarksAsCanceled() {

    }

    @Test
    @DisplayName("Dada una venta ya cancelada, al cancelarla, entonces no restaura stock nuevamente")
    void givenAlreadyCanceledSale_WhenCancellingSale_ThenDoesNotRestoreStockAgain() {

    }

    @Test
    @DisplayName("Dada una venta con items, al cancelarla, entonces restaura stock de todos los items")
    void givenSaleWithItems_WhenCancellingSale_ThenRestoresStockFromAllItems() {

    }

    @Test
    @DisplayName("Dada una venta sin items, al cancelarla, entonces se completa sin error")
    void givenSaleWithNullItems_WhenCancellingSale_ThenSucceedsWithoutError() {

    }

    @Test
    @DisplayName("Dada una venta con ID inexistente, al cancelarla, entonces lanza SaleNotFoundException")
    void givenSaleWithNonExistingID_WhenCancellingSale_ThenThrowsSaleNotFoundException() {

    }

    @Test
    @DisplayName("Dada una modificación concurrente durante cancelación, al cancelar, entonces lanza ConcurrentStockModificationException")
    void givenConcurrentModificationDuringCancel_WhenCancellingSale_ThenThrowsConcurrentStockModificationException() {

    }

    @Test
    @DisplayName("Dadas ventas con diferentes precios, al buscar en vivo, entonces retorna resultados filtrados")
    void givenSalesWithDifferentPrices_WhenGettingLiveSearch_ThenReturnsFilteredResults() {

    }

    @Test
    @DisplayName("Dadas ventas con diferentes métodos de pago, al buscar en vivo, entonces retorna resultados filtrados")
    void givenSalesWithDifferentPaymentMethods_WhenGettingLiveSearch_ThenReturnsFilteredResults() {

    }

    @Test
    @DisplayName("Dadas ventas con diferentes empleados, al buscar en vivo, entonces retorna resultados filtrados")
    void givenSalesWithDifferentEmployees_WhenGettingLiveSearch_ThenReturnsFilteredResults() {

    }

    @Test
    @DisplayName("Dadas ventas con diferentes filtros de composición, al buscar en vivo, entonces retorna resultados filtrados")
    void givenSalesWithDifferentCompositionFilters_WhenGettingLiveSearch_ThenReturnsFilteredResults() {

    }

    @Test
    @DisplayName("Dada una lista vacía de ventas, al buscar en vivo, entonces retorna lista vacía")
    void givenEmptySalesList_WhenGettingLiveSearch_ThenReturnsEmptyList() {

    }

    @Test
    @DisplayName("Dadas ventas sin productos, al buscar en vivo con filtro de producto, entonces retorna resultados correctos")
    void givenSalesWithoutProducts_WhenGettingLiveSearchWithProductFilter_ThenReturnsCorrectResults() {

    }

    private void seedEntitiesOnRepos() {

        client.setClientID(null);
        employee.setEmployeeID(null);
        barberService.setBarbershopServiceID(null);
        paymentMethod.setPaymentMethodID(null);
        product.setProductID(null);

        clientRepository.save(client);
        employeeRepository.save(employee);
        barberServiceRepository.save(barberService);
        paymentMethodRepository.save(paymentMethod);
        productRepository.save(product);
    }

    private void cleanupCommittedSeedData() {

        repository.deleteAll();

        productRepository.deleteAll();

        clientRepository.deleteAll();

        employeeRepository.deleteAll();

        barberServiceRepository.deleteAll();

        paymentMethodRepository.deleteAll();
    }
}