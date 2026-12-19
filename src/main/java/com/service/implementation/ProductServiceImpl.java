package com.service.implementation;

import com.dto.product.ProductCreationDTO;
import com.dto.product.ProductInfoDTO;
import com.dto.product.ProductUpdateDTO;
import com.dto.stats.*;
import com.enums.ProductCategory;
import com.enums.StockStatus;
import com.exceptions.product.DuplicatedProductNameException;
import com.exceptions.product.InvalidProductCurrentPriceException;
import com.exceptions.product.ProductNotFoundException;
import com.exceptions.sale.InsufficientProductStockException;
import com.mapper.interfaces.ProductMapper;
import com.model.Product;
import com.repository.ProductRepository;
import com.repository.SaleItemRepository;
import com.service.interfaces.ProductService;
import com.validation.product.ProductValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.dto.stats.EmptyStatDTOFactory.emptyInventoryAlertStatsDTO;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final SaleItemRepository saleItemRepository;
    private final ProductValidator validator;
    private final ProductMapper mapper;

    @Override
    @Transactional
    public void registerNewProduct(ProductCreationDTO creationDTO) {

        validator.validateDTO(creationDTO);

        checkNameAvailability(creationDTO.getName());

        productRepository.save(mapper.mapProductCreationDTOtoEntity(creationDTO));
    }

    @Override
    @Transactional
    public void deleteProduct(Long productID) {

        Product productToDelete = loadProduct(productID);

        productRepository.delete(productToDelete);
    }

    @Override
    public List<ProductInfoDTO> getProductsList() {

        return mapper.mapProductToInfoDTO(productRepository.findAll());
    }

    public ProductInfoDTO getProduct(Long productID) {

        return mapper.mapProductToInfoDTO(loadProduct(productID));
    }

    @Override
    @Transactional
    public void updateProduct(Long productID, ProductUpdateDTO updateDTO) {

        Product productOnDB = loadProduct(productID);

        validator.validateDTO(updateDTO);

        checkNameAvailability(updateDTO.getName(), productID);

        checkIfNewCurrentPriceIsLowerThanCurrentCost(updateDTO.getCurrentPrice(), productOnDB.getProductCost());

        productRepository.save(mapper.mapProductUpdateDTOtoEntity(productOnDB, updateDTO));
    }

    @Override
    public List<ProductInfoDTO> liveSearch(String productName, ProductCategory selectedCategory, StockStatus selectedStatus) {

        List<Product> products = productRepository.liveSearchWithFilters(productName, selectedCategory);

        List<ProductInfoDTO> mappedProducts = mapper.mapProductToInfoDTO(products);

        return filterByStockStatus(mappedProducts, selectedStatus);
    }

    @Override
    public ProductUpdateDTO getProductForUpdate(Long productID) {

        return mapper.mapProductToUpdateDTO(loadProduct(productID));
    }

    @Override
    public ProductTotalStockStatsDTO getProductCountAndStockStats() {

        ProductTotalStockStatsDTO stats = productRepository.getProductCountAndStockLevelStats();

        return returnStatsOrDefault(stats, EmptyStatDTOFactory::emptyProductTotalStockStatsDTO, this::isValidProductStats);
    }

    @Override
    public ProductMostSoldStatsDTO getProductMostSoldStats() {

        List<ProductMostSoldStatsDTO> stats = saleItemRepository.getProductsSaleStats();

        return returnListStatsOrDefault(stats, EmptyStatDTOFactory::emptyProductMostSoldStatsDTO);
    }

    @Override
    public ProductHighestRevenueStatsDTO getProductHighestRevenueStats() {

        List<ProductHighestRevenueStatsDTO> stats = saleItemRepository.getProductRevenueStats();

        return returnListStatsOrDefault(stats, EmptyStatDTOFactory::emptyProductHighestRevenueStatsDTO);
    }

    @Override
    public ProductStockValueStatsDTO getProductStockValueStat() {

        ProductStockValueStatsDTO stats = productRepository.getTotalStockValue();

        return returnStatsOrDefault(stats, EmptyStatDTOFactory::emptyProductTotalStockValueStatDTO);
    }

    @Override
    public InventoryAlertStatsDTO getInventoryAlertStat() {

        List<InventoryAlertStatsDTO> inventoryAlertStatsDTOS = productRepository.getInventoryAlertStats();

        return validateAndReturnInventoryAlert(inventoryAlertStatsDTOS);
    }

    @Override
    public List<ProductInfoDTO> searchByName(String productName) {

        List<Product> products = productRepository.liveSearchByName(productName);

        return returnMappedProductsOrDefault(products);
    }

    @Override
    public ProductInfoDTO getProductInfo(Long id) {

        Product product = loadProduct(id);

        return mapper.mapProductToInfoDTO(product);
    }

    @Override
    @Transactional
    public void updateProductStock(Long id, Integer quantity, StockUpdateOperation operation) {

        Product product = loadProduct(id);

        validateStockUpdateOperation(quantity, product, operation);

        product.updateStock(quantity, operation);

        productRepository.save(product);
    }

    private boolean isValidProductStats(ProductTotalStockStatsDTO stats) {

        return stats.getOnLowOrCriticalStockCount() != null;
    }

    private List<ProductInfoDTO> filterByStockStatus(List<ProductInfoDTO> products, StockStatus selectedStatus) {

        if (selectedStatus == null) {
            return products;
        }

        return products.stream()
                .filter(product -> product.getCurrentStockStatus().equals(selectedStatus))
                .toList();
    }

    private List<ProductInfoDTO> returnMappedProductsOrDefault(List<Product> products) {

        if (!products.isEmpty()) {

            return mapper.mapProductToInfoDTO(products);
        }

        return List.of();
    }

    private void checkNameAvailability(String name) {

        if (productRepository.existsByNameIgnoreCase(name)) throw new DuplicatedProductNameException();
    }

    private void checkNameAvailability(String name, Long productID) {

        if (productRepository.existsByNameIgnoreCaseAndProductIDNot(name, productID))
            throw new DuplicatedProductNameException();
    }

    private void checkIfNewCurrentPriceIsLowerThanCurrentCost(Double newCurrentPrice, Double persistedProductCost) {

        if (newCurrentPrice != null) {

            if (newCurrentPrice < persistedProductCost) throw new InvalidProductCurrentPriceException();
        }
    }

    private Product loadProduct(Long productID) {

        return productRepository.findById(productID).orElseThrow(ProductNotFoundException::new);
    }

    private void validateStockUpdateOperation(Integer quantity, Product product, StockUpdateOperation operation) {

        if (quantity == null) {
            throw new NullPointerException("El valor ingresado como cantidad es NULL");
        }

        if (quantity < 0) {
            throw new IllegalArgumentException("No es posible ingresar valores negativos en operaciones de stock");
        }

        if (operation == StockUpdateOperation.REMOVE && quantity > product.getCurrentStockLevel()) {
            throw new InsufficientProductStockException();
        }
    }

    private InventoryAlertStatsDTO validateAndReturnInventoryAlert(List<InventoryAlertStatsDTO> inventoryAlertStatsDTOS) {

        if (inventoryAlertStatsDTOS.isEmpty()) {
            return emptyInventoryAlertStatsDTO();
        }

        InventoryAlertStatsDTO statsDTO = inventoryAlertStatsDTOS.getFirst();

        validateAndSetInventoryStatsNulls(statsDTO);

        return statsDTO;
    }

    private void validateAndSetInventoryStatsNulls(InventoryAlertStatsDTO statsDTO) {

        if (statsDTO.getLowStockProductsCount() == null) {
            statsDTO.setLowStockProductsCount(0L);
        }

        if (statsDTO.getOutOfStockProductsCount() == null) {
            statsDTO.setOutOfStockProductsCount(0L);
        }
    }

    private <T> T returnStatsOrDefault(T stats, java.util.function.Supplier<T> emptySupplier) {

        if (stats != null) {
            return stats;
        }
        return emptySupplier.get();
    }

    private <T> T returnStatsOrDefault(T stats, java.util.function.Supplier<T> emptySupplier, java.util.function.Predicate<T> validator) {

        if (stats != null && validator.test(stats)) {
            return stats;
        }

        return emptySupplier.get();
    }

    private <T> T returnListStatsOrDefault(java.util.List<T> stats, java.util.function.Supplier<T> emptySupplier) {

        if (!stats.isEmpty()) {
            return stats.getFirst();
        }

        return emptySupplier.get();
    }

    public enum StockUpdateOperation {
        ADD,
        REMOVE
    }
}
