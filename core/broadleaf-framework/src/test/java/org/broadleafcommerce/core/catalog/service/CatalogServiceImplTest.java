/*-
 * #%L
 * BroadleafCommerce Framework
 * %%
 * Copyright (C) 2009 - 2025 Broadleaf Commerce
 * %%
 * Licensed under the Broadleaf Fair Use License Agreement, Version 1.0
 * (the "Fair Use License" located  at http://license.broadleafcommerce.org/fair_use_license-1.0.txt)
 * unless the restrictions on use therein are violated and require payment to Broadleaf in which case
 * the Broadleaf End User License Agreement (EULA), Version 1.1
 * (the "Commercial License" located at http://license.broadleafcommerce.org/commercial_license-1.1.txt)
 * shall apply.
 * 
 * Alternatively, the Commercial License may be replaced with a mutually agreed upon license (the "Custom License")
 * between you and Broadleaf Commerce. You may not use this file except in compliance with the applicable license.
 * #L%
 */
package org.broadleafcommerce.core.catalog.service;

import org.broadleafcommerce.common.extension.ExtensionResultHolder;
import org.broadleafcommerce.common.extension.ExtensionResultStatusType;
import org.broadleafcommerce.core.catalog.dao.CategoryDao;
import org.broadleafcommerce.core.catalog.dao.ProductDao;
import org.broadleafcommerce.core.catalog.dao.ProductOptionDao;
import org.broadleafcommerce.core.catalog.dao.SkuDao;
import org.broadleafcommerce.core.catalog.domain.Category;
import org.broadleafcommerce.core.catalog.domain.CategoryImpl;
import org.broadleafcommerce.core.catalog.domain.Product;
import org.broadleafcommerce.core.catalog.domain.ProductBundle;
import org.broadleafcommerce.core.catalog.domain.ProductImpl;
import org.broadleafcommerce.core.catalog.domain.ProductOption;
import org.broadleafcommerce.core.catalog.domain.ProductOptionImpl;
import org.broadleafcommerce.core.catalog.domain.ProductOptionValue;
import org.broadleafcommerce.core.catalog.domain.ProductOptionValueImpl;
import org.broadleafcommerce.core.catalog.domain.Sku;
import org.broadleafcommerce.core.catalog.domain.SkuFee;
import org.broadleafcommerce.core.catalog.domain.SkuImpl;
import org.broadleafcommerce.core.catalog.domain.dto.AssignedProductOptionDTO;
import org.broadleafcommerce.core.catalog.service.type.ProductType;
import org.broadleafcommerce.core.order.domain.OrderItemAttribute;
import org.broadleafcommerce.core.search.domain.SearchCriteria;
import org.easymock.EasyMock;
import org.easymock.IAnswer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import junit.framework.TestCase;

import static org.easymock.EasyMock.*;

public class CatalogServiceImplTest extends TestCase {

    private CatalogServiceImpl catalogService;
    private CategoryDao mockCategoryDao;
    private ProductDao mockProductDao;
    private SkuDao mockSkuDao;
    private ProductOptionDao mockProductOptionDao;
    private CatalogServiceExtensionManager mockExtensionManager;
    private CatalogServiceExtensionHandler mockExtensionHandler;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        catalogService = new CatalogServiceImpl();
        
        mockCategoryDao = createMock(CategoryDao.class);
        mockProductDao = createMock(ProductDao.class);
        mockSkuDao = createMock(SkuDao.class);
        mockProductOptionDao = createMock(ProductOptionDao.class);
        mockExtensionManager = createMock(CatalogServiceExtensionManager.class);
        mockExtensionHandler = createMock(CatalogServiceExtensionHandler.class);
        
