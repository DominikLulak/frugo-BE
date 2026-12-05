package com.lulak.frugo.service.purchaseOrders;

import com.lulak.frugo.dto.purchaseOrders.create.PurchaseOrderCreateDto;
import com.lulak.frugo.dto.purchaseOrders.create.PurchaseOrderItemCreateDto;
import com.lulak.frugo.dto.purchaseOrders.list.AdminPurchaseOrderDetailDto;
import com.lulak.frugo.dto.purchaseOrders.list.AdminPurchaseOrderItemDto;
import com.lulak.frugo.dto.purchaseOrders.list.AdminPurchaseOrderListDto;
import com.lulak.frugo.dto.purchaseOrders.update.PurchaseOrderItemUpdateDto;
import com.lulak.frugo.dto.purchaseOrders.update.PurchaseOrderUpdateDto;
import com.lulak.frugo.model.Country;
import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.product.Product;
import com.lulak.frugo.model.purchaseOrders.PurchaseOrder;
import com.lulak.frugo.model.purchaseOrders.PurchaseOrderItem;
import com.lulak.frugo.model.purchaseOrders.Supplier;
import com.lulak.frugo.repository.product.ProductRepository;
import com.lulak.frugo.repository.purchaseOrders.PurchaseOrderItemRepository;
import com.lulak.frugo.repository.purchaseOrders.PurchaseOrderRepository;
import com.lulak.frugo.repository.purchaseOrders.SupplierRepository;
import com.lulak.frugo.repository.referenceData.CountryRepository;
import com.lulak.frugo.repository.referenceData.StatusRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AdminPurchaseOrderService {

    private static final String CREATED_EVENT = "PURCHASE_ORDER_CREATED";
    private static final String UPDATED_EVENT = "PURCHASE_ORDER_UPDATED";
    private static final String STATUS_CHANGED_EVENT = "PURCHASE_ORDER_STATUS_CHANGED";

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;

    private final SupplierRepository supplierRepository;
    private final StatusRepository statusRepository;
    private final ProductRepository productRepository;
    private final CountryRepository countryRepository;

    private final PurchaseOrderStatusHistoryService statusHistoryService;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    private <T> T trackPurchaseOrderMutation(
            String eventCode,
            Integer purchaseOrderId,
            Integer itemId,
            String reference,
            String eventDescription,
            Map<String, Object> eventData,
            String stepName,
            String stepDescription,
            String errorCode,
            java.util.function.Supplier<T> operation,
            java.util.function.Function<T, Integer> createdOrderIdResolver
    ){
        Long eventId = eventLogTrackingService.startEvent(
                eventCode,
                currentEmployeeService.getCurrentEmployee(),
                reference,
                eventDescription,
                eventData
        );

        try {
            if(purchaseOrderId != null){
                eventLogTrackingService.addEntity(eventId, "PURCHASE_ORDER", purchaseOrderId);
            }
            if(itemId != null){
                eventLogTrackingService.addEntity(eventId, "PURCHASE_ORDER_ITEM", itemId);
            }

            T result = eventLogTrackingService.executeStep(
                    eventId,
                    stepName,
                    stepDescription,
                    eventData,
                    errorCode,
                    operation
            );

            if(purchaseOrderId == null && createdOrderIdResolver != null){
                Integer createdId = createdOrderIdResolver.apply(result);
                if(createdId != null){
                    eventLogTrackingService.addEntity(eventId, "PURCHASE_ORDER", createdId);
                }
            }

            eventLogTrackingService.completeEvent(eventId);
            return result;
        } catch (RuntimeException exception) {
            eventLogTrackingService.failEvent(eventId);
            throw exception;
        }
    }

    private PurchaseOrder getEditablePurchaseOrder(Integer purchaseOrderId){
        PurchaseOrder purchaseOrder = purchaseOrderRepository
                .findPurchaseOrderById(purchaseOrderId);

        if(purchaseOrder == null){
            throw new RuntimeException("Purchase order not found " + purchaseOrderId);
        }

        String statusCode = purchaseOrder.getStatus().getCode();

        if(!"ENTERED".equals(statusCode) &&
            !"BLOCKED".equals(statusCode)){
            throw new RuntimeException("Purchase order cannot be modified in status " + statusCode);
        }
        return purchaseOrder;
    }

    private PurchaseOrderItem createPurchaseOrderItem(
            PurchaseOrder purchaseOrder,
            Product product,
            Country country,
            Status status,
            Integer quantity
    ){
        PurchaseOrderItem item = new PurchaseOrderItem();

        item.setPurchaseOrder(purchaseOrder);
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setReceivedQuantity(0);
        item.setCountry(country);
        item.setStatus(status);

        return item;
    }

    private void validateStatusTransition(
            String currentStatus,
            String newStatus
    ){
        boolean isAllowed = switch (currentStatus){
            case "ENTERED" ->
                newStatus.equals("BLOCKED")
                        || newStatus.equals("CANCELLED");
            case "RELEASED" ->
                newStatus.equals("BLOCKED");
            case "BLOCKED" ->
                newStatus.equals("ENTERED")
                        || newStatus.equals("RELEASED")
                        || newStatus.equals("CANCELLED");
            default -> false;
        };

        if(!isAllowed){
            throw new IllegalStateException(
                    "Status transition from " + currentStatus
                    + " to " + newStatus + " is not allowed"
            );
        }
    }

    private void updatePurchaseOrderItemsStatus(
            List<PurchaseOrderItem> items,
            Status newStatus
    ){
        for(PurchaseOrderItem item : items){
            String currentStatus = item.getStatus().getCode();

            if("COMPLETED".equals(currentStatus)){
                continue;
            }

            item.setStatus(newStatus);
        }
        purchaseOrderItemRepository.saveAll(items);
    }

    public AdminPurchaseOrderService(
            PurchaseOrderRepository purchaseOrderRepository,
            PurchaseOrderItemRepository purchaseOrderItemRepository,
            SupplierRepository supplierRepository,
            StatusRepository statusRepository,
            ProductRepository productRepository,
            CountryRepository countryRepository,
            PurchaseOrderStatusHistoryService statusHistoryService,
            CurrentEmployeeService currentEmployeeService,
            EventLogTrackingService eventLogTrackingService
    ){
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderItemRepository = purchaseOrderItemRepository;
        this.supplierRepository = supplierRepository;
        this.statusRepository = statusRepository;
        this.productRepository = productRepository;
        this.countryRepository = countryRepository;
        this.statusHistoryService = statusHistoryService;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    public List<AdminPurchaseOrderListDto> getFilteredPurchaseOrders(
            String orderNumber,
            String supplierName,
            String employeeName,
            String statusCode
    ){
        return purchaseOrderRepository.getFilteredPurchaseOrders(
                orderNumber,
                supplierName,
                employeeName,
                statusCode
        );
    }

    public AdminPurchaseOrderDetailDto getPurchaseOrderDetail(
            Integer id
    ){
        PurchaseOrder purchaseOrder = purchaseOrderRepository.findPurchaseOrderById(id);

        if(purchaseOrder == null){
            throw new RuntimeException("Purchase order not found! " + id);
        }

        List<AdminPurchaseOrderItemDto> items =
                purchaseOrderItemRepository.getPurchaseOrderItems(id);

        return new AdminPurchaseOrderDetailDto(
                purchaseOrder.getId(),
                purchaseOrder.getPurchaseOrderNumber(),
                purchaseOrder.getSupplier().getId(),
                purchaseOrder.getSupplier().getName(),
                purchaseOrder.getSupplier().getInternalCode(),
                purchaseOrder.getCreatedAt(),
                purchaseOrder.getEmployee().getFirstName() + " " + purchaseOrder.getEmployee().getLastName(),
                purchaseOrder.getStatus().getCode(),
                items
        );
    }

    @Transactional
    public PurchaseOrder createPurchaseOrder(
            PurchaseOrderCreateDto dto
    ){
        return trackPurchaseOrderMutation(
                CREATED_EVENT, null, null, null,
                "Purchase order created",
                Map.of("supplierId", String.valueOf(dto == null ? null : dto.getSupplierId()),
                        "itemsCount", dto == null || dto.getItems() == null ? 0 : dto.getItems().size()),
                "CREATE_PURCHASE_ORDER", "Create purchase order and its items",
                "PURCHASE_ORDER_CREATION_FAILED",
                () -> createPurchaseOrderInternal(dto),
                PurchaseOrder::getId
        );
    }

    private PurchaseOrder createPurchaseOrderInternal(
            PurchaseOrderCreateDto dto
    ){
        // Find supplier
        Supplier supplier = supplierRepository.findById(dto.getSupplierId())
                .orElseThrow(() ->
                            new RuntimeException("Supplier not found: " + dto.getSupplierId()
                            )
                );

        //Supplier must be active
        if(!supplier.isActive()){
            throw new RuntimeException("Supplier not active!");
        }

        Employee employee = currentEmployeeService.getCurrentEmployee();

        //Find initial status
        Status orderStatus = statusRepository.findByCode("ENTERED")
                .orElseThrow(() ->
                        new RuntimeException("Purchase order status ENTERED not found")
                );

        //Create purchase order
        PurchaseOrder purchaseOrder = new PurchaseOrder();

        purchaseOrder.setSupplier(supplier);
        purchaseOrder.setEmployee(employee);
        purchaseOrder.setCreatedAt(LocalDateTime.now());
        purchaseOrder.setStatus(orderStatus);

        //Temp purchaseOrderNumber
        purchaseOrder.setPurchaseOrderNumber(
                "TEMP-" + UUID.randomUUID()
        );

        //First save
        purchaseOrder = purchaseOrderRepository.save(purchaseOrder);

        //Generate purchase order number
        int year = purchaseOrder.getCreatedAt().getYear();

        String purchaseOrderNumber = String.format(
                "PO-%d-%05d",
                year,
                purchaseOrder.getId()
        );

        purchaseOrder.setPurchaseOrderNumber(purchaseOrderNumber);

        //Save purchase order number
        purchaseOrderRepository.save(purchaseOrder);

        //Create purchase order items
        for(PurchaseOrderItemCreateDto itemDto : dto.getItems()){
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + itemDto.getProductId()));

            Country country = countryRepository.findById(itemDto.getCountryId())
                    .orElseThrow(() -> new RuntimeException("Country not found: " + itemDto.getCountryId()));

            Status itemStatus = statusRepository.findByCode("ENTERED")
                    .orElseThrow(() -> new RuntimeException("Purchase order item status ENTERED not found!"));

            PurchaseOrderItem item = createPurchaseOrderItem(
                    purchaseOrder,
                    product,
                    country,
                    itemStatus,
                    itemDto.getQuantity()
            );
            purchaseOrderItemRepository.save(item);
        }

        statusHistoryService.recordStatusChange(
                purchaseOrder,
                null,
                orderStatus,
                employee,
                "Vytvoření objednávky"
        );

        return purchaseOrder;
    }

    @Transactional
    public void updatePurchaseOrderItem(
            Integer purchaseOrderId,
            Integer itemId,
            PurchaseOrderItemUpdateDto dto
    ){
        trackPurchaseOrderMutation(
                UPDATED_EVENT, purchaseOrderId, itemId, String.valueOf(purchaseOrderId),
                "Purchase order item updated",
                Map.of("purchaseOrderId", purchaseOrderId, "purchaseOrderItemId", itemId),
                "UPDATE_PURCHASE_ORDER_ITEM", "Update purchase order item quantity and country",
                "PURCHASE_ORDER_ITEM_UPDATE_FAILED",
                () -> { updatePurchaseOrderItemInternal(purchaseOrderId, itemId, dto); return null; }, null
        );
    }

    private void updatePurchaseOrderItemInternal(Integer purchaseOrderId, Integer itemId, PurchaseOrderItemUpdateDto dto){
        PurchaseOrder purchaseOrder = getEditablePurchaseOrder(purchaseOrderId);

        PurchaseOrderItem item = purchaseOrderItemRepository
                .findByIdAndPurchaseOrderId(itemId, purchaseOrderId)
                .orElseThrow(() -> new RuntimeException("Purchase order item not found " + itemId));

        if(dto.getQuantity() == null || dto.getQuantity() <= 0){
            throw new IllegalStateException(
                    "Quantity must be greater than zero"
            );
        }

        Country country = countryRepository
                .findById(dto.getCountryId())
                .orElseThrow(() -> new RuntimeException("Country not found " + dto.getCountryId()));

        if(dto.getQuantity() < item.getReceivedQuantity()){
            throw new RuntimeException("Quantity cannot be lower than received quantity!");
        }

        item.setQuantity(dto.getQuantity());
        item.setCountry(country);

        purchaseOrderItemRepository.save(item);
    }

    @Transactional
    public void addPurchaseOrderItem(
            Integer purchaseOrderId,
            PurchaseOrderItemCreateDto dto
    ){
        trackPurchaseOrderMutation(
                UPDATED_EVENT, purchaseOrderId, null, String.valueOf(purchaseOrderId),
                "Purchase order item added",
                Map.of("purchaseOrderId", purchaseOrderId,
                        "productId", String.valueOf(dto == null ? null : dto.getProductId()),
                        "quantity", String.valueOf(dto == null ? null : dto.getQuantity())),
                "ADD_PURCHASE_ORDER_ITEM", "Add item to purchase order",
                "PURCHASE_ORDER_ITEM_ADD_FAILED",
                () -> { addPurchaseOrderItemInternal(purchaseOrderId, dto); return null; }, null
        );
    }

    private void addPurchaseOrderItemInternal(Integer purchaseOrderId, PurchaseOrderItemCreateDto dto){
        PurchaseOrder purchaseOrder = getEditablePurchaseOrder(purchaseOrderId);

        Product product = productRepository
                .findById(dto.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found " + dto.getProductId()));

        Country country = countryRepository
                .findById(dto.getCountryId())
                .orElseThrow(() -> new RuntimeException("Country not found " + dto.getCountryId()));

        if(dto.getQuantity() == null || dto.getQuantity() <= 0){
            throw new IllegalStateException(
                    "Quantity must be greater than zero"
            );
        }

        Status status = statusRepository
                .findByCode("ENTERED")
                .orElseThrow(() -> new RuntimeException("Status ENTERED not found"));

        PurchaseOrderItem item = createPurchaseOrderItem(
                purchaseOrder,
                product,
                country,
                status,
                dto.getQuantity()
        );

        purchaseOrderItemRepository.save(item);
    }

    @Transactional
    public void deletePurchaseOrderItem(
            Integer purchaseOrderId,
            Integer itemId
    ){
        trackPurchaseOrderMutation(
                UPDATED_EVENT, purchaseOrderId, itemId, String.valueOf(purchaseOrderId),
                "Purchase order item deleted",
                Map.of("purchaseOrderId", purchaseOrderId, "purchaseOrderItemId", itemId),
                "DELETE_PURCHASE_ORDER_ITEM", "Delete item from purchase order",
                "PURCHASE_ORDER_ITEM_DELETE_FAILED",
                () -> { deletePurchaseOrderItemInternal(purchaseOrderId, itemId); return null; }, null
        );
    }

    private void deletePurchaseOrderItemInternal(Integer purchaseOrderId, Integer itemId){
        PurchaseOrder purchaseOrder = getEditablePurchaseOrder(purchaseOrderId);

        PurchaseOrderItem item = purchaseOrderItemRepository
                .findByIdAndPurchaseOrderId(itemId, purchaseOrderId)
                .orElseThrow(() -> new RuntimeException("Purchase order item not found " + itemId));

        if(item.getReceivedQuantity() > 0){
            throw new RuntimeException("Purchase order item cannot be deleted because some quantity has already been received");
        }

        purchaseOrderItemRepository.delete(item);
    }

    @Transactional
    public void deletePurchaseOrder(Integer purchaseOrderId){
        trackPurchaseOrderMutation(
                UPDATED_EVENT, purchaseOrderId, null, String.valueOf(purchaseOrderId),
                "Purchase order deleted",
                Map.of("purchaseOrderId", purchaseOrderId, "operation", "DELETE"),
                "DELETE_PURCHASE_ORDER", "Delete purchase order and its items",
                "PURCHASE_ORDER_DELETE_FAILED",
                () -> { deletePurchaseOrderInternal(purchaseOrderId); return null; }, null
        );
    }

    private void deletePurchaseOrderInternal(Integer purchaseOrderId){
        PurchaseOrder purchaseOrder =
                purchaseOrderRepository.findPurchaseOrderById(purchaseOrderId);

        if(purchaseOrder == null){
            throw new RuntimeException("Purchase order not found " + purchaseOrderId);
        }

        String statusCode = purchaseOrder.getStatus().getCode();

        if(!"ENTERED".equals(statusCode) && !"BLOCKED".equals(statusCode)){
            throw new RuntimeException("Purchase order cannot be deleted in status " + statusCode);
        }

        boolean hasReceivedQuantity =
                purchaseOrderItemRepository
                        .existsByPurchaseOrderIdAndReceivedQuantityGreaterThan(
                                purchaseOrderId,
                                0
                        );
        if(hasReceivedQuantity){
            throw new RuntimeException(
                    "Purchase order cannot be deleted because some quantity has already been received!"
            );
        }

        purchaseOrderItemRepository.deleteByPurchaseOrderId(purchaseOrderId);
        purchaseOrderRepository.delete(purchaseOrder);
    }

    @Transactional
    public void updatePurchaseOrder(
            Integer purchaseOrderId,
            PurchaseOrderUpdateDto dto
    ){
        trackPurchaseOrderMutation(
                UPDATED_EVENT, purchaseOrderId, null, String.valueOf(purchaseOrderId),
                "Purchase order supplier updated",
                Map.of("purchaseOrderId", purchaseOrderId,
                        "supplierId", String.valueOf(dto == null ? null : dto.getSupplierId())),
                "UPDATE_PURCHASE_ORDER", "Update purchase order details",
                "PURCHASE_ORDER_UPDATE_FAILED",
                () -> { updatePurchaseOrderInternal(purchaseOrderId, dto); return null; }, null
        );
    }

    private void updatePurchaseOrderInternal(Integer purchaseOrderId, PurchaseOrderUpdateDto dto){
        PurchaseOrder purchaseOrder =
                getEditablePurchaseOrder(purchaseOrderId);

        boolean hasReceivedItems = purchaseOrderItemRepository
                .existsByPurchaseOrderIdAndReceivedQuantityGreaterThan(purchaseOrderId, 0);

        if(hasReceivedItems){
            throw new RuntimeException("Purchase order cannot be modified because some quantity has already been received!");
        }

        Supplier supplier = supplierRepository
                .findById(dto.getSupplierId())
                .orElseThrow(() -> new RuntimeException("Supplier not found " + dto.getSupplierId()));

        if(!supplier.isActive()){
            throw new RuntimeException("Supplier is not active!");
        }

        purchaseOrder.setSupplier(supplier);
        purchaseOrderRepository.save(purchaseOrder);
    }

    @Transactional
    public void changePurchasedOrderStatus(
            Integer purchaseOrderId,
            String newStatusCode,
            String note
    ){
        trackPurchaseOrderMutation(
                STATUS_CHANGED_EVENT, purchaseOrderId, null, String.valueOf(purchaseOrderId),
                "Purchase order status changed",
                Map.of("purchaseOrderId", purchaseOrderId,
                        "newStatusCode", String.valueOf(newStatusCode),
                        "note", String.valueOf(note)),
                "CHANGE_PURCHASE_ORDER_STATUS", "Change purchase order status",
                "PURCHASE_ORDER_STATUS_CHANGE_FAILED",
                () -> { changePurchasedOrderStatusInternal(purchaseOrderId, newStatusCode, note); return null; }, null
        );
    }

    private void changePurchasedOrderStatusInternal(Integer purchaseOrderId, String newStatusCode, String note){
        PurchaseOrder purchaseOrder = purchaseOrderRepository
                .findByIdForUpdate(purchaseOrderId)
                .orElseThrow(() -> new RuntimeException(
                        "Purchase order not found " + purchaseOrderId
                ));

        if(note == null || note.isBlank()){
            throw new RuntimeException("A note is required when changing the purchase order status!");
        }

        Status oldStatus = purchaseOrder.getStatus();

        Status newStatus = statusRepository.findByCode(newStatusCode)
                .orElseThrow(() -> new RuntimeException(
                        "Status not found " + newStatusCode
                ));

        validateStatusTransition(
                oldStatus.getCode(),
                newStatus.getCode()
        );

        List<PurchaseOrderItem> items =
                purchaseOrderItemRepository.findAllByPurchaseOrderIdForUpdate(
                        purchaseOrderId
                );

        updatePurchaseOrderItemsStatus(items, newStatus);

        purchaseOrder.setStatus(newStatus);
        purchaseOrderRepository.save(purchaseOrder);

        statusHistoryService.recordStatusChange(
                purchaseOrder,
                oldStatus,
                newStatus,
                currentEmployeeService.getCurrentEmployee(),
                note.trim()
        );
    }
}
