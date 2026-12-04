package com.lulak.frugo.service.order.picking;

import com.lulak.frugo.dto.order.picking.*;
import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.order.Order;
import com.lulak.frugo.model.order.OrderItem;
import com.lulak.frugo.model.pallet.Pallet;
import com.lulak.frugo.model.pallet.PalletWarehouseItem;
import com.lulak.frugo.model.pallet.PalletWarehouseItemId;
import com.lulak.frugo.model.product.WarehouseItem;
import com.lulak.frugo.model.shipment.Shipment;
import com.lulak.frugo.model.warehouse.Location;
import com.lulak.frugo.repository.order.OrderItemRepository;
import com.lulak.frugo.repository.order.OrderRepository;
import com.lulak.frugo.repository.pallet.PalletRepository;
import com.lulak.frugo.repository.pallet.PalletWarehouseItemRepository;
import com.lulak.frugo.repository.product.WarehouseItemRepository;
import com.lulak.frugo.repository.referenceData.StatusRepository;
import com.lulak.frugo.repository.warehouse.LocationRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import com.lulak.frugo.service.event.StockMovementRecordingService;
import com.lulak.frugo.service.label.EtiNumberService;
import com.lulak.frugo.service.order.OrderStatusHistoryService;
import com.lulak.frugo.service.shipment.OrderShipmentLifecycleService;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class OrderPickingService {

    private static final String RELEASED = "RELEASED";
    private static final String FINISHED = "FINISHED";
    private static final long PICKING_CLAIM_MINUTES = 2;

    private static final String PICKING_LOCATION_CODE = "VYSKL";
    private static final String PICKING_SECTOR_CODE = "SPEC";
    private static final String PICKING_WAREHOUSE_CODE = "MAIN";

    private static final String ORDER_ITEM_PICKED_EVENT_CODE = "ORDER_ITEM_PICKED";
    private static final String PICKING_PALLET_CREATED_EVENT_CODE = "PICKING_PALLET_CREATED";
    private static final String PICKING_PALLET_CLOSED_EVENT_CODE = "PICKING_PALLET_CLOSED";
    private static final String ORDER_PICKING_COMPLETED_EVENT_CODE = "ORDER_PICKING_COMPLETED";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PalletRepository palletRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;
    private final WarehouseItemRepository warehouseItemRepository;
    private final EtiNumberService etiNumberService;
    private final StockMovementRecordingService stockMovementRecordingService;
    private final PalletWarehouseItemRepository palletWarehouseItemRepository;
    private final OrderShipmentLifecycleService orderShipmentLifecycleService;
    private final StatusRepository statusRepository;
    private final OrderStatusHistoryService orderStatusHistoryService;
    private final LocationRepository locationRepository;

    public OrderPickingService(OrderRepository orderRepository, OrderItemRepository orderItemRepository, PalletRepository palletRepository, CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService, WarehouseItemRepository warehouseItemRepository, EtiNumberService etiNumberService, StockMovementRecordingService stockMovementRecordingService, PalletWarehouseItemRepository palletWarehouseItemRepository, OrderShipmentLifecycleService orderShipmentLifecycleService, StatusRepository statusRepository, OrderStatusHistoryService orderStatusHistoryService, LocationRepository locationRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.palletRepository = palletRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
        this.warehouseItemRepository = warehouseItemRepository;
        this.etiNumberService = etiNumberService;
        this.stockMovementRecordingService = stockMovementRecordingService;
        this.palletWarehouseItemRepository = palletWarehouseItemRepository;
        this.orderShipmentLifecycleService = orderShipmentLifecycleService;
        this.statusRepository = statusRepository;
        this.orderStatusHistoryService = orderStatusHistoryService;
        this.locationRepository = locationRepository;
    }


    @Transactional
    public List<PickingOrderListDto> getReleasedOrder(){
        Integer employeeId = currentEmployeeService.getCurrentEmployeeId();
        LocalDateTime now = LocalDateTime.now();
        return orderRepository
                .findAvailableForPicking(RELEASED, employeeId, now)
                .stream()
                .map(order -> {
                    List<OrderItem> items = orderItemRepository.findAllByOrderId(order.getId());

                    List<OrderItem> pendingItems = items.stream()
                            .filter(item ->
                                    item.getPickedQuantity() < item.getQuantity())
                            .toList();

                    int remainingQuantity = pendingItems.stream()
                            .mapToInt(item ->
                                    item.getQuantity() - item.getPickedQuantity())
                            .sum();

                    return new PickingOrderListDto(
                            order.getId(),
                            order.getOrderNumber(),
                            order.getCustomer().getName(),
                            order.getCreatedAt(),
                            pendingItems.size(),
                            remainingQuantity
                    );
                })
                .toList();
    }

    @Transactional
    public void claimOrder(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found " + orderId));
        requireReleasedOrder(order);

        Employee employee = currentEmployeeService.getCurrentEmployee();
        LocalDateTime now = LocalDateTime.now();
        Employee currentOwner = order.getPickingEmployee();
        LocalDateTime currentExpiry = order.getPickingLockExpiresAt();

        boolean heldByOtherEmployee = currentOwner != null
                && currentExpiry != null
                && currentExpiry.isAfter(now)
                && !currentOwner.getId().equals(employee.getId());

        if (heldByOtherEmployee) {
            throw orderClaimConflict();
        }

        order.setPickingEmployee(employee);
        order.setPickingLockExpiresAt(now.plusMinutes(PICKING_CLAIM_MINUTES));
        orderRepository.save(order);
    }

    @Transactional
    public void renewOrderClaim(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found " + orderId));
        requireReleasedOrder(order);

        Employee employee = currentEmployeeService.getCurrentEmployee();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime currentExpiry = order.getPickingLockExpiresAt();

        if (order.getPickingEmployee() == null
                || !order.getPickingEmployee().getId().equals(employee.getId())
                || currentExpiry == null
                || !currentExpiry.isAfter(now)) {
            throw orderClaimConflict();
        }

        order.setPickingLockExpiresAt(now.plusMinutes(PICKING_CLAIM_MINUTES));
        orderRepository.save(order);
    }

    @Transactional
    public void releaseOrderClaim(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId).orElse(null);
        if (order == null) {
            return;
        }

        Integer employeeId = currentEmployeeService.getCurrentEmployeeId();
        if (order.getPickingEmployee() != null
                && order.getPickingEmployee().getId().equals(employeeId)) {
            clearOrderClaim(order);
            orderRepository.save(order);
        }
    }

    @Transactional
    public OrderPickingDetailDto getPickingDetail(Integer orderId){
        Order order = getReleasedOrder(orderId);
        Shipment shipment = getShipmentForOrder(orderId);

        List<PickingTaskDto> tasks = orderItemRepository.findAllPickingTasks(orderId);

        List<PickingPalletDto> pallets = palletRepository
                .findAllByShipment_IdOrderById(shipment.getId())
                .stream()
                .map(this::toPalletDto)
                .toList();

        return new OrderPickingDetailDto(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getName(),
                order.getCreatedAt(),
                order.getStatus().getCode(),
                shipment.getId(),
                shipment.getShipmentNumber(),
                shipment.getStatus().getCode(),
                tasks,
                pallets
        );
    }

    @Transactional
    public PickingOrderItemResultDto pickItem(
            Integer orderId,
            PickingOrderItemRequestDto request
    ){
        Order order = getReleasedOrderForUpdate(orderId);
        Shipment shipment = getShipmentForOrder(orderId);

        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                ORDER_ITEM_PICKED_EVENT_CODE,
                actingEmployee,
                order.getOrderNumber(),
                "Pick an order item",
                Map.of(
                        "orderId", orderId,
                        "orderItemId", request.orderItemId(),
                        "quantity", request.quantity()
                )
        );

        try {
            PickingOrderItemResultDto result = eventLogTrackingService.executeStep(
                    eventLogId,
                    "PICK_AND_MOVE_STOCK",
                    "Pick allocated stock and move it to VYSKL",
                    Map.of(
                            "orderId", orderId,
                            "orderItemId", request.orderItemId(),
                            "quantity", request.quantity()
                    ),
                    "ORDER_ITEM_PICK_FAILED",
                    () -> doPick(order, shipment, actingEmployee, request)
            );

            eventLogTrackingService.addEntity(
                    eventLogId, "ORDER", order.getId()
            );
            eventLogTrackingService.addEntity(
                    eventLogId, "ORDER_ITEM", request.orderItemId()
            );
            eventLogTrackingService.addEntity(
                    eventLogId, "PALLET", result.palletId()
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return result;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private PickingOrderItemResultDto doPick(
            Order order,
            Shipment shipment,
            Employee employee,
            PickingOrderItemRequestDto request
    ){
        OrderItem orderItem = orderItemRepository
                .findByIdAndOrderIdForUpdate(
                        request.orderItemId(), order.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order item not found for this order"
                ));

        int remaining = orderItem.getQuantity() - orderItem.getPickedQuantity();
        if(request.quantity() > remaining){
            throw new IllegalStateException(
                    "Picked quantity exceeds the order item's remaining quantity"
            );
        }

        WarehouseItem source = warehouseItemRepository
                .findByIdForUpdate(orderItem.getWarehouseItem().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Warehouse item not found"
                ));

        validateSourceIsNotOnPallet(source);

        int allocated = source.getAllocatedQuantity();
        if(allocated < request.quantity()){
            throw new IllegalStateException(
                    "Warehouse item does not have enough allocated quantity"
            );
        }
        if(source.getQuantity() < request.quantity()){
            throw new IllegalStateException(
                    "Warehouse item does not have enough stock"
            );
        }

        Location pickingLocation = getPickingLocation();
        Pallet pallet = resolveOpenPallet(
                shipment, request.palletId(), employee
        );

        Location sourceLocation = source.getLocation();
        WarehouseItem pickedItem;

        if(source.getQuantity().equals(request.quantity())
            && allocated == request.quantity()){
            source.setAllocatedQuantity(0);
            source.setLocation(pickingLocation);
            pickedItem = warehouseItemRepository.save(source);
        }else{
            source.setQuantity(source.getQuantity() - request.quantity());
            source.setAllocatedQuantity(allocated - request.quantity());
            warehouseItemRepository.save(source);

            pickedItem = copyWarehouseItem(source, request.quantity());
            pickedItem.setEtiNumber(etiNumberService.generateWarehouseItemEti());
            pickedItem.setAllocatedQuantity(0);
            pickedItem.setLocation(pickingLocation);
            pickedItem = warehouseItemRepository.save(pickedItem);
        }

        attachItemToPallet(pallet, pickedItem);

        stockMovementRecordingService.recordMovement(
                "PICK",
                source,
                pickedItem == source ? null : pickedItem,
                request.quantity(),
                sourceLocation,
                pickingLocation,
                employee,
                pallet,
                order,
                shipment,
                null
        );

        orderItem.setPickedQuantity(
                orderItem.getPickedQuantity() + request.quantity()
        );

        if(orderItem.getPickedQuantity().equals(orderItem.getQuantity())){
            Status finishedStatus = statusRepository.findByCode(FINISHED)
                    .orElseThrow(() -> new IllegalStateException(
                            "Status FINISHED not found"
                    ));
            orderItem.setStatus(finishedStatus);
        }

        orderItemRepository.save(orderItem);

        boolean allItemsPicked =
                orderItemRepository.findPendingPickingTasks(order.getId()).isEmpty();

        return new PickingOrderItemResultDto(
                order.getId(),
                orderItem.getId(),
                orderItem.getPickedQuantity(),
                orderItem.getQuantity() - orderItem.getPickedQuantity(),
                pallet.getId(),
                pallet.getPalletNumber(),
                pickedItem.getId(),
                pickedItem.getEtiNumber(),
                allItemsPicked
        );
    }

    @Transactional
    public PickingPalletDto createAdditionalPallet(Integer orderId){
        Order order = getReleasedOrderForUpdate(orderId);
        Shipment shipment = getShipmentForOrder(orderId);
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                PICKING_PALLET_CREATED_EVENT_CODE,
                actingEmployee,
                order.getOrderNumber(),
                "Create an additional picking pallet",
                Map.of(
                        "orderId", orderId,
                        "shipmentId", shipment.getId()
                )
        );

        try {
            Pallet pallet = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_PALLET",
                    "Create an open pallet for the order",
                    Map.of(
                            "shipmentId", shipment.getId()
                    ),
                    "PICKING_PALLET_CREATE_FAILED",
                    () -> createPallet(shipment)
            );

            eventLogTrackingService.addEntity(eventLogId, "ORDER", orderId);
            eventLogTrackingService.addEntity(eventLogId, "PALLET", pallet.getId());

            eventLogTrackingService.completeEvent(eventLogId);
            return toPalletDto(pallet);
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public PickingPalletDto closePallet(Integer orderId, Integer palletId){
        Order order = getReleasedOrderForUpdate(orderId);
        Shipment shipment = getShipmentForOrder(orderId);
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Pallet pallet = palletRepository
                .findByIdAndShipmentIdForUpdate(palletId, shipment.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Pallet does not belong to this order's shipment"
                ));

        if(pallet.isClosed()){
            return toPalletDto(pallet);
        }
        if(palletWarehouseItemRepository
                .findAllByPallet_Id(palletId).isEmpty()){
            throw new IllegalStateException(
                    "Cannot close an empty pallet"
            );
        }

        Long eventLogId = eventLogTrackingService.startEvent(
                PICKING_PALLET_CLOSED_EVENT_CODE,
                actingEmployee,
                order.getOrderNumber(),
                "Close a picking pallet",
                Map.of(
                        "orderId", orderId,
                        "palletId", palletId
                )
        );

        try {
            Pallet closedPallet = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CLOSE_PALLET",
                    "Close pallet and add it to the shipment",
                    Map.of(
                            "palletId", palletId
                    ),
                    "PICKING_PALLET_CLOSE_FAILED",
                    () -> {
                        pallet.setClosed(true);
                        Pallet saved = palletRepository.save(pallet);
                        orderShipmentLifecycleService.addClosedPalletToShipment(
                                shipment, saved
                        );
                        return saved;
                    }
            );

            eventLogTrackingService.addEntity(eventLogId, "PALLET", palletId);
            eventLogTrackingService.addEntity(eventLogId, "SHIPMENT", shipment.getId());

            eventLogTrackingService.completeEvent(eventLogId);
            return toPalletDto(closedPallet);
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public void finishPicking(Integer orderId){
        Order order = getReleasedOrderForUpdate(orderId);
        Shipment shipment = getShipmentForOrder(orderId);
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        List<OrderItem> orderItems =
                orderItemRepository.findAllByOrderId(orderId);

        boolean hasUnfinishedItems = orderItems.stream()
                .anyMatch(item ->
                        item.getPickedQuantity() < item.getQuantity());

        if(hasUnfinishedItems){
            throw new IllegalStateException(
                    "Order still has items that have not been fully picked"
            );
        }

        Long eventLogId = eventLogTrackingService.startEvent(
                ORDER_PICKING_COMPLETED_EVENT_CODE,
                actingEmployee,
                order.getOrderNumber(),
                "Finish order picking",
                Map.of(
                        "orderId", orderId,
                        "shipmentId", shipment.getId()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "FINISH_ORDER_PICKING",
                    "Close remaining pallets and finish the order",
                    Map.of("orderId", orderId),
                    "ORDER_PICKING_FINISH_FAILED",
                    () -> {
                        List<Pallet> pallets = palletRepository
                                .findAllByShipment_IdOrderById(shipment.getId());

                        for(Pallet pallet : pallets){
                            boolean isEmpty = palletWarehouseItemRepository
                                    .findAllByPallet_Id(pallet.getId())
                                    .isEmpty();

                            if(isEmpty){
                                throw new IllegalStateException(
                                        "Cannot finish order with an empty pallet "
                                        + pallet.getPalletNumber()
                                );
                            }

                            Pallet palletToShip = pallet;

                            if(!palletToShip.isClosed()){
                                palletToShip.setClosed(true);
                                palletToShip = palletRepository.save(palletToShip);
                            }

                            orderShipmentLifecycleService
                                    .addClosedPalletToShipment(
                                            shipment,
                                            palletToShip
                                    );
                        }

                        Status oldStatus = order.getStatus();
                        Status finishedStatus = statusRepository
                                .findByCode(FINISHED)
                                .orElseThrow(() -> new IllegalStateException(
                                        "Status FINISHED not found"
                                ));

                        order.setStatus(finishedStatus);
                        clearOrderClaim(order);
                        orderRepository.save(order);

                        orderStatusHistoryService.recordStatusChange(
                                order,
                                oldStatus,
                                finishedStatus,
                                actingEmployee,
                                "Order picking completed"
                        );

                        orderShipmentLifecycleService.releaseForFinishedOrder(orderId);
                    }
            );

            eventLogTrackingService.addEntity(eventLogId, "ORDER", orderId);
            eventLogTrackingService.addEntity(eventLogId, "SHIPMENT", shipment.getId());

            eventLogTrackingService.completeEvent(eventLogId);
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void validateSourceIsNotOnPallet(WarehouseItem source){
        if(palletWarehouseItemRepository
                .existsByWarehouseItem_Id(source.getId())){
            throw new IllegalStateException(
                    "Warehouse item is already assigned to a pallet"
            );
        }
    }

    private Order getReleasedOrder(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found " + orderId
                ));
        return requirePickingClaim(order);
    }

    private Order getReleasedOrderForUpdate(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found " + orderId
                ));

        return requirePickingClaim(order);
    }

    private Order requirePickingClaim(Order order){
        requireReleasedOrder(order);
        Employee employee = currentEmployeeService.getCurrentEmployee();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime currentExpiry = order.getPickingLockExpiresAt();

        if (order.getPickingEmployee() == null
                || !order.getPickingEmployee().getId().equals(employee.getId())
                || currentExpiry == null
                || !currentExpiry.isAfter(now)) {
            throw orderClaimConflict();
        }

        order.setPickingLockExpiresAt(now.plusMinutes(PICKING_CLAIM_MINUTES));
        return orderRepository.save(order);
    }

    private void requireReleasedOrder(Order order){
        if (!RELEASED.equals(order.getStatus().getCode())) {
            throw new IllegalStateException(
                    "Picking is only available for RELEASED orders"
            );
        }
    }

    private void clearOrderClaim(Order order){
        order.setPickingEmployee(null);
        order.setPickingLockExpiresAt(null);
    }

    private ResponseStatusException orderClaimConflict(){
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Order is claimed by another employee or the picking claim has expired"
        );
    }

    private Shipment getShipmentForOrder(Integer orderId){
        return orderShipmentLifecycleService.createForReleasedOrder(orderId);
    }

    private Location getPickingLocation(){
        List<Location> locations = locationRepository
                .findAllByCodeAndSector_CodeAndSector_Warehouse_Code(
                        PICKING_LOCATION_CODE,
                        PICKING_SECTOR_CODE,
                        PICKING_WAREHOUSE_CODE
                );

        if (locations.isEmpty()) {
            throw new IllegalStateException(
                    "Picking location MAIN;SPEC;VYSKL was not found"
            );
        }

        if (locations.size() > 1) {
            throw new IllegalStateException(
                    "Multiple picking locations MAIN;SPEC;VYSKL were found: "
                            + locations.size()
            );
        }

        return locations.get(0);
    }

    private Pallet resolveOpenPallet(
            Shipment shipment,
            Integer requestedPalletId,
            Employee employee
    ){
        if(requestedPalletId != null){
            Pallet pallet = palletRepository
                    .findByIdAndShipmentIdForUpdate(
                            requestedPalletId, shipment.getId()
                    )
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Pallet does not belong to this shipment"
                    ));

            if(pallet.isClosed()){
                throw new IllegalStateException(
                        "Pallet is already closed"
                );
            }
            return pallet;
        }

        List<Pallet> openPallet = palletRepository
                .findAllByShipment_IdAndClosedFalseOrderById(shipment.getId());

        if(openPallet.size() > 1){
            throw new IllegalStateException(
                    "Select which open pallet should receive the item"
            );
        }
        if(openPallet.size() == 1){
            return palletRepository
                    .findByIdAndShipmentIdForUpdate(
                            openPallet.get(0).getId(), shipment.getId()
                    )
                    .orElseThrow();
        }
        return createPallet(shipment);
    }

    private Pallet createPallet(Shipment shipment){
        Pallet pallet = new Pallet();
        pallet.setPalletNumber(etiNumberService.generatePalletEti());
        pallet.setLocation(getPickingLocation());
        pallet.setClosed(false);
        pallet.setShipment(shipment);
        return palletRepository.save(pallet);
    }

    private void attachItemToPallet(Pallet pallet, WarehouseItem item){
        PalletWarehouseItem palletItem = new PalletWarehouseItem();
        palletItem.setId(new PalletWarehouseItemId(pallet.getId(), item.getId()));
        palletItem.setPallet(pallet);
        palletItem.setWarehouseItem(item);
        palletWarehouseItemRepository.save(palletItem);
    }

    private WarehouseItem copyWarehouseItem(
            WarehouseItem source,
            int quantity
    ){
        WarehouseItem copy = new WarehouseItem();
        copy.setProduct(source.getProduct());
        copy.setPackagingType(source.getPackagingType());
        copy.setQuantityPerPackage(source.getQuantityPerPackage());
        copy.setSubpackageType(source.getSubpackageType());
        copy.setQuantityPerSubpackage(source.getQuantityPerSubpackage());
        copy.setQuantity(quantity);
        copy.setCountryOfOrigin(source.getCountryOfOrigin());
        copy.setReceivedAt(source.getReceivedAt());
        copy.setExpirationDate(source.getExpirationDate());
        return copy;
    }

    private PickingPalletDto toPalletDto(Pallet pallet){
        List<PickingPalletItemDto> items = palletWarehouseItemRepository
                .findAllByPallet_Id(pallet.getId())
                .stream()
                .map(palletItem -> {
                    WarehouseItem item = palletItem.getWarehouseItem();
                    return new PickingPalletItemDto(
                            item.getId(),
                            item.getEtiNumber(),
                            item.getProduct().getProductCode(),
                            item.getProduct().getName(),
                            item.getQuantity()
                    );
                })
                .toList();

        Location location = pallet.getLocation();
        String path = location.getSector().getWarehouse().getCode()
                + ";" + location.getSector().getCode()
                + ";" + location.getCode();

        return new PickingPalletDto(
                pallet.getId(),
                pallet.getPalletNumber(),
                pallet.isClosed(),
                path,
                items
        );
    }
}
