package com.lulak.frugo.service.product.CRUD;

import com.lulak.frugo.dto.product.CRUD.ProductCreateDto;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.product.Category;
import com.lulak.frugo.model.product.Product;
import com.lulak.frugo.model.product.ProductType;
import com.lulak.frugo.repository.product.CategoryRepository;
import com.lulak.frugo.repository.product.ProductRepository;
import com.lulak.frugo.repository.product.ProductTypeRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ProductCrudService {

    private static final String CREATE_EVENT_CODE = "PRODUCT_CREATED";
    private static final String UPDATE_EVENT_CODE = "PRODUCT_UPDATED";
    private static final String PRODUCT_STATUS_CHANGED = "PRODUCT_STATUS_CHANGED";

    private final ProductRepository productRepository;
    private final ProductTypeRepository productTypeRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public ProductCrudService(
            ProductRepository productRepository,
            ProductTypeRepository productTypeRepository,
            CategoryRepository categoryRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.productRepository = productRepository;
        this.productTypeRepository = productTypeRepository;
        this.categoryRepository = categoryRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }


    @Transactional
    public Product createProduct(ProductCreateDto dto){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_EVENT_CODE,
                actingEmployee,
                null,
                "Create product",
                Map.of(
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_PRODUCT",
                    "Validate product data",
                    Map.of(
                            "name", dto.getName()
                    ),
                    "PRODUCT_VALIDATION_FAILED",
                    () -> {
                        String productCode = dto.getProductCode().trim();

                        if(productRepository.existsByProductCode(productCode)){
                            throw new RuntimeException("Product code already exists " + productCode);
                        }
                    }
            );

            Product product = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_PRODUCT",
                    "Create product",
                    Map.of(
                            "name", dto.getName()
                    ),
                    "PRODUCT_CREATE_FAILED",
                    () -> {
                        Category category = categoryRepository.findById(dto.getCategoryId())
                                .orElseThrow(() -> new RuntimeException("Category not found " + dto.getCategoryId()));

                        String productCode = dto.getProductCode().trim();

                        ProductType productType = findOrCreateProductType(
                                category,
                                dto.getProductTypeName()
                        );

                        Product newProduct = new Product();
                        newProduct.setForSale(false);
                        applyProductData(newProduct, dto, productType, productCode);

                        newProduct = productRepository.save(newProduct);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PRODUCT",
                                newProduct.getId()
                        );

                        return newProduct;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return product;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Product updateProduct(
            Integer productId,
            ProductCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_EVENT_CODE,
                actingEmployee,
                String.valueOf(productId),
                "Update product",
                Map.of(
                        "productId", productId,
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_PRODUCT",
                    "Validate product data",
                    Map.of(
                            "productId", productId,
                            "name", dto.getName()
                    ),
                    "PRODUCT_VALIDATION_FAILED",
                    () -> {
                        String productCode = dto.getProductCode().trim();

                        if(productRepository.existsByProductCodeAndIdNot(productCode, productId)){
                            throw new RuntimeException("Product code already exists: " + productCode);
                        }
                    }
            );

            Product product = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_PRODUCT",
                    "Update product",
                    Map.of(
                            "productId", productId,
                            "name", dto.getName()
                    ),
                    "PRODUCT_UPDATE_FAILED",
                    () -> {
                        Product existingProduct = productRepository.findById(productId)
                                .orElseThrow(() -> new RuntimeException("Product not found " + productId));

                        Category category = categoryRepository.findById(dto.getCategoryId())
                                .orElseThrow(() -> new RuntimeException("Category not found " + dto.getCategoryId()));

                        String productCode = dto.getProductCode().trim();

                        ProductType productType = findOrCreateProductType(
                                category,
                                dto.getProductTypeName()
                        );

                        applyProductData(existingProduct, dto, productType, productCode);

                        existingProduct = productRepository.save(existingProduct);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PRODUCT",
                                existingProduct.getId()
                        );

                        return existingProduct;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return product;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Product setProductForSale(
            Integer productId,
            boolean forSale
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                PRODUCT_STATUS_CHANGED,
                actingEmployee,
                String.valueOf(productId),
                forSale ? "Set product for sale" : "Set product not for sale",
                Map.of(
                        "productId", productId,
                        "forSale", forSale
                )
        );

        try {
            Product product = eventLogTrackingService.executeStep(
                    eventLogId,
                    "SET_PRODUCT_FOR_SALE",
                    forSale ? "Set product for sale" : "Set product not for sale",
                    Map.of(
                            "productId", productId,
                            "forSale", forSale
                    ),
                    "PRODUCT_STATUS_CHANGE_FAILED",
                    () -> {
                        Product targetProduct = productRepository.findById(productId)
                                .orElseThrow(() -> new RuntimeException("Product not found " + productId));

                        targetProduct.setForSale(forSale);

                        targetProduct = productRepository.save(targetProduct);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PRODUCT",
                                targetProduct.getId()
                        );
                        return targetProduct;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return product;
        } catch (Exception e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private ProductType findOrCreateProductType(
            Category category,
            String productTypeName
    ){
        String normalizedName = productTypeName.trim();

        return productTypeRepository
                .findByCategory_IdAndNameIgnoreCase(
                        category.getId(),
                        normalizedName
                )
                .orElseGet(() -> {
                    ProductType newProductType = new ProductType();

                    newProductType.setCategory(category);
                    newProductType.setName(normalizedName);

                    return productTypeRepository.save(newProductType);
                });
    }

    private void applyProductData(
            Product product,
            ProductCreateDto dto,
            ProductType productType,
            String productCode
    ){
        product.setProductType(productType);
        product.setProductCode(productCode);
        product.setName(dto.getName().trim());
        product.setPricePerUnit(dto.getPricePerUnit());
        product.setShelfLifeDays(dto.getShelfLifeDays());
        product.setReorderPoint(dto.getReorderPoint());
        product.setMinimumStock(dto.getMinimumStock());
    }
}
