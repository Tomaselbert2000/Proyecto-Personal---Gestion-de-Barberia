package com.service.implementation;

import com.dto.product.ProductItemDTO;
import com.dto.sale.SaleCreationDTO;
import com.dto.sale.SaleInfoDTO;
import com.dto.stats.*;
import com.enums.SaleCompositionFilter;
import com.exceptions.barberservice.BarberServiceNotFoundException;
import com.exceptions.client.ClientNotFoundException;
import com.exceptions.employee.EmployeeNotFoundException;
import com.exceptions.paymentmethod.PaymentMethodNotFoundException;
import com.exceptions.product.ConcurrentStockModificationException;
import com.exceptions.product.ProductNotFoundException;
import com.exceptions.sale.DuplicatedProductInSaleException;
import com.exceptions.sale.InactivePaymentMethodException;
import com.exceptions.sale.InsufficientProductStockException;
import com.exceptions.sale.SaleNotFoundException;
import com.mapper.interfaces.SaleMapper;
import com.model.*;
import com.repository.*;
import com.service.interfaces.SaleService;
import com.validation.sale.SaleValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static com.dto.stats.EmptyStatDTOFactory.emptyAverageSaleTicketStatDTO;
import static com.presentation.constants.StringResource.DisplayString.NO_DATA;
import static com.utils.time.TimeCalculation.*;
import static com.validation.employee.EmployeeServiceValidationHelper.validateEmployeeIsActive;

