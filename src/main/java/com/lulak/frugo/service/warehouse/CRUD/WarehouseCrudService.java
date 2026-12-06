package com.lulak.frugo.service.warehouse.CRUD;

import com.lulak.frugo.dto.warehouse.CRUD.LocationCreateDto;
import com.lulak.frugo.dto.warehouse.CRUD.WarehouseSectorCreateDto;
import com.lulak.frugo.dto.warehouse.CRUD.warehouse.WarehouseCreateDto;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.warehouse.Location;
import com.lulak.frugo.model.warehouse.Sector;
import com.lulak.frugo.model.warehouse.SectorType;
import com.lulak.frugo.model.warehouse.Warehouse;
import com.lulak.frugo.repository.pallet.PalletRepository;
import com.lulak.frugo.repository.product.WarehouseItemRepository;
import com.lulak.frugo.repository.warehouse.LocationRepository;
import com.lulak.frugo.repository.warehouse.SectorRepository;
import com.lulak.frugo.repository.warehouse.SectorTypeRepository;
import com.lulak.frugo.repository.warehouse.WarehouseRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class WarehouseCrudService {

    private static final String CREATE_WAREHOUSE_EVENT_CODE = "WAREHOUSE_CREATED";
    private static final String UPDATE_WAREHOUSE_EVENT_CODE = "WAREHOUSE_UPDATED";
    private static final String CREATE_WAREHOUSE_SECTOR_EVENT_CODE = "WAREHOUSE_SECTOR_CREATED";
    private static final String UPDATE_WAREHOUSE_SECTOR_EVENT_CODE = "WAREHOUSE_SECTOR_UPDATED";
    private static final String CREATE_LOCATION_EVENT_CODE = "LOCATION_CREATED";
    private static final String UPDATE_LOCATION_EVENT_CODE = "LOCATION_UPDATED";

    private final WarehouseRepository warehouseRepository;
    private final SectorRepository sectorRepository;
    private final SectorTypeRepository sectorTypeRepository;
    private final LocationRepository locationRepository;
    private final PalletRepository palletRepository;
    private final WarehouseItemRepository warehouseItemRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public WarehouseCrudService(
            WarehouseRepository warehouseRepository,
            SectorRepository sectorRepository,
            SectorTypeRepository sectorTypeRepository,
            LocationRepository locationRepository,
            PalletRepository palletRepository,
            WarehouseItemRepository warehouseItemRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.warehouseRepository = warehouseRepository;
        this.sectorRepository = sectorRepository;
        this.sectorTypeRepository = sectorTypeRepository;
        this.locationRepository = locationRepository;
        this.palletRepository = palletRepository;
        this.warehouseItemRepository = warehouseItemRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Warehouse createWarehouse(
            WarehouseCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_WAREHOUSE_EVENT_CODE,
                actingEmployee,
                null,
                "Create warehouse",
                Map.of(
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_WAREHOUSE",
                    "Validate warehouse data",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_VALIDATION_FAILED",
                    () -> {
                        if(warehouseRepository.existsByCode(dto.getCode())){
                            throw new RuntimeException("Warehouse code already exists");
                        }
                        if(warehouseRepository.existsByName(dto.getName())){
                            throw new RuntimeException("Warehouse name already exists");
                        }
                    }
            );

            Warehouse warehouse = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_WAREHOUSE",
                    "Create warehouse",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_CREATE_FAILED",
                    () -> {
                        Warehouse newWarehouse = new Warehouse();
                        applyWarehouseData(newWarehouse, dto);

                        newWarehouse = warehouseRepository.save(newWarehouse);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "WAREHOUSE",
                                newWarehouse.getId()
                        );

                        return newWarehouse;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return warehouse;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Warehouse updateWarehouse(
            Integer warehouseId,
            WarehouseCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_WAREHOUSE_EVENT_CODE,
                actingEmployee,
                String.valueOf(warehouseId),
                "Update warehouse",
                Map.of(
                        "warehouseId", warehouseId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_WAREHOUSE",
                    "Validate warehouse data",
                    Map.of(
                            "warehouseId", warehouseId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_VALIDATION_FAILED",
                    () -> {
                        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                                .orElseThrow(() -> new RuntimeException("Warehouse not found " + warehouseId));
                        if(!warehouse.getCode().equals(dto.getCode())
                                && warehouseRepository.existsByCodeAndIdNot((dto.getCode()), warehouseId)){
                            throw new RuntimeException("Warehouse code already exists!");
                        }
                        if(!warehouse.getName().equals(dto.getName())
                                && warehouseRepository.existsByNameAndIdNot((dto.getName()), warehouseId)){
                            throw new RuntimeException("Warehouse name already exists!");
                        }
                    }
            );

            Warehouse warehouse = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_WAREHOUSE",
                    "Update warehouse",
                    Map.of(
                            "warehouseId", warehouseId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_UPDATE_FAILED",
                    () -> {
                        Warehouse existingWarehouse = warehouseRepository.findById(warehouseId)
                                .orElseThrow(() -> new RuntimeException("Warehouse not found " + warehouseId));

                        applyWarehouseData(existingWarehouse, dto);

                        existingWarehouse = warehouseRepository.save(existingWarehouse);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "WAREHOUSE",
                                existingWarehouse.getId()
                        );

                        return existingWarehouse;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return warehouse;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Sector createWarehouseSector(
            Integer warehouseId,
            WarehouseSectorCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_WAREHOUSE_SECTOR_EVENT_CODE,
                actingEmployee,
                null,
                "Create warehouse sector",
                Map.of(
                        "warehouseId", warehouseId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_WAREHOUSE_SECTOR",
                    "Validate warehouse sector data",
                    Map.of(
                            "warehouseId", warehouseId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_SECTOR_VALIDATION_FAILED",
                    () -> {
                        if(sectorRepository.existsByCodeAndWarehouseId(dto.getCode(), warehouseId)){
                            throw new RuntimeException("Sector code already exists fot this warehouse");
                        }
                        if(sectorRepository.existsByNameAndWarehouseId(dto.getName(), warehouseId)){
                            throw new RuntimeException("Sector name already exists fot this warehouse");
                        }
                    }
            );

            Sector sector = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_WAREHOUSE_SECTOR",
                    "Create warehouse sector",
                    Map.of(
                            "warehouseId", warehouseId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_SECTOR_CREATE_FAILED",
                    () -> {
                        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                                .orElseThrow(() -> new RuntimeException("Warehouse not found"));
                        SectorType sectorType = sectorTypeRepository.findById(dto.getSectorTypeId())
                                .orElseThrow(() -> new RuntimeException("Sector type not found"));

                        Sector newSector = new Sector();
                        newSector.setWarehouse(warehouse);
                        applySectorData(newSector, dto, sectorType);

                        newSector = sectorRepository.save(newSector);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "WAREHOUSE_SECTOR",
                                newSector.getId()
                        );

                        return newSector;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return sector;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Sector updateWarehouseSector(
            Integer sectorId,
            Integer warehouseId,
            WarehouseSectorCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_WAREHOUSE_SECTOR_EVENT_CODE,
                actingEmployee,
                String.valueOf(sectorId),
                "Update warehouse sector",
                Map.of(
                        "warehouseId", warehouseId,
                        "sectorId", sectorId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_WAREHOUSE_SECTOR",
                    "Validate warehouse sector data",
                    Map.of(
                            "warehouseId", warehouseId,
                            "sectorId", sectorId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_SECTOR_VALIDATION_FAILED",
                    () -> {
                        if(sectorRepository.existsByCodeAndWarehouseIdAndIdNot(
                                dto.getCode(), warehouseId, sectorId
                        )){
                            throw new RuntimeException("Sector code already exists for this warehouse");
                        }
                        if(sectorRepository.existsByNameAndWarehouseIdAndIdNot(
                                dto.getName(), warehouseId, sectorId
                        )){
                            throw new RuntimeException("Sector name already exists for this warehouse");
                        }
                    }
            );

            Sector sector = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_WAREHOUSE_SECTOR",
                    "Update warehouse sector",
                    Map.of(
                            "warehouseId", warehouseId,
                            "sectorId", sectorId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "WAREHOUSE_SECTOR_UPDATE_FAILED",
                    () -> {
                        Sector existingSector = sectorRepository.findById(sectorId)
                                .orElseThrow(() -> new RuntimeException("Sector not found " + sectorId));
                        SectorType sectorType = sectorTypeRepository.findById(dto.getSectorTypeId())
                                .orElseThrow(() -> new RuntimeException("Sector type not found"));

                        applySectorData(existingSector, dto, sectorType);

                        existingSector = sectorRepository.save(existingSector);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "WAREHOUSE_SECTOR",
                                existingSector.getId()
                        );

                        return existingSector;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return sector;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Location createLocation(
            Integer sectorId,
            LocationCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_LOCATION_EVENT_CODE,
                actingEmployee,
                null,
                "Create location",
                Map.of(
                        "sectorId", sectorId,
                        "code", dto.getCode(),
                        "canBeOrdered", dto.isCanBeOrdered(),
                        "terminal", dto.isTerminal()
                )
        );

        try {
            Location location = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_LOCATION",
                    "Create location record",
                    Map.of(
                            "sectorId", sectorId,
                            "code", dto.getCode(),
                            "canBeOrdered", dto.isCanBeOrdered(),
                            "terminal", dto.isTerminal()
                    ),
                    "LOCATION_CREATE_FAILED",
                    () -> {
                        Sector sector = sectorRepository.findById(sectorId)
                                .orElseThrow(() -> new RuntimeException("Sector not found"));

                        Location newLocation = new Location();
                        newLocation.setSector(sector);
                        applyLocationData(newLocation, dto);

                        newLocation = locationRepository.save(newLocation);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "LOCATION",
                                newLocation.getId()
                        );

                        return newLocation;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return location;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Location updateLocation(
            Integer locationId,
            LocationCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_LOCATION_EVENT_CODE,
                actingEmployee,
                String.valueOf(locationId),
                "Create location",
                Map.of(
                        "locationId", locationId,
                        "code", dto.getCode(),
                        "canBeOrdered", dto.isCanBeOrdered(),
                        "terminal", dto.isTerminal()
                )
        );

        try {
            Location location = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_LOCATION",
                    "Update location record",
                    Map.of(
                            "locationId", locationId,
                            "code", dto.getCode(),
                            "canBeOrdered", dto.isCanBeOrdered(),
                            "terminal", dto.isTerminal()
                    ),
                    "LOCATION_UPDATE_FAILED",
                    () -> {
                        Location existingLocation = locationRepository.findById(locationId)
                                .orElseThrow(() -> new RuntimeException("Location not found " + locationId));

                        if (dto.getTerminal() != null
                                && existingLocation.isTerminal() != dto.isTerminal()
                                && (palletRepository.existsByLocation_Id(locationId)
                                || warehouseItemRepository.existsByLocation_Id(locationId))) {
                            throw new IllegalStateException(
                                    "Terminal status cannot be changed while the location contains stock"
                            );
                        }

                        applyLocationData(existingLocation, dto);

                        existingLocation = locationRepository.save(existingLocation);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "LOCATION",
                                existingLocation.getId()
                        );

                        return existingLocation;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return location;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyWarehouseData(
         Warehouse warehouse,
         WarehouseCreateDto dto
    ){
        warehouse.setCode(dto.getCode());
        warehouse.setName(dto.getName());
        warehouse.setDescription(dto.getDescription());
    }

    private void applySectorData(
            Sector sector,
            WarehouseSectorCreateDto dto,
            SectorType sectorType
    ){
        sector.setCode(dto.getCode());
        sector.setName(dto.getName());
        sector.setType(sectorType);
        sector.setDescription(dto.getDescription());
    }

    private void applyLocationData(
           Location location,
           LocationCreateDto dto
    ){
        boolean resultingTerminal = dto.getTerminal() == null
                ? location.isTerminal()
                : dto.isTerminal();
        if (resultingTerminal && dto.isCanBeOrdered()) {
            throw new IllegalArgumentException(
                    "A terminal location cannot be orderable"
            );
        }
        location.setCode(dto.getCode());
        location.setAisle(dto.getAisle());
        location.setRack(dto.getRack());
        location.setLevel(dto.getLevel());
        location.setPosition(dto.getPosition());
        location.setCanBeOrdered(dto.isCanBeOrdered());
        if (dto.getTerminal() != null) {
            location.setTerminal(dto.isTerminal());
        }
    }
}
