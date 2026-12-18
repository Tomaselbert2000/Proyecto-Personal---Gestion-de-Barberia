package com.integration;

import com.abstract_test_class.BaseIntegrationTest;
import com.dto.product.ProductCreationDTO;
import com.dto.product.ProductInfoDTO;
import com.dto.product.ProductUpdateDTO;
import com.dto.stats.InventoryAlertStatsDTO;
import com.dto.stats.ProductMostSoldStatsDTO;
import com.dto.stats.ProductStockValueStatsDTO;
import com.dto.stats.ProductTotalStockStatsDTO;
import com.enums.ProductCategory;
import com.enums.StockStatus;
import com.exceptions.product.DuplicatedProductNameException;
import com.exceptions.product.InvalidProductCurrentPriceException;
import com.exceptions.product.ProductNotFoundException;
import com.exceptions.sale.InsufficientProductStockException;
import com.model.Product;
import com.repository.ProductRepository;
import com.service.implementation.ProductServiceImpl;
import com.service.interfaces.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.factory.ProductTestDataFactory.buildValidProductCreationDTO;
import static com.factory.ProductTestDataFactory.buildValidProductUpdateDTO;
import static com.test_constant.ProductTestConstants.CreationValidData.PRODUCT_COST;
import static com.test_constant.ProductTestConstants.CreationValidData.PRODUCT_CURRENT_STOCK_LEVEL;
import static com.test_constant.ProductTestConstants.UpdateValidData.NEW_PRODUCT_COST;
import static com.test_constant.ProductTestConstants.UpdateValidData.NEW_PRODUCT_CURRENT_STOCK_LEVEL;
import static org.junit.jupiter.api.Assertions.*;

