package com.lulak.frugo.service.warehouse.CRUD;

import com.lulak.frugo.dto.warehouse.CRUD.sectorType.SectorTypeCreateDto;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.warehouse.SectorType;
import com.lulak.frugo.repository.warehouse.SectorTypeRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SectorTypeCrudService {

    private static final String CREATE_SECTOR_TYPE_EVENT_CODE = "SECTOR_TYPE_CREATED";
    private static final String UPDATE_SECTOR_TYPE_EVENT_CODE = "SECTOR_TYPE_UPDATED";

    private final SectorTypeRepository sectorTypeRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public SectorTypeCrudService(
            SectorTypeRepository sectorTypeRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.sectorTypeRepository = sectorTypeRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public SectorType createSectorType(
            SectorTypeCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_SECTOR_TYPE_EVENT_CODE,
                actingEmployee,
                null,
                "Create sector type",
                Map.of(
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_SECTOR_TYPE",
                    "Validate sector type data",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "SECTOR_TYPE_VALIDATION_FAILED",
                    () -> {
                        if(sectorTypeRepository.existsByCode(dto.getCode())){
                            throw new RuntimeException("Sector Type code already exists");
                        }
                        if(sectorTypeRepository.existsByName(dto.getName())){
                            throw new RuntimeException("Sector Type name already exists");
                        }
                    }
            );

            SectorType sectorType = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_SECTOR_TYPE",
                    "Create sector type",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "SECTOR_TYPE_CREATE_FAILED",
                    () -> {
                        SectorType newSectorType = new SectorType();
                        applySectorData(newSectorType, dto);

                        newSectorType = sectorTypeRepository.save(newSectorType);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "SECTOR_TYPE",
                                newSectorType.getId()
                        );

                        return newSectorType;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return sectorType;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public SectorType updateSectorType(
            Integer sectorTypeId,
            SectorTypeCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_SECTOR_TYPE_EVENT_CODE,
                actingEmployee,
                String.valueOf(sectorTypeId),
                "Update sector type",
                Map.of(
                        "sectorTypeId", sectorTypeId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_SECTOR_TYPE",
                    "Validate sector type data",
                    Map.of(
                            "sectorTypeId", sectorTypeId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "SECTOR_TYPE_VALIDATION_FAILED",
                    () -> {
                        SectorType sectorType = sectorTypeRepository.findById(sectorTypeId)
                                .orElseThrow(() -> new RuntimeException("Sector Type not found " + sectorTypeId));
                        if(!sectorType.getCode().equals(dto.getCode())
                                && sectorTypeRepository.existsByCodeAndIdNot((dto.getCode()), sectorTypeId)){
                            throw new RuntimeException("Sector Type code already exists!");
                        }
                        if(!sectorType.getName().equals(dto.getName())
                                && sectorTypeRepository.existsByNameAndIdNot((dto.getName()), sectorTypeId)){
                            throw new RuntimeException("Sector Type name already exists!");
                        }
                    }
            );

            SectorType sectorType = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_SECTOR_TYPE",
                    "Update sector type",
                    Map.of(
                            "sectorTypeId", sectorTypeId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "SECTOR_TYPE_UPDATE_FAILED",
                    () -> {
                        SectorType existingSectorType = sectorTypeRepository.findById(sectorTypeId)
                                .orElseThrow(() -> new RuntimeException("Sector Type not found " + sectorTypeId));

                        applySectorData(existingSectorType, dto);

                        existingSectorType = sectorTypeRepository.save(existingSectorType);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "SECTOR_TYPE",
                                existingSectorType.getId()
                        );

                        return existingSectorType;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return sectorType;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applySectorData(
            SectorType sectorType,
            SectorTypeCreateDto dto
    ){
        sectorType.setCode(dto.getCode());
        sectorType.setName(dto.getName());
        sectorType.setDescription(dto.getDescription());
    }
}