@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private final SaleRepository saleRepository;
    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final BarberServiceRepository barberServiceRepository;
    private final ProductRepository productRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final SaleValidator validator;
    private final SaleMapper mapper;

    @Override
    @Transactional
    public void registerNewSale(SaleCreationDTO saleDto) {

        validator.validateDTO(saleDto);

        Client client = loadClient(saleDto.getClientID());

        Employee employee = loadEmployee(saleDto.getEmployeeID());

        BarberService barberService = loadBarberService(saleDto.getBarberServiceID());

        PaymentMethod paymentMethod = loadPaymentMethod(saleDto.getPaymentMethodID());

        checkIfEmployeeIsNullAndBarberServiceNot(employee, barberService);

        validateEmployeeIsActive(employee);

        validateIsActive(paymentMethod, InactivePaymentMethodException::new, PaymentMethod::getIsActive);

        validateNoDuplicatedProductsInSale(saleDto);

        List<Long> productIDs = generateProductIDsList(saleDto);

        List<Product> productList = loadProductListFromIdList(productIDs);

        validateProductListSizeAgainstIDsList(productIDs, productList);

        Map<Long, Product> productMap = generateProductMapFromList(productList);

        List<SaleItem> saleItemList = new ArrayList<>();

        loadSaleItemListFromDTO(saleItemList, saleDto, productMap);

        Sale newSale = generateSaleEntity(saleDto, client, employee, barberService, paymentMethod, saleItemList);

        saveWithConcurrencyHandling(() -> saleRepository.saveAndFlush(newSale));
    }

    @Override
    @Transactional
    public void deleteSale(Long saleID) {

        Sale saleOnDB = saleRepository.findById(saleID).orElseThrow(SaleNotFoundException::new);

        restoreStockFromSaleItemList(saleOnDB);

        saleOnDB.setServiceRecord(null);

        saveWithConcurrencyHandling(() -> {
                    saleRepository.delete(saleOnDB);
                    saleRepository.flush();
                }
        );
    }

    @Override
    @Transactional
    public SaleInfoDTO getSale(Long saleID) {

        Sale saleOnDB = saleRepository.findById(saleID).orElseThrow(SaleNotFoundException::new);

        return mapper.mapSaleToInfoDTO(saleOnDB);
    }

    @Override
    @Transactional
    public List<SaleInfoDTO> getSaleList() {

        return mapper.mapSaleToInfoDTO(saleRepository.findAll());
    }

    @Override
    public PaymentMethodUsageStatsDTO getMostUsedPaymentMethod() {

        List<PaymentMethodUsageStatsDTO> paymentMethodUsageStatsDTOList = saleRepository.getPaymentMethodUsageStats();

        return returnFirstOrEmpty(paymentMethodUsageStatsDTOList, EmptyStatDTOFactory::emptyPaymentMethodUsageStatsDTO);
    }

    @Override
    public PaymentMethodRevenueStatsDTO getHighestRevenuePaymentMethod() {

        List<PaymentMethodRevenueStatsDTO> paymentMethodRevenueStatsDTOS = saleRepository.getPaymentMethodRevenueStats();

        return returnFirstOrEmpty(paymentMethodRevenueStatsDTOS, EmptyStatDTOFactory::emptyPaymentMethodRevenueStatsDTO);
    }

    @Override
    public Double getModifierValueSumAcrossAllSales() {

        Double modifierValueSum = saleRepository.getSumOfModifierValueOfAllSales();

        return Objects.requireNonNullElse(modifierValueSum, 0.0);
    }

    @Override
    public EmployeeRevenueStatsDTO getEmployeeWithHighestRevenue() {

        List<EmployeeRevenueStatsDTO> employeeRevenueStatsDTOS = saleRepository.getEmployeeRevenueStats();

        return returnFirstOrEmpty(employeeRevenueStatsDTOS, EmptyStatDTOFactory::emptyEmployeeRevenueStatsDTO);
    }

    @Override
    public EmployeeServicesCompletedStatsDTO getEmployeeWithMostServicesCompleted() {

        List<EmployeeServicesCompletedStatsDTO> employeeServicesCompletedStatsDTOS = saleRepository.getEmployeeServicesCompletedStats();

        return returnFirstOrEmpty(employeeServicesCompletedStatsDTOS, EmptyStatDTOFactory::emptyEmployeeServicesCompletedStatsDTO);
    }

    @Override
    public Double getActiveEmployeesAverageServices() {

        Long currentlyActiveEmployees = employeeRepository.getActiveEmployees();

        long registeredSales = saleRepository.countByCanceledFalse();

        return (double) registeredSales / currentlyActiveEmployees;
    }

    @Override
    public BarberServiceSalesStatsDTO getBarberServiceWithMostSales() {

        List<BarberServiceSalesStatsDTO> barberServiceSalesStatsDTOS = saleRepository.getBarberServiceSalesStats();

        return returnFirstOrEmpty(barberServiceSalesStatsDTOS, EmptyStatDTOFactory::emptyBarberServiceSaleStatsDTO);
    }

    @Override
    public BarberServiceRevenueStatsDTO getBarberServiceWithHighestRevenue() {

        List<BarberServiceRevenueStatsDTO> barberServiceRevenueStatsDTOS = saleRepository.getBarberServiceRevenueStats();

        return returnFirstOrEmpty(barberServiceRevenueStatsDTOS, EmptyStatDTOFactory::emptyBarberServiceRevenueStatsDTO);
    }

    @Override
    public BarberServiceUsageStatsDTO getBarberServiceWithLowestUsage() {

        List<BarberServiceUsageStatsDTO> barberServiceUsageStatsDTOS = saleRepository.getBarberServiceUsageStats();

        return returnFirstOrEmpty(barberServiceUsageStatsDTOS, EmptyStatDTOFactory::emptyBarberServiceUsageStatsDTO);
    }

    @Override
    public MonthlyIncomeStatsDTO getMonthlyIncomeStats() {

        LocalDateTime startOfCurrentMonth = getStartOfCurrentMonth().atStartOfDay();
        LocalDateTime endOfCurrentMonth = getEndOfCurrentMonth().atTime(LAST_SECOND_OF_DAY);

        LocalDateTime startOfLastMonth = startOfCurrentMonth.minusMonths(1);
        LocalDateTime endOfLastMonth = endOfCurrentMonth.minusMonths(1);

        Double saleTotalThisMonth = saleRepository.getSaleTotalByDateRange(startOfCurrentMonth, endOfCurrentMonth);
        Double saleTotalTheLastMonth = saleRepository.getSaleTotalByDateRange(startOfLastMonth, endOfLastMonth);

        double percentageTrend;

        if (saleTotalTheLastMonth != 0.0) {

            percentageTrend = (((double) saleTotalThisMonth - saleTotalTheLastMonth) / saleTotalTheLastMonth) * 100;

        } else {

            percentageTrend = 0.0;
        }

        return MonthlyIncomeStatsDTO.builder()
                .currentMonthTotal(BigDecimal.valueOf(saleTotalThisMonth))
                .lastMonthTotal(BigDecimal.valueOf(saleTotalTheLastMonth))
                .percentageTrendVsLastMonth(percentageTrend)
                .build();
    }

    @Override
    public AverageSaleTicketStatDTO getAverageTicketStats() {

        Double averageSaleTotal = saleRepository.getSaleTotalAverage();
        Long extraSoldUnits = saleRepository.getSaleItemsTotalUnits();

        return averageSaleTicketStats(averageSaleTotal, extraSoldUnits);
    }

    @Override
    public SalesTodayStatDTO getSalesTodayStats() {

        LocalDateTime startOfToday = getStartOfToday();
        LocalDateTime startOfTomorrow = startOfToday.plusDays(1);
        Pageable firstResult = PageRequest.of(0, 1);

        Long salesTodayCount = saleRepository.countByDateAndTimeBetween(startOfToday, startOfTomorrow);
        List<String> popularServices = saleRepository.findMostPopularBarberServiceToday(startOfToday, startOfTomorrow, firstResult);

        return SalesTodayStatDTO.builder()
                .salesRegisteredToday(salesTodayCount)
                .mostPopularBarberService(popularServices.isEmpty() ? NO_DATA : popularServices.getFirst())
                .build();
    }

    @Override
    public ProductOnlyIncomeDTO getProductIncomeStats() {

        Pageable firstResult = PageRequest.of(0, 1);

        BigDecimal productIncome = BigDecimal.valueOf(saleRepository.getSaleItemsTotalIncome());

        List<String> popularProducts = saleRepository.findMostPopularProductToday(getStartOfToday(), getStartOfToday().plusDays(1), firstResult);

        return ProductOnlyIncomeDTO.builder()
                .productTotalIncome(productIncome)
                .mostSoldProductName(popularProducts.isEmpty() ? NO_DATA : popularProducts.getFirst())
                .build();
    }

    @Override
    @Transactional
    public List<SaleInfoDTO> liveSearch(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String paymentMethodSelected,
            String employeeSelected,
            SaleCompositionFilter saleComposition
    ) {

        List<Sale> sales = saleRepository.liveSearch(minPrice, maxPrice, paymentMethodSelected, employeeSelected, saleComposition);

        return mapper.mapSaleToInfoDTO(sales);
    }

    @Override
    @Transactional
    public void cancelSale(Long id) {

        Sale sale = loadSale(id);

        if (sale.getCanceled()) return;

        restoreStockFromSaleItemList(sale);

        sale.setCanceled(true);

        saleRepository.save(sale);
    }

    private Sale loadSale(Long id) {

        return loadOrThrow(id, SaleNotFoundException::new, saleRepository::findById);
    }

    private Client loadClient(Long clientID) {

        return loadOrThrow(clientID, ClientNotFoundException::new, clientRepository::findById);
    }

    private Employee loadEmployee(Long employeeID) {

        return loadOrThrow(employeeID, EmployeeNotFoundException::new, employeeRepository::findById);
    }

    private BarberService loadBarberService(Long barberServiceID) {

        return loadOrThrow(barberServiceID, BarberServiceNotFoundException::new, barberServiceRepository::findById);
    }

    private PaymentMethod loadPaymentMethod(Long paymentMethodID) {

        return loadOrThrow(paymentMethodID, PaymentMethodNotFoundException::new, paymentMethodRepository::findById);
    }

    private void checkIfEmployeeIsNullAndBarberServiceNot(Employee employee, BarberService barberService) {

        if (employee == null && barberService != null) throw new EmployeeNotFoundException();
    }

    private void validateNoDuplicatedProductsInSale(SaleCreationDTO saleDto) {

        List<Long> productIDs = getProductItemsListSafely(saleDto).stream().map(ProductItemDTO::getProductID).toList();

        if (productIDs.size() != productIDs.stream().distinct().count()) throw new DuplicatedProductInSaleException();
    }

    private List<ProductItemDTO> getProductItemsListSafely(SaleCreationDTO saleDto) {

        return saleDto.getProductsDetail() == null ? List.of() : saleDto.getProductsDetail();
    }

    private List<Long> generateProductIDsList(SaleCreationDTO saleDto) {

        return getProductItemsListSafely(saleDto).stream().map(ProductItemDTO::getProductID).distinct().toList();
    }

    private List<Product> loadProductListFromIdList(List<Long> productIDs) {

        return productRepository.findAllById(productIDs);
    }

    private void validateProductListSizeAgainstIDsList(List<Long> productIDs, List<Product> productList) {

        if (productIDs.size() != productList.size()) throw new ProductNotFoundException();
    }

    private Map<Long, Product> generateProductMapFromList(List<Product> productList) {

        return productList.stream().collect(Collectors.toMap(Product::getProductID, p -> p));
    }

    private void loadSaleItemListFromDTO(List<SaleItem> saleItemList, SaleCreationDTO saleDto, Map<Long, Product> productMap) {

        getProductItemsListSafely(saleDto).forEach(itemDTO -> {
                    Product product = productMap.get(itemDTO.getProductID());
                    updateStockWithValidation(product, itemDTO, saleItemList);
                }
        );
    }

    private void updateStockWithValidation(Product product, ProductItemDTO itemDTO, List<SaleItem> saleItemList) {

        if (product.getCurrentStockLevel() < itemDTO.getQuantity()) {

            throw new InsufficientProductStockException();
        }

        SaleItem saleItem = SaleItem.builder()
                .product(product)
                .quantity(itemDTO.getQuantity())
                .unitPrice(product.getCurrentPrice())
                .build();

        saleItemList.add(saleItem);

        updateStock(product, itemDTO.getQuantity(), false);
    }

    private Sale generateSaleEntity(
            SaleCreationDTO saleDto,
            Client client,
            Employee employee,
            BarberService barberService,
            PaymentMethod paymentMethod,
            List<SaleItem> saleItemList
    ) {

        return mapper.mapSaleCreationDtoToEntity(saleDto, client, employee, barberService, paymentMethod, saleItemList);

    }

    private void restoreStockFromSaleItemList(Sale saleOnDB) {

        if (saleOnDB.getItems() == null) return;

        saleOnDB.getItems().forEach(item -> updateStock(item.getProduct(), item.getQuantity(), true));
    }

    private <T> void validateIsActive(T entity, Supplier<RuntimeException> exceptionSupplier, Function<T, Boolean> isActiveChecker) {

        if (!isActiveChecker.apply(entity)) throw exceptionSupplier.get();
    }

    private <T> T returnFirstOrEmpty(List<T> list, Supplier<T> emptySupplier) {

        return list.isEmpty() ? emptySupplier.get() : list.getFirst();
    }

    private <T> T loadOrThrow(Long id, Supplier<? extends RuntimeException> exceptionSupplier, Function<Long, java.util.Optional<T>> loader) {

        if (id == null) return null;

        return loader.apply(id).orElseThrow(exceptionSupplier);
    }

    private void saveWithConcurrencyHandling(Runnable saveAction) {

        try {

            saveAction.run();

        } catch (ObjectOptimisticLockingFailureException exception) {

            throw new ConcurrentStockModificationException();
        }
    }

    private void updateStock(Product product, Integer quantity, boolean isRestoration) {

        Integer currentStock = product.getCurrentStockLevel();

        product.setCurrentStockLevel(isRestoration ? currentStock + quantity : currentStock - quantity);
    }

    private AverageSaleTicketStatDTO averageSaleTicketStats(Double averageSaleTotal, Long extraSoldUnits) {

        if (averageSaleTotal == 0.0) return emptyAverageSaleTicketStatDTO();

        return AverageSaleTicketStatDTO.builder()
                .averageTicket(BigDecimal.valueOf(averageSaleTotal))
                .extraSoldUnits(extraSoldUnits)
                .build();
    }
}