public class ProductIntegrationTest extends BaseIntegrationTest<
        ProductRepository,
        ProductCreationDTO,
        ProductUpdateDTO,
        ProductInfoDTO,
        ProductService,
        Product
        > {

    @Override
    @BeforeEach
    protected void init() {

        creationDTO = buildValidProductCreationDTO();
        updateDTO = buildValidProductUpdateDTO();
    }

    @Override
    protected void createDefaultEntity() {

        service.registerNewProduct(creationDTO);
    }

    @Override
    protected void deleteDefaultEntity(Long id) {

        service.deleteProduct(id);
    }

    @Override
    protected void updateEntity(Long id, ProductUpdateDTO productUpdateDTO) {

        service.updateProduct(id, productUpdateDTO);
    }

    @Override
    protected ProductInfoDTO getInfoDTO(Long id) {

        return service.getProductInfo(id);
    }

    @Test
    @DisplayName("Dado un DTO de creación válido, al registrar un producto, entonces el producto se persiste")
    void givenValidProductCreationDTO_WhenRegisteringProduct_ThenProductIsPersisted() {

        assertDoesNotThrow(this::createDefaultEntity);

        assertEquals(1, countEntityOcurrencesOnRepo());
    }

    @Test
    @DisplayName("Dado un producto con nombre duplicado, al registrar un producto, entonces se lanza DuplicatedProductNameException")
    void givenProductWithDuplicateName_WhenRegisteringProduct_ThenThrowsDuplicatedProductNameException() {

        createDefaultEntity();

        ProductCreationDTO duplicatedNameProduct = buildValidProductCreationDTO();

        assertThrows(DuplicatedProductNameException.class, () -> service.registerNewProduct(duplicatedNameProduct));
    }

    @Test
    @DisplayName("Dado un producto con nombre duplicado (mayúsculas/minúsculas distintas), al registrar un producto, entonces se lanza DuplicatedProductNameException")
    void givenProductWithDuplicateNameDifferentCasing_WhenRegisteringProduct_ThenThrowsDuplicatedProductNameException() {

        createDefaultEntity();

        ProductCreationDTO duplicatedNameProduct = buildValidProductCreationDTO();

        duplicatedNameProduct.setName(creationDTO.getName().toLowerCase());

        assertThrows(DuplicatedProductNameException.class, () -> service.registerNewProduct(duplicatedNameProduct));
    }

    @Test
    @DisplayName("Dado un repositorio vacío, al obtener la lista de productos, entonces retorna una lista vacía")
    void givenEmptyRepository_WhenGettingProductList_ThenReturnsEmptyList() {

        setupEmptyRepository();

        assertEquals(0, countEntityOcurrencesOnRepo());
    }

    @Test
    @DisplayName("Dados productos existentes, al obtener la lista de productos, entonces retorna todos los productos")
    void givenExistingProducts_WhenGettingProductList_ThenReturnsAllProducts() {

        createDefaultEntity();

        var dto = buildValidProductCreationDTO();

        dto.setName("New name"); // name modified to avoid collisions on repo

        service.registerNewProduct(dto);

        assertEquals(2, countEntityOcurrencesOnRepo());
    }

    @Test
    @DisplayName("Dado búsqueda en vivo sin filtros, al buscar productos, entonces retorna todos los productos")
    void givenLiveSearchWithoutFilters_WhenSearchingProducts_ThenReturnsAllProducts() {

        createDefaultEntity();

        var dto = buildValidProductCreationDTO();

        dto.setName("New name");

        service.registerNewProduct(dto);

        List<ProductInfoDTO> liveSearch = service.liveSearch(null, null, null);

        assertEquals(2, liveSearch.size());
    }

    @Test
    @DisplayName("Dada búsqueda en vivo con filtro de categoría, al buscar productos, entonces retorna solo la categoría coincidente")
    void givenLiveSearchWithCategoryFilter_WhenSearchingProducts_ThenReturnsOnlyMatchingCategory() {

        createDefaultEntity();

        var dto = buildValidProductCreationDTO();

        dto.setName("New name");
        dto.setCategory(ProductCategory.SHAMPOO);

        service.registerNewProduct(dto);

        List<ProductInfoDTO> liveSearch = service.liveSearch(null, ProductCategory.SHAMPOO, null);

        assertEquals(1, liveSearch.size());
    }

    @Test
    @DisplayName("Dada búsqueda en vivo con filtro de estado, al buscar productos, entonces retorna solo el estado coincidente")
    void givenLiveSearchWithStatusFilter_WhenSearchingProducts_ThenReturnsOnlyMatchingStatus() {

        createDefaultEntity();

        var dto = buildValidProductCreationDTO();

        dto.setName("New name");
        dto.setCategory(ProductCategory.SHAMPOO);
        dto.setCurrentStockLevel(10);
        dto.setSafetyStockLevel(50);

        service.registerNewProduct(dto);

        List<ProductInfoDTO> liveSearch = service.liveSearch(null, null, StockStatus.CRITICO);

        assertEquals(1, liveSearch.size());
        assertEquals(StockStatus.CRITICO, liveSearch.getFirst().getCurrentStockStatus());
    }

    @Test
    @DisplayName("Dado un DTO de actualización válido, al actualizar un producto, entonces el producto se actualiza")
    void givenValidProductUpdateDTO_WhenUpdatingProduct_ThenProductIsUpdated() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();

        Long id = productOnRepo.getProductID();

        assertDoesNotThrow(() -> updateEntity(id, updateDTO));
    }

    @Test
    @DisplayName("Dado un producto con precio menor al costo, al actualizar un producto, entonces se lanza InvalidProductCurrentPriceException")
    void givenProductWithPriceLowerThanCost_WhenUpdatingProduct_ThenThrowsInvalidProductCurrentPriceException() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();
        Long id = productOnRepo.getProductID();

        Double currentProductPrice = productOnRepo.getCurrentPrice();

        updateDTO.setCurrentPrice(currentProductPrice - 1000.0);

        assertThrows(InvalidProductCurrentPriceException.class, () -> updateEntity(id, updateDTO));
    }

    @Test
    @DisplayName("Dado un producto con nombre duplicado después de actualizar, al actualizar un producto, entonces se lanza DuplicatedProductNameException")
    void givenProductWithDuplicateNameAfterUpdate_WhenUpdatingProduct_ThenThrowsDuplicatedProductNameException() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();
        Long id = productOnRepo.getProductID();

        ProductCreationDTO secondProduct = buildValidProductCreationDTO();

        secondProduct.setName("Nuevo producto");

        service.registerNewProduct(secondProduct);

        ProductUpdateDTO updateDTOWithDuplicateName = buildValidProductUpdateDTO();

        updateDTOWithDuplicateName.setName("nuevo producto");

        assertThrows(DuplicatedProductNameException.class, () -> updateEntity(id, updateDTOWithDuplicateName));
    }

    @Test
    @DisplayName("Dado un producto inexistente, al actualizar un producto, entonces se lanza ProductNotFoundException")
    void givenNonExistingProduct_WhenUpdatingProduct_ThenThrowsProductNotFoundException() {

        setupEmptyRepository();

        assertThrows(ProductNotFoundException.class, () -> updateEntity(999L, updateDTO));
    }

    @Test
    @DisplayName("Dado un producto con stock suficiente, al agregar stock, entonces el stock se incrementa")
    void givenProductWithSufficientStock_WhenAddingStock_ThenStockIsIncreased() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();

        Long id = productOnRepo.getProductID();
        Integer stockBeforeUpdate = productOnRepo.getCurrentStockLevel();

        Integer quantityToAdd = 50;

        service.updateProductStock(id, quantityToAdd, ProductServiceImpl.StockUpdateOperation.ADD);

        Integer stockAfterUpdate = service.getProductInfo(id).getCurrentStockLevel();

        assertEquals(stockBeforeUpdate + 50, stockAfterUpdate);
    }

    @Test
    @DisplayName("Dado un producto con stock suficiente, al quitar stock, entonces el stock se disminuye")
    void givenProductWithSufficientStock_WhenRemovingStock_ThenStockIsDecreased() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();

        Long id = productOnRepo.getProductID();
        Integer stockBeforeUpdate = productOnRepo.getCurrentStockLevel();

        Integer quantityToRemove = 50;

        service.updateProductStock(id, quantityToRemove, ProductServiceImpl.StockUpdateOperation.REMOVE);

        Integer stockAfterUpdate = service.getProductInfo(id).getCurrentStockLevel();

        assertEquals(stockBeforeUpdate - 50, stockAfterUpdate);
    }

    @Test
    @DisplayName("Dado un producto con stock insuficiente, al quitar stock, entonces se lanza InsufficientProductStockException")
    void givenProductWithInsufficientStock_WhenRemovingStock_ThenThrowsInsufficientProductStockException() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();

        Long id = productOnRepo.getProductID();
        Integer stockBeforeUpdate = productOnRepo.getCurrentStockLevel();

        Integer quantityThatCantBeRemoved = 5000;

        assertThrows(InsufficientProductStockException.class, () -> service.updateProductStock(id, quantityThatCantBeRemoved, ProductServiceImpl.StockUpdateOperation.REMOVE));

        Integer stockAfterUpdate = service.getProductInfo(id).getCurrentStockLevel();

        assertEquals(stockBeforeUpdate, stockAfterUpdate);
    }

    @Test
    @DisplayName("Dado un producto existente, al eliminar un producto, entonces el producto se elimina")
    void givenExistingProduct_WhenDeletingProduct_ThenProductIsRemoved() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();

        Long id = productOnRepo.getProductID();

        assertDoesNotThrow(() -> service.deleteProduct(id));
    }

    @Test
    @DisplayName("Dado un producto inexistente, al eliminar un producto, entonces se lanza ProductNotFoundException")
    void givenNonExistingProduct_WhenDeletingProduct_ThenThrowsProductNotFoundException() {

        setupEmptyRepository();

        Long nonExistingProductId = 999L;

        assertThrows(ProductNotFoundException.class, () -> service.deleteProduct(nonExistingProductId));
    }

    @Test
    @DisplayName("Dado un producto existente, al obtener un producto, entonces retorna la información del producto")
    void givenExistingProduct_WhenGettingProduct_ThenReturnsProductInfo() {

        createDefaultEntity();

        var productOnRepo = getFirstEntityOnRepoList();

        Long id = productOnRepo.getProductID();

        ProductInfoDTO productInfo = getInfoDTO(id);

        assertAll(
                () -> assertNotNull(productInfo),
                () -> assertEquals(id, productInfo.getId()),
                () -> assertEquals(productOnRepo.getName(), productInfo.getName()),
                () -> assertEquals(productOnRepo.getProductCost(), productInfo.getProductCost()),
                () -> assertEquals(productOnRepo.getCurrentPrice(), productInfo.getCurrentPrice()),
                () -> assertEquals(productOnRepo.getCurrentStockLevel(), productInfo.getCurrentStockLevel()),
                () -> assertEquals(productOnRepo.getSafetyStockLevel(), productInfo.getSafetyStockLevel()),
                () -> assertEquals(productOnRepo.getStockStatus(), productInfo.getCurrentStockStatus())
        );
    }

    @Test
    @DisplayName("Dado un producto inexistente, al obtener un producto, entonces se lanza ProductNotFoundException")
    void givenNonExistingProduct_WhenGettingProduct_ThenThrowsProductNotFoundException() {

        setupEmptyRepository();

        Long nonExistingProductId = 999L;

        assertThrows(ProductNotFoundException.class, () -> getInfoDTO(nonExistingProductId));
    }

    @Test
    @DisplayName("Dado un producto existente, al obtener un producto para actualizar, entonces retorna el DTO de actualización")
    void givenExistingProduct_WhenGettingProductForUpdate_ThenReturnsUpdateDTO() {

    }

    @Test
    @DisplayName("Dado un producto inexistente, al obtener un producto para actualizar, entonces se lanza ProductNotFoundException")
    void givenNonExistingProduct_WhenGettingProductForUpdate_ThenThrowsProductNotFoundException() {

        setupEmptyRepository();

        Long nonExistingProductId = 999L;

        assertThrows(ProductNotFoundException.class, () -> service.updateProduct(nonExistingProductId, updateDTO));
    }

    @Test
    @DisplayName("Dado un repositorio vacío, al obtener estadísticas de conteo y stock, entonces retorna estadísticas vacías")
    void givenEmptyRepository_WhenGettingProductCountAndStockStats_ThenReturnsEmptyStats() {

        setupEmptyRepository();

        ProductTotalStockStatsDTO statsDTO = service.getProductCountAndStockStats();
        InventoryAlertStatsDTO alertStatsDTO = service.getInventoryAlertStat();

        assertAll(
                () -> assertNotNull(statsDTO),
                () -> assertEquals(0L, statsDTO.getProductCount()),
                () -> assertEquals(0L, statsDTO.getOnLowOrCriticalStockCount()),
                () -> assertNotNull(alertStatsDTO),
                () -> assertEquals(0L, alertStatsDTO.getLowStockProductsCount()),
                () -> assertEquals(0L, alertStatsDTO.getOutOfStockProductsCount())
        );
    }

    @Test
    @DisplayName("Dados productos existentes, al obtener estadísticas de conteo y stock, entonces retorna estadísticas válidas")
    void givenExistingProducts_WhenGettingProductCountAndStockStats_ThenReturnsValidStats() {

        createDefaultEntity();

        ProductTotalStockStatsDTO statsDTO = service.getProductCountAndStockStats();

        assertAll(
                () -> assertNotNull(statsDTO),
                () -> assertEquals(1L, statsDTO.getProductCount(), "Debe haber 1 producto en el repositorio"),
                () -> assertEquals(0L, statsDTO.getOnLowOrCriticalStockCount(), "El producto tiene stock EXCEDIDO, no debe contar como bajo/crítico")
        );
    }

    @Test
    @DisplayName("Dadas ventas vacías, al obtener estadísticas del producto más vendido, entonces retorna estadísticas vacías")
    void givenEmptySales_WhenGettingProductMostSoldStats_ThenReturnsEmptyStats() {

        setupEmptyRepository();

        ProductMostSoldStatsDTO statsDTO = service.getProductMostSoldStats();

        assertAll(
                () -> assertNotNull(statsDTO, "El DTO de estadísticas no debe ser null"),
                () -> assertEquals("Sin datos", statsDTO.getProductName(), "Debe retornar 'Sin datos' cuando no hay ventas"),
                () -> assertEquals(0L, statsDTO.getUnitsSold(), "Debe retornar 0 unidades vendidas cuando no hay ventas")
        );
    }

    @Test
    @DisplayName("Dadas ventas existentes, al obtener estadísticas del producto más vendido, entonces retorna el producto más vendido")
    void givenExistingSales_WhenGettingProductMostSoldStats_ThenReturnsMostSoldProduct() {

    }

    @Test
    @DisplayName("Dadas ventas vacías, al obtener estadísticas de mayor facturación, entonces retorna estadísticas vacías")
    void givenEmptySales_WhenGettingProductHighestRevenueStats_ThenReturnsEmptyStats() {

    }

    @Test
    @DisplayName("Dadas ventas existentes, al obtener estadísticas de mayor facturación, entonces retorna el producto de mayor facturación")
    void givenExistingSales_WhenGettingProductHighestRevenueStats_ThenReturnsHighestRevenueProduct() {

    }

    @Test
    @DisplayName("Dados productos en stock, al obtener estadísticas de valor de stock, entonces retorna estadísticas válidas")
    void givenProductsInStock_WhenGettingProductStockValueStat_ThenReturnsValidStats() {

        ProductCreationDTO firstProduct = buildValidProductCreationDTO();
        ProductCreationDTO secondProduct = buildValidProductCreationDTO();

        secondProduct.setName("Nuevo producto");
        secondProduct.setProductCost(NEW_PRODUCT_COST);
        secondProduct.setCurrentStockLevel(NEW_PRODUCT_CURRENT_STOCK_LEVEL);

        service.registerNewProduct(firstProduct);
        service.registerNewProduct(secondProduct);

        ProductStockValueStatsDTO statsDTO = service.getProductStockValueStat();

        double expectedTotalStockValue = (PRODUCT_COST * PRODUCT_CURRENT_STOCK_LEVEL) + (NEW_PRODUCT_COST * NEW_PRODUCT_CURRENT_STOCK_LEVEL);
        int expectedTotalUnits = PRODUCT_CURRENT_STOCK_LEVEL + NEW_PRODUCT_CURRENT_STOCK_LEVEL;

        assertAll(
                () -> assertNotNull(statsDTO),
                () -> assertEquals(expectedTotalStockValue, statsDTO.getTotalStockValue(), "El valor total del stock debe ser la suma de (costo × stock) de todos los productos"),
                () -> assertEquals(expectedTotalUnits, statsDTO.getTotalUnits(), "El total de unidades debe ser la suma de todos los stocks actuales")
        );
    }
}
