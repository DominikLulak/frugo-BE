package com.lulak.frugo.service.order;

import com.lulak.frugo.dto.order.CRUD.*;
import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.customer.Customer;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.order.Order;
import com.lulak.frugo.model.order.OrderItem;
import com.lulak.frugo.model.product.Product;
import com.lulak.frugo.model.product.WarehouseItem;
import com.lulak.frugo.repository.customer.CustomerRepository;
import com.lulak.frugo.repository.order.OrderItemRepository;
import com.lulak.frugo.repository.order.OrderRepository;
import com.lulak.frugo.repository.product.ProductRepository;
import com.lulak.frugo.repository.product.WarehouseItemRepository;
import com.lulak.frugo.repository.referenceData.StatusRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import com.lulak.frugo.service.shipment.OrderShipmentLifecycleService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class OrderCRUDService {

    private static final String ORDER_CREATED_EVENT_CODE = "ORDER_CREATED";
    private static final String ORDER_UPDATED_EVENT_CODE = "ORDER_UPDATED";
    private static final String ORDER_RELEASED_EVENT_CODE = "ORDER_RELEASED";
    private static final String ORDER_STATUS_CHANGED_EVENT_CODE = "ORDER_STATUS_CHANGED";

    private static final int GRAMS_PER_KILOGRAM = 1000;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final WarehouseItemRepository warehouseItemRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final StatusRepository statusRepository;
    private final OrderStatusHistoryService orderStatusHistoryService;
    private final OrderShipmentLifecycleService orderShipmentLifecycleService;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public OrderCRUDService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            WarehouseItemRepository warehouseItemRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            StatusRepository statusRepository,
            OrderStatusHistoryService orderStatusHistoryService, OrderShipmentLifecycleService orderShipmentLifecycleService, CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.warehouseItemRepository = warehouseItemRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.statusRepository = statusRepository;
        this.orderStatusHistoryService = orderStatusHistoryService;
        this.orderShipmentLifecycleService = orderShipmentLifecycleService;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    private <T> T trackOrderMutation(
            String eventCode,
            Integer orderId,
            String reference,
            String eventDescription,
            Map<String, Object> eventData,
            String stepName,
            String stepDescription,
            String errorCode,
            Supplier<T> operation,
            Function<T, Integer> orderIdResolver
    ){
        Employee actionEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                eventCode,
                actionEmployee,
                reference,
                eventDescription,
                eventData
        );

        try {
            if(orderId != null){
                eventLogTrackingService.addEntity(
                        eventLogId,
                        "ORDER",
                        orderId
                );
            }

            T result = eventLogTrackingService.executeStep(
                    eventLogId,
                    stepName,
                    stepDescription,
                    eventData,
                    errorCode,
                    operation
            );

            if(orderId == null){
                Integer createdOrderId = orderIdResolver.apply(result);

                if(createdOrderId != null){
                    eventLogTrackingService.addEntity(
                            eventLogId,
                            "ORDER",
                            createdOrderId
                    );
                }
            }

            eventLogTrackingService.completeEvent(eventLogId);
            return result;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private OrderItem createOrderItem(
            Order order,
            WarehouseItem warehouseItem,
            Status status,
            Integer quantity
    ){
        OrderItem item = new OrderItem();

        item.setOrder(order);
        item.setWarehouseItem(warehouseItem);
        item.setQuantity(quantity);
        item.setPickedQuantity(0);
        item.setStatus(status);

        return item;
    }

    private int getPackageQuantityKg(WarehouseItem warehouseItem){
        Integer packageQuantityGrams = warehouseItem.getQuantityPerPackage();

        if(packageQuantityGrams == null
            || packageQuantityGrams <= 0
            || packageQuantityGrams % GRAMS_PER_KILOGRAM != 0){
            throw new IllegalStateException(
                    "Package quantity must be a positive whole number of kilograms for ETI "
                    + warehouseItem.getEtiNumber()
            );
        }

        return packageQuantityGrams / GRAMS_PER_KILOGRAM;
    }

    private void allocateWarehouseItems(
            Order order,
            Product product,
            Integer requestedQuantity,
            Status itemStatus
    ){
        if(requestedQuantity == null || requestedQuantity <= 0){
            throw new IllegalStateException(
                    "Requested quantity must be greater than zero"
            );
        }

        int remainingQuantity = requestedQuantity;

        List<OrderItem> existingOrderItems =
                orderItemRepository.findAllByOrderIdAndWarehouseItemProductId(
                        order.getId(),
                        product.getId()
                );

        for(OrderItem orderItem : existingOrderItems){
            if(remainingQuantity <= 0){
                break;
            }

            WarehouseItem warehouseItem = orderItem.getWarehouseItem();
            int packageQuantityKg = getPackageQuantityKg(warehouseItem);

            int availableQuantityKg = warehouseItem.getQuantity() - warehouseItem.getAllocatedQuantity();

            int availablePackages = availableQuantityKg / packageQuantityKg;

            if(availablePackages <= 0){
                continue;
            }

            int requiredPackages = (int) Math.ceil(
                    (double) remainingQuantity/packageQuantityKg
            );

            int packageToAllocate = Math.min(requiredPackages, availablePackages);
            int allocatedQuantityKg = packageToAllocate * packageQuantityKg;

            warehouseItem.setAllocatedQuantity(
                    warehouseItem.getAllocatedQuantity() + allocatedQuantityKg
            );
            warehouseItemRepository.save(warehouseItem);

            orderItem.setQuantity(
                    orderItem.getQuantity() + allocatedQuantityKg
            );
            orderItemRepository.save(orderItem);

            remainingQuantity -= allocatedQuantityKg;
        }

        if(remainingQuantity > 0){
            allocateNewWarehouseItems(
                    order, product, remainingQuantity, itemStatus
            );
        }
    }

    private void allocateNewWarehouseItems(
            Order order,
            Product product,
            Integer requestedQuantity,
            Status itemStatus
    ) {
        List<WarehouseItem> warehouseItems =
                warehouseItemRepository.findAvailableItemsForAllocation(
                        product.getId()
                );

        int remainingQuantity = requestedQuantity;

        for (WarehouseItem warehouseItem : warehouseItems) {
            if (remainingQuantity <= 0) {
                break;
            }

            int packageQuantityKg = getPackageQuantityKg(warehouseItem);

            int availableQuantityKg = warehouseItem.getQuantity() - warehouseItem.getAllocatedQuantity();

            int availablePackages = availableQuantityKg / packageQuantityKg;

            if(availablePackages <= 0){
                continue;
            }

            int requiredPackages = (int) Math.ceil(
                    (double) remainingQuantity / packageQuantityKg
            );

            int packagesToAllocate = Math.min(
                    requiredPackages, availablePackages
            );

            int allocatedQuantityKg = packagesToAllocate * packageQuantityKg;

            warehouseItem.setAllocatedQuantity(
                    warehouseItem.getAllocatedQuantity() + allocatedQuantityKg
            );
            warehouseItemRepository.save(warehouseItem);

            OrderItem orderItem = createOrderItem(
                    order,
                    warehouseItem,
                    itemStatus,
                    allocatedQuantityKg
            );
            orderItemRepository.save(orderItem);

            remainingQuantity -= allocatedQuantityKg;
        }

        if(remainingQuantity < 0){
            throw new IllegalStateException(
                    "Insufficient stock for product "
                            + product.getProductCode()
                            + ". Missing quantity "
                            + remainingQuantity
            );
        }
    }

    private Order getEditableOrder(Integer orderId){
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found " + orderId));

        String statusCode = order.getStatus().getCode();

        if(!"ENTERED".equals(statusCode)
            && !"BLOCKED".equals(statusCode)){
            throw new RuntimeException(
                    "Order cannot be modified in status " + statusCode
            );
        }

        return order;
    }

    private Product getOrderableProduct(Integer productId){
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found " + productId));

        if(!product.isForSale()){
            throw new RuntimeException("Product is not available for sale: " + product.getProductCode());
        }

        return product;
    }

    private void decreaseAllocation(
            List<OrderItem> orderItems,
            Integer targetQuantity
    ){
        int currentQuantity = orderItems.stream()
                .mapToInt(OrderItem::getQuantity)
                .sum();

        List<OrderItem> sortedItems = orderItems.stream()
                .sorted(
                        Comparator
                                .comparing(
                                        (OrderItem item) ->
                                                item.getPickedQuantity() > 0
                                )
                                .thenComparing(
                                        item -> item.getWarehouseItem()
                                                .getExpirationDate(),
                                        Comparator.reverseOrder()
                                )
                )
                .toList();

        for(OrderItem orderItem : sortedItems){
            WarehouseItem warehouseItem = orderItem.getWarehouseItem();

            int packageQuantityKg = getPackageQuantityKg(warehouseItem);

            while(currentQuantity - packageQuantityKg >= targetQuantity
                && orderItem.getQuantity() - packageQuantityKg
                    >= orderItem.getPickedQuantity()
            ){
                if(warehouseItem.getAllocatedQuantity() < packageQuantityKg){
                    throw new IllegalStateException(
                            "Insufficient allocated quantity for ETI: "
                            + warehouseItem.getEtiNumber()
                    );
                }

                orderItem.setQuantity(
                        orderItem.getQuantity() - packageQuantityKg
                );
                warehouseItem.setAllocatedQuantity(
                        warehouseItem.getAllocatedQuantity() - packageQuantityKg
                );

                currentQuantity -= packageQuantityKg;
            }

            if(currentQuantity == targetQuantity){
                break;
            }
        }

        List<OrderItem> itemsToDelete = orderItems.stream()
                .filter(item -> item.getQuantity() == 0)
                .toList();

        orderItemRepository.deleteAll(itemsToDelete);

        orderItemRepository.saveAll(
                orderItems.stream()
                        .filter(item -> item.getQuantity() > 0)
                        .toList()
        );
        warehouseItemRepository.saveAll(
                orderItems.stream()
                        .map(OrderItem::getWarehouseItem)
                        .distinct()
                        .toList()
        );
    }

    private void validateStatusTransition(String currentStatus, String newStatus){
        boolean isAllowed = switch (currentStatus){
            case "ENTERED" ->
                newStatus.equals("RELEASED") ||
                        newStatus.equals("BLOCKED") ||
                        newStatus.equals("CANCELLED");
            case "RELEASED" ->
                newStatus.equals("BLOCKED") ||
                        newStatus.equals("CANCELLED");
            case "BLOCKED" ->
                newStatus.equals("RELEASED") ||
                        newStatus.equals("CANCELLED");
            default -> false;
        };

        if(!isAllowed){
            throw new IllegalStateException(
                    "Status transaction from " + currentStatus
                    + " to " + newStatus + " is not allowed"
            );
        }
    }

    private void updateOrderItemsStatus(
            List<OrderItem> orderItems,
            Status newStatus
    ){
        for(OrderItem item : orderItems){
            if("COMPLETED".equals(item.getStatus().getCode())){
                continue;
            }
            item.setStatus(newStatus);
        }
        orderItemRepository.saveAll(orderItems);
    }

    private void releaseOrderAllocations(List<OrderItem> orderItems){
        for(OrderItem item : orderItems){
            WarehouseItem warehouseItem = item.getWarehouseItem();

            int newAllocatedQuantity =
                    warehouseItem.getAllocatedQuantity() - item.getQuantity();
            if(newAllocatedQuantity < 0){
                throw new IllegalStateException(
                        "Allocated quantity cannot be negative fot ETI: "
                        +warehouseItem.getEtiNumber()
                );
            }

            warehouseItem.setAllocatedQuantity(newAllocatedQuantity);
        }

        warehouseItemRepository.saveAll(
                orderItems.stream()
                        .map(OrderItem::getWarehouseItem)
                        .distinct()
                        .toList()
        );
    }

    @Transactional
    public Order createOrder(OrderCreateDto dto){
        int itemCount =
                dto == null || dto.getItems() == null
                        ? 0
                        : dto.getItems().size();

        return trackOrderMutation(
                ORDER_CREATED_EVENT_CODE,
                null,
                null,
                "Create order",
                Map.of("itemCount", itemCount),
                "CREATE_ORDER",
                "Validate order, allocate stock and create order",
                "ORDER_CREATE_FAILED",
                () -> {
                    Customer customer = customerRepository.findById(dto.getCustomerId())
                            .orElseThrow(() -> new IllegalStateException("Customer not found " + dto.getCustomerId()));

                    if(dto.getItems() == null || dto.getItems().isEmpty()){
                        throw new IllegalStateException("Order must contain at least one product");
                    }

                    Set<Integer> productIds = new HashSet<>();

                    for(OrderItemCreateDto itemDto : dto.getItems()){
                        if(itemDto.getProductId() == null
                                || itemDto.getQuantity() == null
                                || itemDto.getQuantity() <= 0
                        ){
                            throw new RuntimeException("Invalid order item");
                        }

                        if(!productIds.add(itemDto.getProductId())){
                            throw new RuntimeException(
                                    "Duplicate product in order: " + itemDto.getProductId()
                            );
                        }
                    }

                    Status enteredStatus = statusRepository.findByCode("ENTERED")
                            .orElseThrow(() -> new RuntimeException("Status ENTERED not found"));

                    Order order = new Order();
                    order.setCustomer(customer);
                    order.setCreatedAt(LocalDateTime.now());
                    order.setStatus(enteredStatus);
                    order.setOrderNumber("TEMP-" + UUID.randomUUID());

                    order = orderRepository.save(order);

                    String orderNumber = String.format(
                            "ORD-%d-%05d",
                            order.getCreatedAt().getYear(),
                            order.getId()
                    );

                    order.setOrderNumber(orderNumber);

                    for (OrderItemCreateDto itemDto: dto.getItems()){
                        Product product = getOrderableProduct(itemDto.getProductId());

                        allocateNewWarehouseItems(
                                order, product, itemDto.getQuantity(), enteredStatus
                        );
                    }

                    order = orderRepository.save(order);

                    Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

                    orderStatusHistoryService.recordStatusChange(
                            order,
                            null,
                            enteredStatus,
                            actingEmployee,
                            "Vytvoreni objednavky"
                    );

                    return order;
                },
                Order::getId
        );
    }

    @Transactional
    public void addItem(
            Integer orderId,
            OrderItemCreateDto dto
    ){
        trackOrderMutation(
                ORDER_UPDATED_EVENT_CODE,
                orderId,
                String.valueOf(orderId),
                "Add product to order",
                Map.of("orderId", orderId),
                "ADD_ORDER_ITEM",
                "Validate and allocate product to order",
                "ORDER_ITEM_ADD_FAILED",
                () -> {
                    Order order = getEditableOrder(orderId);

                    if(dto.getQuantity() == null || dto.getQuantity() <= 0){
                        throw new RuntimeException("Quantity must be greater than zero");
                    }

                    Product product = getOrderableProduct(dto.getProductId());

                    boolean alreadyExists = orderItemRepository
                            .existsByOrderIdAndWarehouseItemProductId(
                                    orderId, product.getId()
                            );

                    if(alreadyExists){
                        throw new RuntimeException(
                                "Product already exists in order: "
                                        + product.getProductCode()
                        );
                    }

                    allocateWarehouseItems(
                            order, product, dto.getQuantity(), order.getStatus()
                    );

                    return null;
                },
                ignored -> orderId
        );
    }

    @Transactional
    public void updateItem(
            Integer orderId,
            Integer productId,
            OrderItemUpdateDto dto
    ) {
        trackOrderMutation(
                ORDER_UPDATED_EVENT_CODE,
                orderId,
                String.valueOf(orderId),
                "Update product quantity in order",
                Map.of(
                        "orderId", orderId,
                        "productId", productId
                ),
                "UPDATE_ORDER_ITEM",
                "Validate and update product quantity",
                "ORDER_ITEM_UPDATE_FAILED",
                () -> {
                    Order order = getEditableOrder(orderId);

                    if (dto.getQuantity() == null
                            || dto.getQuantity() <= 0) {
                        throw new IllegalArgumentException(
                                "Quantity must be greater than zero"
                        );
                    }

                    List<OrderItem> orderItems =
                            orderItemRepository
                                    .findAllByOrderIdAndWarehouseItemProductId(
                                            orderId,
                                            productId
                                    );

                    if (orderItems.isEmpty()) {
                        throw new IllegalArgumentException(
                                "Product not found in order: " + productId
                        );
                    }

                    int currentQuantity = orderItems.stream()
                            .mapToInt(OrderItem::getQuantity)
                            .sum();

                    int pickedQuantity = orderItems.stream()
                            .mapToInt(OrderItem::getPickedQuantity)
                            .sum();

                    int newQuantity = dto.getQuantity();

                    if (newQuantity < pickedQuantity) {
                        throw new IllegalStateException(
                                "Quantity cannot be lower than already "
                                        + "picked quantity"
                        );
                    }

                    if (newQuantity == currentQuantity) {
                        return null;
                    }

                    if (newQuantity > currentQuantity) {
                        Product product = orderItems.get(0)
                                .getWarehouseItem()
                                .getProduct();

                        allocateWarehouseItems(
                                order,
                                product,
                                newQuantity - currentQuantity,
                                order.getStatus()
                        );
                    } else {
                        decreaseAllocation(orderItems, newQuantity);
                    }

                    return null;
                },
                ignored -> orderId
        );
    }

    @Transactional
    public void deleteItem(Integer orderId, Integer productId){
        trackOrderMutation(
                ORDER_UPDATED_EVENT_CODE,
                orderId,
                String.valueOf(orderId),
                "Remove product from order",
                Map.of(
                        "orderId", orderId,
                        "productId", productId
                ),
                "DELETE_ORDER_ITEM",
                "Release allocated stock and remove poroduct",
                "ORDER_ITEM_DELETE_FAILED",
                () -> {
                    getEditableOrder(orderId);

                    List<OrderItem> orderItems =
                            orderItemRepository.findAllByOrderIdAndWarehouseItemProductId(
                                    orderId, productId
                            );
                    if(orderItems.isEmpty()){
                        throw new RuntimeException(
                                "Product not found in order: " + productId
                        );
                    }

                    long totalItemCount = orderItemRepository.countByOrderId(orderId);
                    if(orderItems.size() == totalItemCount){
                        throw new IllegalStateException(
                                "Cannot delete the last product from an order"
                        );
                    }

                    boolean hasPickedItems = orderItems.stream()
                            .anyMatch(item -> item.getPickedQuantity() > 0);
                    if(hasPickedItems){
                        throw new IllegalStateException(
                                "Cannot delete product with already picked quantity"
                        );
                    }

                    for(OrderItem item : orderItems){
                        WarehouseItem warehouseItem = item.getWarehouseItem();

                        int newAllocatedQuantity =
                                warehouseItem.getAllocatedQuantity() - item.getQuantity();

                        if(newAllocatedQuantity < 0){
                            throw new IllegalStateException(
                                    "Allocated quantity cannot be negative for EIT "
                                            + warehouseItem.getEtiNumber()
                            );
                        }

                        warehouseItem.setAllocatedQuantity(newAllocatedQuantity);
                        warehouseItemRepository.save(warehouseItem);
                    }
                    orderItemRepository.deleteAll(orderItems);
                    return null;
                },
                ignored -> orderId
        );
    }

    @Transactional
    public void updateOrder(
            Integer orderId,
            OrderUpdateDto dto
    ) {
        trackOrderMutation(
                ORDER_UPDATED_EVENT_CODE,
                orderId,
                String.valueOf(orderId),
                "Change customer on order",
                Map.of("orderId", orderId),
                "UPDATE_ORDER_CUSTOMER",
                "Validate and update order customer",
                "ORDER_CUSTOMER_UPDATE_FAILED",
                () -> {
                    Order order = getEditableOrder(orderId);

                    if (dto.getCustomerId() == null) {
                        throw new IllegalArgumentException(
                                "Customer ID cannot be null"
                        );
                    }

                    Customer customer = customerRepository
                            .findById(dto.getCustomerId())
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Customer not found "
                                            + dto.getCustomerId()
                            ));

                    if (order.getCustomer().getId().equals(customer.getId())) {
                        return null;
                    }

                    order.setCustomer(customer);
                    orderRepository.save(order);
                    return null;
                },
                ignored -> orderId
        );
    }

    @Transactional
    public void changeStatus(Integer orderId, OrderStatusChangeDto dto){
        String requestedStatus =
                dto == null ? null : dto.getStatusCode();

        String eventCode = "RELEASED".equals(requestedStatus)
                ? ORDER_RELEASED_EVENT_CODE
                : ORDER_STATUS_CHANGED_EVENT_CODE;

        trackOrderMutation(
                eventCode,
                orderId,
                String.valueOf(orderId),
                "Change order status",
                Map.of("orderId", orderId),
                "CHANGE_ORDER_STATUS",
                "Validate and apply order status change",
                "ORDER_STATUS_CHANGE_FAILED",
                () -> {
                    Order order = orderRepository.findById(orderId)
                            .orElseThrow(() -> new RuntimeException(
                                    "Order not found " + orderId
                            ));

                    Status oldStatus = order.getStatus();

                    Status newStatus = statusRepository.findByCode(dto.getStatusCode())
                            .orElseThrow(() -> new RuntimeException(
                                    "Status not found " + dto.getStatusCode()
                            ));

                    validateStatusTransition(
                            oldStatus.getCode(), newStatus.getCode()
                    );

                    List<OrderItem> orderItems =
                            orderItemRepository.findAllByOrderId(orderId);

                    if("CANCELLED".equals(newStatus.getCode())){
                        boolean hasFinishedItems = orderItems.stream()
                                .anyMatch(item -> "FINISHED".equals(item.getStatus().getCode()));

                        boolean hasPickedItems = orderItems.stream()
                                .anyMatch(item -> item.getPickedQuantity() > 0);
                        if(hasFinishedItems || hasPickedItems){
                            throw new IllegalStateException(
                                    "Cannot cancel an order with picked or finished items"
                            );
                        }

                        releaseOrderAllocations(orderItems);
                    }
                    updateOrderItemsStatus(orderItems, newStatus);

                    order.setStatus(newStatus);
                    orderRepository.save(order);

                    if("RELEASED".equals(newStatus.getCode())){
                        orderShipmentLifecycleService.createForReleasedOrder(order.getId());
                    }

                    Employee employee = currentEmployeeService.getCurrentEmployee();

                    orderStatusHistoryService.recordStatusChange(
                            order, oldStatus, newStatus, employee, dto.getNote()
                    );

                    return null;
                },
                ignored -> orderId
        );
    }
}
