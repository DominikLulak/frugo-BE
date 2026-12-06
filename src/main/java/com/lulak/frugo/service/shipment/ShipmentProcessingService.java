package com.lulak.frugo.service.shipment;

import com.lulak.frugo.dto.shipment.AdminShipmentListDto;
import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.pallet.Pallet;
import com.lulak.frugo.model.pallet.PalletWarehouseItem;
import com.lulak.frugo.model.product.WarehouseItem;
import com.lulak.frugo.model.shipment.Shipment;
import com.lulak.frugo.model.shipment.ShipmentItem;
import com.lulak.frugo.model.warehouse.Location;
import com.lulak.frugo.repository.pallet.PalletRepository;
import com.lulak.frugo.repository.pallet.PalletWarehouseItemRepository;
import com.lulak.frugo.repository.product.WarehouseItemRepository;
import com.lulak.frugo.repository.referenceData.StatusRepository;
import com.lulak.frugo.repository.shipment.ShipmentItemRepository;
import com.lulak.frugo.repository.shipment.ShipmentRepository;
import com.lulak.frugo.repository.warehouse.LocationRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import com.lulak.frugo.service.event.StockMovementRecordingService;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ShipmentProcessingService {

    private static final long PROCESSING_CLAIM_MINUTES = 2;

    private static final String SHIPMENT_PALLET_PACKED_EVENT = "SHIPMENT_PALLET_PACKED";
    private static final String SHIPMENT_PALLET_LOADED_EVENT = "SHIPMENT_PALLET_LOADED";
    private static final String SHIPMENT_PACKING_COMPLETED_EVENT = "SHIPMENT_PACKING_COMPLETED";
    private static final String SHIPMENT_COMPLETED_EVENT = "SHIPMENT_COMPLETED";
    private static final String RELOCATE_MOVEMENT = "RELOCATE";
    private static final String TERMINAL_WAREHOUSE_CODE = "MAIN";
    private static final String TERMINAL_SECTOR_CODE = "SPEC";
    private static final String TERMINAL_LOCATION_CODE = "SHIP";

    private final ShipmentRepository shipmentRepository;
    private final ShipmentItemRepository shipmentItemRepository;
    private final PalletRepository palletRepository;
    private final PalletWarehouseItemRepository palletWarehouseItemRepository;
    private final WarehouseItemRepository warehouseItemRepository;
    private final LocationRepository locationRepository;
    private final StatusRepository statusRepository;
    private final StockMovementRecordingService stockMovementRecordingService;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public ShipmentProcessingService(
            ShipmentRepository shipmentRepository,
            ShipmentItemRepository shipmentItemRepository,
            PalletRepository palletRepository,
            PalletWarehouseItemRepository palletWarehouseItemRepository,
            WarehouseItemRepository warehouseItemRepository,
            LocationRepository locationRepository,
            StatusRepository statusRepository,
            StockMovementRecordingService stockMovementRecordingService,
            CurrentEmployeeService currentEmployeeService,
            EventLogTrackingService eventLogTrackingService
    ) {
        this.shipmentRepository = shipmentRepository;
        this.shipmentItemRepository = shipmentItemRepository;
        this.palletRepository = palletRepository;
        this.palletWarehouseItemRepository = palletWarehouseItemRepository;
        this.warehouseItemRepository = warehouseItemRepository;
        this.locationRepository = locationRepository;
        this.statusRepository = statusRepository;
        this.stockMovementRecordingService = stockMovementRecordingService;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public List<AdminShipmentListDto> getShipmentsToPack() {
        return getAvailableShipments("RELEASED");
    }

    @Transactional
    public List<AdminShipmentListDto> getShipmentsToLoad() {
        return getAvailableShipments("FINISHED");
    }

    @Transactional
    public void claimPacking(Integer shipmentId) {
        claimShipment(shipmentId, "RELEASED");
    }

    @Transactional
    public void renewPackingClaim(Integer shipmentId) {
        renewShipmentClaim(shipmentId, "RELEASED");
    }

    @Transactional
    public void releasePackingClaim(Integer shipmentId) {
        releaseShipmentClaim(shipmentId);
    }

    @Transactional
    public void claimLoading(Integer shipmentId) {
        claimShipment(shipmentId, "FINISHED");
    }

    @Transactional
    public void renewLoadingClaim(Integer shipmentId) {
        renewShipmentClaim(shipmentId, "FINISHED");
    }

    @Transactional
    public void releaseLoadingClaim(Integer shipmentId) {
        releaseShipmentClaim(shipmentId);
    }

    @Transactional
    public void requirePackingClaim(Integer shipmentId) {
        Shipment shipment = getShipmentForUpdate(shipmentId);
        requireProcessingClaim(shipment, "RELEASED");
    }

    @Transactional
    public void requireLoadingClaim(Integer shipmentId) {
        Shipment shipment = getShipmentForUpdate(shipmentId);
        requireProcessingClaim(shipment, "FINISHED");
    }

    @Transactional
    public void confirmPalletPacked(Integer shipmentId, Integer palletId) {
        Shipment shipment = shipmentRepository.findByIdForUpdate(shipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found " + shipmentId));
        Employee employee = currentEmployeeService.getCurrentEmployee();
        requireProcessingClaim(shipment, "RELEASED", employee);

        Long eventId = eventLogTrackingService.startEvent(
                SHIPMENT_PALLET_PACKED_EVENT,
                employee,
                shipment.getShipmentNumber(),
                "Confirm shipment pallet packed",
                Map.of("shipmentId", shipmentId, "palletId", palletId)
        );

        try {
            ShipmentItem item = shipmentItemRepository
                    .findByShipmentAndPalletForUpdate(shipmentId, palletId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Pallet does not belong to shipment " + shipmentId
                    ));
            Pallet pallet = palletRepository.findByIdAndShipmentIdForUpdate(palletId, shipmentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Pallet does not belong to shipment " + shipmentId
                    ));

            eventLogTrackingService.addEntity(eventId, "SHIPMENT", shipmentId);
            eventLogTrackingService.addEntity(eventId, "PALLET", palletId);

            eventLogTrackingService.executeVoidStep(
                    eventId,
                    "CONFIRM_PALLET_PACKED",
                    "Confirm pallet " + pallet.getPalletNumber() + " packed",
                    Map.of("shipmentId", shipmentId, "palletId", palletId),
                    "SHIPMENT_PACKING_FAILED",
                    () -> {
                        requireShipmentStatus(shipment, "RELEASED");
                        requireShipmentItemStatus(item, "RELEASED");
                        if (!pallet.isClosed()) {
                            throw new IllegalStateException("Only a closed pallet can be packed");
                        }
                        if (pallet.getLocation().isTerminal()) {
                            throw new IllegalStateException("Pallet is already at a terminal location");
                        }

                        Status finished = getStatus("FINISHED");
                        item.setStatus(finished);
                        shipmentItemRepository.save(item);

                        boolean allPacked = shipmentItemRepository.findAllByShipment_Id(shipmentId)
                                .stream()
                                .allMatch(shipmentItem -> "FINISHED".equals(shipmentItem.getStatus().getCode()));
                        if (allPacked) {
                            shipment.setStatus(finished);
                            clearProcessingClaim(shipment);
                            shipmentRepository.save(shipment);
                            trackShipmentAggregateEvent(
                                    SHIPMENT_PACKING_COMPLETED_EVENT,
                                    employee,
                                    shipment,
                                    "All pallets have been packed"
                            );
                        }
                    }
            );

            eventLogTrackingService.completeEvent(eventId);
        } catch (RuntimeException exception) {
            eventLogTrackingService.failEvent(eventId);
            throw exception;
        }
    }

    @Transactional
    public void confirmPalletLoaded(Integer shipmentId, Integer palletId) {
        Shipment shipment = shipmentRepository.findByIdForUpdate(shipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found " + shipmentId));
        Employee employee = currentEmployeeService.getCurrentEmployee();
        requireProcessingClaim(shipment, "FINISHED", employee);
        Long eventId = eventLogTrackingService.startEvent(
                SHIPMENT_PALLET_LOADED_EVENT,
                employee,
                shipment.getShipmentNumber(),
                "Confirm shipment pallet loaded",
                Map.of("shipmentId", shipmentId, "palletId", palletId)
        );

        try {
            ShipmentItem item = shipmentItemRepository
                    .findByShipmentAndPalletForUpdate(shipmentId, palletId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Pallet does not belong to shipment " + shipmentId
                    ));
            Pallet pallet = palletRepository.findByIdAndShipmentIdForUpdate(palletId, shipmentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Pallet does not belong to shipment " + shipmentId
                    ));
            Location targetLocation = getTerminalLocation();

            eventLogTrackingService.addEntity(eventId, "SHIPMENT", shipmentId);
            eventLogTrackingService.addEntity(eventId, "PALLET", palletId);
            eventLogTrackingService.addEntity(eventId, "LOCATION", targetLocation.getId());

            eventLogTrackingService.executeVoidStep(
                    eventId,
                    "CONFIRM_PALLET_LOADED",
                    "Move pallet " + pallet.getPalletNumber() + " to terminal location",
                    Map.of(
                            "shipmentId", shipmentId,
                            "palletId", palletId,
                            "terminalLocationId", targetLocation.getId()
                    ),
                    "SHIPMENT_LOADING_FAILED",
                    () -> {
                        requireShipmentStatus(shipment, "FINISHED");
                        requireShipmentItemStatus(item, "FINISHED");
                        if (!targetLocation.isTerminal()) {
                            throw new IllegalArgumentException("Selected location is not terminal");
                        }
                        if (pallet.getLocation().isTerminal()) {
                            throw new IllegalStateException("Pallet is already at a terminal location");
                        }

                        List<PalletWarehouseItem> palletItems =
                                palletWarehouseItemRepository.findAllByPallet_Id(palletId);
                        if (palletItems.isEmpty()) {
                            throw new IllegalStateException("Pallet does not contain any warehouse items");
                        }

                        for (PalletWarehouseItem palletItem : palletItems) {
                            WarehouseItem warehouseItem = palletItem.getWarehouseItem();
                            Location fromLocation = warehouseItem.getLocation();
                            if (!fromLocation.getId().equals(pallet.getLocation().getId())) {
                                throw new IllegalStateException(
                                        "Warehouse item " + warehouseItem.getEtiNumber()
                                                + " is not at the pallet's current location"
                                );
                            }
                            if (warehouseItem.getAllocatedQuantity() > 0) {
                                throw new IllegalStateException(
                                        "Warehouse item " + warehouseItem.getEtiNumber()
                                                + " still has allocated quantity"
                                );
                            }

                            warehouseItem.setLocation(targetLocation);
                            warehouseItemRepository.save(warehouseItem);
                            stockMovementRecordingService.recordMovement(
                                    RELOCATE_MOVEMENT,
                                    warehouseItem,
                                    null,
                                    warehouseItem.getQuantity(),
                                    fromLocation,
                                    targetLocation,
                                    employee,
                                    pallet,
                                    shipment.getOrder(),
                                    shipment,
                                    null
                            );
                            eventLogTrackingService.addEntity(eventId, "WAREHOUSE_ITEM", warehouseItem.getId());
                        }

                        pallet.setLocation(targetLocation);
                        palletRepository.save(pallet);

                        Status completed = getStatus("COMPLETED");
                        item.setStatus(completed);
                        shipmentItemRepository.save(item);

                        boolean allLoaded = shipmentItemRepository.findAllByShipment_Id(shipmentId)
                                .stream()
                                .allMatch(shipmentItem -> "COMPLETED".equals(shipmentItem.getStatus().getCode()));
                        if (allLoaded) {
                            shipment.setStatus(completed);
                            clearProcessingClaim(shipment);
                            shipmentRepository.save(shipment);
                            trackShipmentAggregateEvent(
                                    SHIPMENT_COMPLETED_EVENT,
                                    employee,
                                    shipment,
                                    "All pallets have been loaded to terminal locations"
                            );
                        }
                    }
            );

            eventLogTrackingService.completeEvent(eventId);
        } catch (RuntimeException exception) {
            eventLogTrackingService.failEvent(eventId);
            throw exception;
        }
    }

    private void requireShipmentStatus(Shipment shipment, String requiredCode) {
        if (!requiredCode.equals(shipment.getStatus().getCode())) {
            throw new IllegalStateException(
                    "Shipment must be in " + requiredCode + " status"
            );
        }
    }

    private List<AdminShipmentListDto> getAvailableShipments(String statusCode) {
        Integer employeeId = currentEmployeeService.getCurrentEmployeeId();
        return shipmentRepository.findAvailableForProcessing(
                statusCode,
                employeeId,
                LocalDateTime.now()
        );
    }

    private void claimShipment(Integer shipmentId, String requiredStatus) {
        Shipment shipment = getShipmentForUpdate(shipmentId);
        requireShipmentStatus(shipment, requiredStatus);

        Employee employee = currentEmployeeService.getCurrentEmployee();
        LocalDateTime now = LocalDateTime.now();
        Employee currentOwner = shipment.getProcessingEmployee();
        LocalDateTime currentExpiry = shipment.getProcessingLockExpiresAt();

        boolean heldByOtherEmployee = currentOwner != null
                && currentExpiry != null
                && currentExpiry.isAfter(now)
                && !currentOwner.getId().equals(employee.getId());

        if (heldByOtherEmployee) {
            throw processingClaimConflict();
        }

        shipment.setProcessingEmployee(employee);
        shipment.setProcessingLockExpiresAt(now.plusMinutes(PROCESSING_CLAIM_MINUTES));
        shipmentRepository.save(shipment);
    }

    private void renewShipmentClaim(Integer shipmentId, String requiredStatus) {
        Shipment shipment = getShipmentForUpdate(shipmentId);
        requireProcessingClaim(shipment, requiredStatus);
    }

    private void releaseShipmentClaim(Integer shipmentId) {
        Shipment shipment = shipmentRepository.findByIdForUpdate(shipmentId).orElse(null);
        if (shipment == null) {
            return;
        }

        Integer employeeId = currentEmployeeService.getCurrentEmployeeId();
        if (shipment.getProcessingEmployee() != null
                && shipment.getProcessingEmployee().getId().equals(employeeId)) {
            clearProcessingClaim(shipment);
            shipmentRepository.save(shipment);
        }
    }

    private Shipment requireProcessingClaim(Shipment shipment, String requiredStatus) {
        requireShipmentStatus(shipment, requiredStatus);
        Employee employee = currentEmployeeService.getCurrentEmployee();
        return requireProcessingClaim(shipment, requiredStatus, employee);
    }

    private Shipment requireProcessingClaim(
            Shipment shipment,
            String requiredStatus,
            Employee employee
    ) {
        requireShipmentStatus(shipment, requiredStatus);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = shipment.getProcessingLockExpiresAt();
        if (shipment.getProcessingEmployee() == null
                || !shipment.getProcessingEmployee().getId().equals(employee.getId())
                || expiresAt == null
                || !expiresAt.isAfter(now)) {
            throw processingClaimConflict();
        }

        shipment.setProcessingLockExpiresAt(now.plusMinutes(PROCESSING_CLAIM_MINUTES));
        return shipmentRepository.save(shipment);
    }

    private Shipment getShipmentForUpdate(Integer shipmentId) {
        return shipmentRepository.findByIdForUpdate(shipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found " + shipmentId));
    }

    private void clearProcessingClaim(Shipment shipment) {
        shipment.setProcessingEmployee(null);
        shipment.setProcessingLockExpiresAt(null);
    }

    private ResponseStatusException processingClaimConflict() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Shipment is claimed by another employee or the processing claim has expired"
        );
    }

    private void requireShipmentItemStatus(ShipmentItem item, String requiredCode) {
        if (!requiredCode.equals(item.getStatus().getCode())) {
            throw new IllegalStateException(
                    "Shipment pallet must be in " + requiredCode + " status"
            );
        }
    }

    private Location getTerminalLocation() {
        List<Location> locations = locationRepository
                .findAllByCodeAndSector_CodeAndSector_Warehouse_Code(
                        TERMINAL_LOCATION_CODE,
                        TERMINAL_SECTOR_CODE,
                        TERMINAL_WAREHOUSE_CODE
                );
        if (locations.isEmpty()) {
            throw new IllegalStateException(
                    "Configured shipment terminal location MAIN;SPEC;SHIP was not found"
            );
        }
        if (locations.size() > 1) {
            throw new IllegalStateException(
                    "Configured shipment terminal location MAIN;SPEC;SHIP is not unique"
            );
        }

        Location terminalLocation = locations.get(0);
        if (!terminalLocation.isTerminal()) {
            throw new IllegalStateException(
                    "Configured shipment terminal location MAIN;SPEC;SHIP must be marked terminal"
            );
        }
        return terminalLocation;
    }

    private Status getStatus(String code) {
        return statusRepository.findByCode(code)
                .orElseThrow(() -> new IllegalStateException("Status " + code + " not found"));
    }

    private void trackShipmentAggregateEvent(
            String eventCode,
            Employee employee,
            Shipment shipment,
            String description
    ) {
        Long eventId = eventLogTrackingService.startEvent(
                eventCode,
                employee,
                shipment.getShipmentNumber(),
                description,
                Map.of("shipmentId", shipment.getId())
        );
        try {
            eventLogTrackingService.addEntity(eventId, "SHIPMENT", shipment.getId());
            eventLogTrackingService.completeEvent(eventId);
        } catch (RuntimeException exception) {
            eventLogTrackingService.failEvent(eventId);
            throw exception;
        }
    }
}
