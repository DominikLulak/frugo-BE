package com.lulak.frugo.service.referenceData.CRUD;

import com.lulak.frugo.dto.referenceData.CRUD.PackagingCreateDto;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.product.Packaging;
import com.lulak.frugo.repository.product.PackagingRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class PackagingCrudService {

    private static final String CREATE_PACKAGING_EVENT_CODE = "PACKAGING_CREATED";
    private static final String UPDATE_PACKAGING_EVENT_CODE = "PACKAGING_UPDATED";

    private final PackagingRepository packagingRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public PackagingCrudService(
            PackagingRepository packagingRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.packagingRepository = packagingRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Packaging createPackaging(
            PackagingCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_PACKAGING_EVENT_CODE,
                actingEmployee,
                null,
                "Create packaging",
                Map.of(
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            Packaging packaging = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_PACKAGING",
                    "Create packaging record",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "PACKAGING_CREATION_FAILED",
                    () -> {
                        Packaging newPackaging = new Packaging();
                        applyPackagingData(newPackaging, dto);

                        newPackaging = packagingRepository.save(newPackaging);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PACKAGING",
                                newPackaging.getId()
                        );

                        return newPackaging;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return packaging;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Packaging updatePackaging(
            Integer packagingId,
            PackagingCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_PACKAGING_EVENT_CODE,
                actingEmployee,
                String.valueOf(packagingId),
                "Update packaging",
                Map.of(
                        "packagingId", packagingId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            Packaging packaging = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_PACKAGING",
                    "Update packaging record",
                    Map.of(
                            "packagingId", packagingId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "PACKAGING_UPDATE_FAILED",
                    () -> {
                        Packaging existingPackaging = packagingRepository.findById(packagingId)
                                .orElseThrow(() -> new RuntimeException("Packaging not found " + packagingId));

                        applyPackagingData(existingPackaging, dto);

                        existingPackaging = packagingRepository.save(existingPackaging);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PACKAGING",
                                existingPackaging.getId()
                        );

                        return existingPackaging;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return packaging;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyPackagingData(
            Packaging packaging,
            PackagingCreateDto dto
    ){
        packaging.setCode(dto.getCode());
        packaging.setName(dto.getName());
        packaging.setDescription(dto.getDescription());
    }
}