        catalogService.categoryDao = mockCategoryDao;
        catalogService.productDao = mockProductDao;
        catalogService.skuDao = mockSkuDao;
        catalogService.productOptionDao = mockProductOptionDao;
        catalogService.extensionManager = mockExtensionManager;
    }

    
    public void testFindProductById() {
        Long productId = 1L;
        Product expectedProduct = new ProductImpl();
        expectedProduct.setId(productId);
        
        expect(mockProductDao.readProductById(productId)).andReturn(expectedProduct);
        replay(mockProductDao);
        
        Product result = catalogService.findProductById(productId);
        
        assertEquals(expectedProduct, result);
        verify(mockProductDao);
    }
    
    public void testFindProductByExternalId() {
        String externalId = "EXT123";
        Product expectedProduct = new ProductImpl();
        
        expect(mockProductDao.readProductByExternalId(externalId)).andReturn(expectedProduct);
        replay(mockProductDao);
        
        Product result = catalogService.findProductByExternalId(externalId);
        
        assertEquals(expectedProduct, result);
        verify(mockProductDao);
    }
    
    public void testFindProductsByName() {
        String searchName = "Test Product";
        List<Product> expectedProducts = Arrays.asList(new ProductImpl(), new ProductImpl());
        
        expect(mockProductDao.readProductsByName(searchName)).andReturn(expectedProducts);
        replay(mockProductDao);
        
        List<Product> result = catalogService.findProductsByName(searchName);
        
        assertEquals(expectedProducts, result);
        verify(mockProductDao);
    }
    
    public void testFindProductsByNameWithPagination() {
        String searchName = "Test Product";
        int limit = 10;
        int offset = 0;
        List<Product> expectedProducts = Arrays.asList(new ProductImpl());
        
        expect(mockProductDao.readProductsByName(searchName, limit, offset)).andReturn(expectedProducts);
        replay(mockProductDao);
        
        List<Product> result = catalogService.findProductsByName(searchName, limit, offset);
        
        assertEquals(expectedProducts, result);
        verify(mockProductDao);
    }
    
    public void testSaveProduct() {
        Product product = new ProductImpl();
        Product savedProduct = new ProductImpl();
        savedProduct.setId(1L);
        
        expect(mockProductDao.save(product)).andReturn(savedProduct);
        replay(mockProductDao);
        
        Product result = catalogService.saveProduct(product);
        
        assertEquals(savedProduct, result);
        verify(mockProductDao);
    }

    public void testFindActiveProductsByCategory() {
        Category category = new CategoryImpl();
        category.setId(1L);
        List<Product> expectedProducts = Arrays.asList(new ProductImpl(), new ProductImpl());
        
        expect(mockProductDao.readActiveProductsByCategory(category.getId())).andReturn(expectedProducts);
        replay(mockProductDao);
        
        List<Product> result = catalogService.findActiveProductsByCategory(category);
        
        assertEquals(expectedProducts, result);
        verify(mockProductDao);
    }

    public void testFindActiveProductsByCategoryWithPagination() {
        Category category = new CategoryImpl();
        category.setId(1L);
        int limit = 10;
        int offset = 0;
        List<Product> expectedProducts = Arrays.asList(new ProductImpl());
        
        expect(mockProductDao.readActiveProductsByCategory(category.getId(), limit, offset)).andReturn(expectedProducts);
        replay(mockProductDao);
        
        List<Product> result = catalogService.findActiveProductsByCategory(category, limit, offset);
        
        assertEquals(expectedProducts, result);
        verify(mockProductDao);
    }

    public void testFindFilteredActiveProductsByCategory() {
        Category category = new CategoryImpl();
        category.setId(1L);
        SearchCriteria searchCriteria = createMock(SearchCriteria.class);
        List<Product> expectedProducts = Arrays.asList(new ProductImpl());
        
        expect(mockProductDao.readFilteredActiveProductsByCategory(category.getId(), searchCriteria)).andReturn(expectedProducts);
        replay(mockProductDao);
        
        List<Product> result = catalogService.findFilteredActiveProductsByCategory(category, searchCriteria);
        
        assertEquals(expectedProducts, result);
        verify(mockProductDao);
    }

    public void testRemoveProduct() {
        Product product = new ProductImpl();
        product.setId(1L);
        
        mockProductDao.delete(product);
        expectLastCall();
        replay(mockProductDao);
        
        catalogService.removeProduct(product);
        
        verify(mockProductDao);
    }

    
    public void testFindCategoryById() {
        Long categoryId = 1L;
        Category expectedCategory = new CategoryImpl();
        expectedCategory.setId(categoryId);
        
        expect(mockCategoryDao.readCategoryById(categoryId)).andReturn(expectedCategory);
        replay(mockCategoryDao);
        
        Category result = catalogService.findCategoryById(categoryId);
        
        assertEquals(expectedCategory, result);
        verify(mockCategoryDao);
    }
    
    public void testFindCategoryByExternalId() {
        String externalId = "CAT123";
        Category expectedCategory = new CategoryImpl();
        
        expect(mockCategoryDao.readCategoryByExternalId(externalId)).andReturn(expectedCategory);
        replay(mockCategoryDao);
        
        Category result = catalogService.findCategoryByExternalId(externalId);
        
        assertEquals(expectedCategory, result);
        verify(mockCategoryDao);
    }
    
    public void testFindCategoriesByName() {
        String categoryName = "Test Category";
        List<Category> expectedCategories = Arrays.asList(new CategoryImpl(), new CategoryImpl());
        
        expect(mockCategoryDao.readCategoriesByName(categoryName)).andReturn(expectedCategories);
        replay(mockCategoryDao);
        
        List<Category> result = catalogService.findCategoriesByName(categoryName);
        
        assertEquals(expectedCategories, result);
        verify(mockCategoryDao);
    }

    public void testFindCategoriesByNameWithPagination() {
        String categoryName = "Test Category";
        int limit = 10;
        int offset = 0;
        List<Category> expectedCategories = Arrays.asList(new CategoryImpl());
        
        expect(mockCategoryDao.readCategoriesByName(categoryName, limit, offset)).andReturn(expectedCategories);
        replay(mockCategoryDao);
        
        List<Category> result = catalogService.findCategoriesByName(categoryName, limit, offset);
        
        assertEquals(expectedCategories, result);
        verify(mockCategoryDao);
    }
    
    public void testSaveCategory() {
        Category category = new CategoryImpl();
        Category savedCategory = new CategoryImpl();
        savedCategory.setId(1L);
        
        expect(mockCategoryDao.save(category)).andReturn(savedCategory);
        replay(mockCategoryDao);
        
        Category result = catalogService.saveCategory(category);
        
        assertEquals(savedCategory, result);
        verify(mockCategoryDao);
    }
    
    public void testRemoveCategory() {
        Category category = new CategoryImpl();
        category.setId(1L);
        
        mockCategoryDao.delete(category);
        expectLastCall();
        replay(mockCategoryDao);
        
        catalogService.removeCategory(category);
        
        verify(mockCategoryDao);
    }

    public void testFindAllCategories() {
        List<Category> expectedCategories = Arrays.asList(new CategoryImpl(), new CategoryImpl());
        
        expect(mockCategoryDao.readAllCategories()).andReturn(expectedCategories);
        replay(mockCategoryDao);
        
        List<Category> result = catalogService.findAllCategories();
        
        assertEquals(expectedCategories, result);
        verify(mockCategoryDao);
    }

    public void testFindAllCategoriesWithPagination() {
        int limit = 10;
        int offset = 0;
        List<Category> expectedCategories = Arrays.asList(new CategoryImpl());
        
        expect(mockCategoryDao.readAllCategories(limit, offset)).andReturn(expectedCategories);
        replay(mockCategoryDao);
        
        List<Category> result = catalogService.findAllCategories(limit, offset);
        
        assertEquals(expectedCategories, result);
        verify(mockCategoryDao);
    }

    public void testCreateCategory() {
        Category expectedCategory = new CategoryImpl();
        
        expect(mockCategoryDao.create()).andReturn(expectedCategory);
        replay(mockCategoryDao);
        
        Category result = catalogService.createCategory();
        
        assertEquals(expectedCategory, result);
        verify(mockCategoryDao);
    }

    
    public void testFindSkuById() {
        Long skuId = 1L;
        Sku expectedSku = new SkuImpl();
        expectedSku.setId(skuId);
        
        expect(mockSkuDao.readSkuById(skuId)).andReturn(expectedSku);
        replay(mockSkuDao);
        
        Sku result = catalogService.findSkuById(skuId);
        
        assertEquals(expectedSku, result);
        verify(mockSkuDao);
    }
    
    public void testFindSkuByExternalId() {
        String externalId = "SKU123";
        Sku expectedSku = new SkuImpl();
        
        expect(mockSkuDao.readSkuByExternalId(externalId)).andReturn(expectedSku);
        replay(mockSkuDao);
        
        Sku result = catalogService.findSkuByExternalId(externalId);
        
        assertEquals(expectedSku, result);
        verify(mockSkuDao);
    }
    
    public void testFindSkuByUpc() {
        String upc = "123456789";
        Sku expectedSku = new SkuImpl();
        
        expect(mockSkuDao.readSkuByUpc(upc)).andReturn(expectedSku);
        replay(mockSkuDao);
        
        Sku result = catalogService.findSkuByUpc(upc);
        
        assertEquals(expectedSku, result);
        verify(mockSkuDao);
    }
    
    public void testSaveSku() {
        Sku sku = new SkuImpl();
        Sku savedSku = new SkuImpl();
        savedSku.setId(1L);
        
        expect(mockSkuDao.save(sku)).andReturn(savedSku);
        replay(mockSkuDao);
        
        Sku result = catalogService.saveSku(sku);
        
        assertEquals(savedSku, result);
        verify(mockSkuDao);
    }
    
    public void testSaveSkuFee() {
        SkuFee fee = createMock(SkuFee.class);
        SkuFee savedFee = createMock(SkuFee.class);
        
        expect(mockSkuDao.saveSkuFee(fee)).andReturn(savedFee);
        replay(mockSkuDao);
        
        SkuFee result = catalogService.saveSkuFee(fee);
        
        assertEquals(savedFee, result);
        verify(mockSkuDao);
    }

    public void testFindAllSkus() {
        List<Sku> expectedSkus = Arrays.asList(new SkuImpl(), new SkuImpl());
        
        expect(mockSkuDao.readAllSkus()).andReturn(expectedSkus);
        replay(mockSkuDao);
        
        List<Sku> result = catalogService.findAllSkus();
        
        assertEquals(expectedSkus, result);
        verify(mockSkuDao);
    }

    public void testCreateSku() {
        Sku expectedSku = new SkuImpl();
        
        expect(mockSkuDao.create()).andReturn(expectedSku);
        replay(mockSkuDao);
        
        Sku result = catalogService.createSku();
        
        assertEquals(expectedSku, result);
        verify(mockSkuDao);
    }

    
    public void testFindCategoryByURIWithExtensionManager() {
        String uri = "/test-category";
        Category expectedCategory = new CategoryImpl();
        
        expect(mockExtensionManager.getProxy()).andReturn(mockExtensionHandler);
        expect(mockExtensionHandler.findCategoryByURI(anyObject(CatalogContextDTO.class), eq(uri), anyObject(ExtensionResultHolder.class)))
            .andAnswer(new IAnswer<ExtensionResultStatusType>() {
                @Override
                public ExtensionResultStatusType answer() throws Throwable {
                    ExtensionResultHolder holder = (ExtensionResultHolder) getCurrentArguments()[2];
                    holder.setResult(expectedCategory);
                    return ExtensionResultStatusType.HANDLED;
                }
            });
        replay(mockExtensionManager, mockExtensionHandler);
        
        Category result = catalogService.findCategoryByURI(uri);
        
        assertEquals(expectedCategory, result);
        verify(mockExtensionManager, mockExtensionHandler);
    }
    
    public void testFindCategoryByURIWithoutExtensionManager() {
        String uri = "/test-category";
        Category expectedCategory = new CategoryImpl();
        
        catalogService.extensionManager = null;
        expect(mockCategoryDao.findCategoryByURI(uri)).andReturn(expectedCategory);
        replay(mockCategoryDao);
        
        Category result = catalogService.findCategoryByURI(uri);
        
        assertEquals(expectedCategory, result);
        verify(mockCategoryDao);
    }

    public void testFindCategoryByURIExtensionNotHandled() {
        String uri = "/test-category";
        Category expectedCategory = new CategoryImpl();
        
        expect(mockExtensionManager.getProxy()).andReturn(mockExtensionHandler);
        expect(mockExtensionHandler.findCategoryByURI(anyObject(CatalogContextDTO.class), eq(uri), anyObject(ExtensionResultHolder.class)))
            .andReturn(ExtensionResultStatusType.NOT_HANDLED);
        expect(mockCategoryDao.findCategoryByURI(uri)).andReturn(expectedCategory);
        replay(mockExtensionManager, mockExtensionHandler, mockCategoryDao);
        
        Category result = catalogService.findCategoryByURI(uri);
        
        assertEquals(expectedCategory, result);
        verify(mockExtensionManager, mockExtensionHandler, mockCategoryDao);
    }
    
    public void testFindProductByURIWithExtensionManager() {
        String uri = "/test-product";
        Product expectedProduct = new ProductImpl();
        
        expect(mockExtensionManager.getProxy()).andReturn(mockExtensionHandler);
        expect(mockExtensionHandler.findProductByURI(anyObject(CatalogContextDTO.class), eq(uri), anyObject(ExtensionResultHolder.class)))
            .andAnswer(new IAnswer<ExtensionResultStatusType>() {
                @Override
                public ExtensionResultStatusType answer() throws Throwable {
                    ExtensionResultHolder holder = (ExtensionResultHolder) getCurrentArguments()[2];
                    holder.setResult(expectedProduct);
                    return ExtensionResultStatusType.HANDLED;
                }
            });
        replay(mockExtensionManager, mockExtensionHandler);
        
        Product result = catalogService.findProductByURI(uri);
        
        assertEquals(expectedProduct, result);
        verify(mockExtensionManager, mockExtensionHandler);
    }

    public void testFindProductByURIWithoutExtensionManager() {
        String uri = "/test-product";
        Product expectedProduct = new ProductImpl();
        expectedProduct.setUrl(uri);
        List<Product> products = Arrays.asList(expectedProduct);
        
        catalogService.extensionManager = null;
        expect(mockProductDao.findProductByURI(uri)).andReturn(products);
        replay(mockProductDao);
        
        Product result = catalogService.findProductByURI(uri);
        
        assertEquals(expectedProduct, result);
        verify(mockProductDao);
    }

    public void testFindSkuByURIWithExtensionManager() {
        String uri = "/test-sku";
        Sku expectedSku = new SkuImpl();
        
        expect(mockExtensionManager.getProxy()).andReturn(mockExtensionHandler);
        expect(mockExtensionHandler.findSkuByURI(anyObject(CatalogContextDTO.class), eq(uri), anyObject(ExtensionResultHolder.class)))
            .andAnswer(new IAnswer<ExtensionResultStatusType>() {
                @Override
                public ExtensionResultStatusType answer() throws Throwable {
                    ExtensionResultHolder holder = (ExtensionResultHolder) getCurrentArguments()[2];
                    holder.setResult(expectedSku);
                    return ExtensionResultStatusType.HANDLED;
                }
            });
        replay(mockExtensionManager, mockExtensionHandler);
        
        Sku result = catalogService.findSkuByURI(uri);
        
        assertEquals(expectedSku, result);
        verify(mockExtensionManager, mockExtensionHandler);
    }
    
    public void testFindOriginalProductByURIWithSingleProduct() {
        String uri = "/test-product";
        Product expectedProduct = new ProductImpl();
        expectedProduct.setUrl(uri);
        List<Product> products = Arrays.asList(expectedProduct);
        
        expect(mockProductDao.findProductByURI(uri)).andReturn(products);
        replay(mockProductDao);
        
        Product result = catalogService.findOriginalProductByURI(uri);
        
        assertEquals(expectedProduct, result);
        verify(mockProductDao);
    }
    
    public void testFindOriginalProductByURIWithMultipleProductsDirectHit() {
        String uri = "/test-product";
        Product product1 = new ProductImpl();
        product1.setUrl("/other-product");
        Product product2 = new ProductImpl();
        product2.setUrl(uri);
        List<Product> products = Arrays.asList(product1, product2);
        
        expect(mockProductDao.findProductByURI(uri)).andReturn(products);
        replay(mockProductDao);
        
        Product result = catalogService.findOriginalProductByURI(uri);
        
        assertEquals(product2, result);
        verify(mockProductDao);
    }
    
    public void testFindOriginalProductByURIWithMultipleProductsGeneratedURL() {
        String uri = "/test-product";
        Product product1 = new ProductImpl();
        product1.setUrl("/other-product");
        Product product2 = new ProductImpl();
        product2.setUrl("/another-product");
        List<Product> products = Arrays.asList(product1, product2);
        
        expect(mockProductDao.findProductByURI(uri)).andReturn(products);
        replay(mockProductDao);
        
        Product result = catalogService.findOriginalProductByURI(uri);
        
        assertEquals(product1, result);
        verify(mockProductDao);
    }
    
    public void testFindOriginalProductByURIReturnsNull() {
        String uri = "/nonexistent-product";
        
        expect(mockProductDao.findProductByURI(uri)).andReturn(null);
        replay(mockProductDao);
        
        Product result = catalogService.findOriginalProductByURI(uri);
        
        assertNull(result);
        verify(mockProductDao);
    }

    public void testFindOriginalProductByURIEmptyList() {
        String uri = "/nonexistent-product";
        List<Product> emptyProducts = new ArrayList<>();
        
        expect(mockProductDao.findProductByURI(uri)).andReturn(emptyProducts);
        replay(mockProductDao);
        
        Product result = catalogService.findOriginalProductByURI(uri);
        
        assertNull(result);
        verify(mockProductDao);
    }

    
    public void testReadAllProductOptions() {
        List<ProductOption> expectedOptions = Arrays.asList(new ProductOptionImpl(), new ProductOptionImpl());
        
        expect(mockProductOptionDao.readAllProductOptions()).andReturn(expectedOptions);
        replay(mockProductOptionDao);
        
        List<ProductOption> result = catalogService.readAllProductOptions();
        
        assertEquals(expectedOptions, result);
        verify(mockProductOptionDao);
    }
    
    public void testSaveProductOption() {
        ProductOption option = new ProductOptionImpl();
        ProductOption savedOption = new ProductOptionImpl();
        savedOption.setId(1L);
        
        expect(mockProductOptionDao.saveProductOption(option)).andReturn(savedOption);
        replay(mockProductOptionDao);
        
        ProductOption result = catalogService.saveProductOption(option);
        
        assertEquals(savedOption, result);
        verify(mockProductOptionDao);
    }
    
    public void testFindProductOptionById() {
        Long optionId = 1L;
        ProductOption expectedOption = new ProductOptionImpl();
        expectedOption.setId(optionId);
        
        expect(mockProductOptionDao.readProductOptionById(optionId)).andReturn(expectedOption);
        replay(mockProductOptionDao);
        
        ProductOption result = catalogService.findProductOptionById(optionId);
        
        assertEquals(expectedOption, result);
        verify(mockProductOptionDao);
    }
    
    public void testFindProductOptionValueById() {
        Long valueId = 1L;
        ProductOptionValue expectedValue = new ProductOptionValueImpl();
        expectedValue.setId(valueId);
        
        expect(mockProductOptionDao.readProductOptionValueById(valueId)).andReturn(expectedValue);
        replay(mockProductOptionDao);
        
        ProductOptionValue result = catalogService.findProductOptionValueById(valueId);
        
        assertEquals(expectedValue, result);
        verify(mockProductOptionDao);
    }
    
    public void testFindAssignedProductOptionsByProductId() {
        Long productId = 1L;
        List<AssignedProductOptionDTO> expectedDTOs = new ArrayList<>();
        
        expect(mockProductOptionDao.findAssignedProductOptionsByProductId(productId)).andReturn(expectedDTOs);
        replay(mockProductOptionDao);
        
        List<AssignedProductOptionDTO> result = catalogService.findAssignedProductOptionsByProductId(productId);
        
        assertEquals(expectedDTOs, result);
        verify(mockProductOptionDao);
    }

    public void testFindAssignedProductOptionsByProduct() {
        Product product = new ProductImpl();
        List<AssignedProductOptionDTO> expectedDTOs = new ArrayList<>();
        
        expect(mockProductOptionDao.findAssignedProductOptionsByProduct(product)).andReturn(expectedDTOs);
        replay(mockProductOptionDao);
        
        List<AssignedProductOptionDTO> result = catalogService.findAssignedProductOptionsByProduct(product);
        
        assertEquals(expectedDTOs, result);
        verify(mockProductOptionDao);
    }
    
    public void testCountProductsUsingProductOptionById() {
        Long optionId = 1L;
        Long expectedCount = 5L;
        
        expect(mockProductOptionDao.countProductsUsingProductOptionById(optionId)).andReturn(expectedCount);
        replay(mockProductOptionDao);
        
        Long result = catalogService.countProductsUsingProductOptionById(optionId);
        
        assertEquals(expectedCount, result);
        verify(mockProductOptionDao);
    }
    
    public void testTranslateItemAttributeValue() {
        OrderItemAttribute itemAttribute = createMock(OrderItemAttribute.class);
        ProductOption productOption = new ProductOptionImpl();
        String expectedTranslation = "Translated Value";
        
        expect(mockProductOptionDao.translateItemAttributeValue(itemAttribute, productOption)).andReturn(expectedTranslation);
        replay(mockProductOptionDao);
        
        String result = catalogService.translateItemAttributeValue(itemAttribute, productOption);
        
        assertEquals(expectedTranslation, result);
        verify(mockProductOptionDao);
    }


    public void testFindAutomaticProductBundles() {
        List<ProductBundle> expectedBundles = new ArrayList<>();
        
        expect(mockProductDao.readAutomaticProductBundles()).andReturn(expectedBundles);
        replay(mockProductDao);
        
        List<ProductBundle> result = catalogService.findAutomaticProductBundles();
        
        assertEquals(expectedBundles, result);
        verify(mockProductDao);
    }

    public void testCreateProduct() {
        ProductType productType = createMock(ProductType.class);
        Product expectedProduct = new ProductImpl();
        
        expect(mockProductDao.create(productType)).andReturn(expectedProduct);
        replay(mockProductDao);
        
        Product result = catalogService.createProduct(productType);
        
        assertEquals(expectedProduct, result);
        verify(mockProductDao);
    }

    public void testFindAllProducts() {
        List<Product> expectedProducts = Arrays.asList(new ProductImpl(), new ProductImpl());
        
        expect(mockCategoryDao.readAllProducts()).andReturn(expectedProducts);
        replay(mockCategoryDao);
        
        List<Product> result = catalogService.findAllProducts();
        
        assertEquals(expectedProducts, result);
        verify(mockCategoryDao);
    }

    public void testFindAllProductsWithPagination() {
        int limit = 10;
        int offset = 0;
        List<Product> expectedProducts = Arrays.asList(new ProductImpl());
        
        expect(mockCategoryDao.readAllProducts(limit, offset)).andReturn(expectedProducts);
        replay(mockCategoryDao);
        
        List<Product> result = catalogService.findAllProducts(limit, offset);
        
        assertEquals(expectedProducts, result);
        verify(mockCategoryDao);
    }

    public void testFindTotalCategoryCount() {
        Long expectedCount = 50L;
        
        expect(mockCategoryDao.readTotalCategoryCount()).andReturn(expectedCount);
        replay(mockCategoryDao);
        
        Long result = catalogService.findTotalCategoryCount();
        
        assertEquals(expectedCount, result);
        verify(mockCategoryDao);
    }

    public void testFindProductsForCategory() {
        Category category = new CategoryImpl();
        category.setId(1L);
        List<Product> expectedProducts = Arrays.asList(new ProductImpl(), new ProductImpl());
        
        expect(mockProductDao.readProductsByCategory(category.getId())).andReturn(expectedProducts);
        replay(mockProductDao);
        
        List<Product> result = catalogService.findProductsForCategory(category);
        
        assertEquals(expectedProducts, result);
        verify(mockProductDao);
    }
}
