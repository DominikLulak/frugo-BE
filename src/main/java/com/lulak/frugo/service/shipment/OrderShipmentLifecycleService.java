package com.lulak.frugo.service.shipment;

import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.order.Order;
import com.lulak.frugo.model.pallet.Pallet;
import com.lulak.frugo.model.shipment.Shipment;
import com.lulak.frugo.model.shipment.ShipmentItem;
import com.lulak.frugo.repository.order.OrderRepository;
import com.lulak.frugo.repository.referenceData.StatusRepository;
import com.lulak.frugo.repository.shipment.ShipmentItemRepository;
import com.lulak.frugo.repository.shipment.ShipmentRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class OrderShipmentLifecycleService {

    private static final String SHIPMENT_CREATED_EVENT = "SHIPMENT_CREATED";
    private static final String SHIPMENT_UPDATED_EVENT = "SHIPMENT_UPDATED";

    private final OrderRepository orderRepository;
    private final ShipmentRepository shipmentRepository;
    private final ShipmentItemRepository shipmentItemRepository;
    private final StatusRepository statusRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public OrderShipmentLifecycleService(OrderRepository orderRepository, ShipmentRepository shipmentRepository, ShipmentItemRepository shipmentItemRepository, StatusRepository statusRepository, CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService) {
        this.orderRepository = orderRepository;
        this.shipmentRepository = shipmentRepository;
        this.shipmentItemRepository = shipmentItemRepository;
        this.statusRepository = statusRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Shipment createForReleasedOrder(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found " + orderId
                ));

        if(!"RELEASED".equals(order.getStatus().getCode())){
            throw new IllegalStateException(
                    "Shipment can only be created for a RELEASED order"
            );
        }

        return shipmentRepository.findByOrder_Id(orderId)
                .orElseGet(() -> createShipment(order));
    }

    @Transactional
    public ShipmentItem addClosedPalletToShipment(
            Shipment shipment,
            Pallet pallet
    ){
        if(!pallet.isClosed()){
            throw new IllegalStateException(
                    "Only a closed pallet can be added to a shipment"
            );
        }

        if(pallet.getShipment() == null
            || !pallet.getShipment().getId().equals(shipment.getId())){
            throw new IllegalStateException(
                    "Pallet does not belong to this pallet"
            );
        }

        return shipmentItemRepository.findByPallet_Id(pallet.getId())
                .orElseGet(() -> {
                    Status enteredStatus = statusRepository.findByCode("ENTERED")
                            .orElseThrow(() -> new IllegalStateException(
                                    "Status ENTERED not found"
                            ));

                    ShipmentItem item = new ShipmentItem();
                    item.setShipment(shipment);
                    item.setPallet(pallet);
                    item.setStatus(enteredStatus);

                    return shipmentItemRepository.save(item);
                });
    }

    @Transactional
    public Shipment releaseForFinishedOrder(Integer orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found " + orderId
                ));

        if(!"FINISHED".equals(order.getStatus().getCode())){
            throw new IllegalStateException(
                    "Shipment can only be released when the order is FINISHED"
            );
        }

        Shipment shipment = shipmentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Shipment not found for order " + orderId
                ));

        if("RELEASED".equals(shipment.getStatus().getCode())){
            return shipment;
        }

        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                SHIPMENT_UPDATED_EVENT,
                actingEmployee,
                shipment.getShipmentNumber(),
                "Release shipment",
                Map.of(
                        "orderId", orderId,
                        "shipmentId", shipment.getId()
                )
        );

        try {
            Shipment releasedShipment = eventLogTrackingService.executeStep(
                    eventLogId,
                    "RELEASE_SHIPMENT",
                    "Release shipment and its pallet entires",
                    Map.of(
                            "orderId", orderId,
                            "shipmentId", shipment.getId()
                    ),
                    "SHIPMENT_RELEASE_FAILED",
                    () -> {
                        Status releaseStatus = statusRepository.findByCode("RELEASED")
                                .orElseThrow(() -> new IllegalStateException(
                                        "Status RELEASED not found"
                                ));

                        shipment.setStatus(releaseStatus);

                        shipmentItemRepository
                                .findAllByShipment_Id(shipment.getId())
                                .forEach(item ->
                                        item.setStatus(releaseStatus)
                                );

                        shipmentRepository.save(shipment);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "SHIPMENT",
                                shipment.getId()
                        );

                        return shipment;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return releasedShipment;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private Shipment createShipment(Order order){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                SHIPMENT_CREATED_EVENT,
                actingEmployee,
                order.getOrderNumber(),
                "Create shipment for released order",
                Map.of(
                        "orderId", order.getId(),
                        "orderNumber", order.getOrderNumber()
                )
        );

        try {
            Shipment shipment = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_ENTERED_SHIPMENT",
                    "Create shipment in ENTERE status",
                    Map.of(
                            "orderId", order.getId()
                    ),
                    "SHIPMENT_CREATE_FAILED",
                    () -> {
                        Status enteredStatus = statusRepository.findByCode("ENTERED")
                                .orElseThrow(() -> new IllegalStateException(
                                        "Status ENTERED not found"
                                ));

                        Shipment newShipment = new Shipment();
                        newShipment.setOrder(order);
                        newShipment.setStatus(enteredStatus);
                        newShipment.setShipmentNumber(
                                "TMP-" + UUID.randomUUID()
                        );

                        newShipment = shipmentRepository.save(newShipment);

                        String shipmentNumber = String.format(
                                "SHP-%d-%05d",
                                order.getCreatedAt().getYear(),
                                newShipment.getId()
                        );

                        newShipment.setShipmentNumber(shipmentNumber);
                        newShipment = shipmentRepository.save(newShipment);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ORDER",
                                order.getId()
                        );

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "SHIPMENT",
                                newShipment.getId()
                        );

                        return newShipment;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return shipment;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }
}
