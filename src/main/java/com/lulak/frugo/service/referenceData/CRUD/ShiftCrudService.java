package com.lulak.frugo.service.referenceData.CRUD;

import com.lulak.frugo.dto.referenceData.CRUD.ShiftCreateDto;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.employee.Shift;
import com.lulak.frugo.repository.referenceData.ShiftRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ShiftCrudService {

    private static final String CREATE_SHIFT_EVENT_CODE = "SHIFT_CREATED";
    private static final String UPDATE_SHIFT_EVENT_CODE = "SHIFT_UPDATED";


    private final ShiftRepository shiftRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public ShiftCrudService(
            ShiftRepository shiftRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.shiftRepository = shiftRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Shift createShift(
            ShiftCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_SHIFT_EVENT_CODE,
                actingEmployee,
                null,
                "Create shift",
                Map.of(
                        "code", dto.getCode()
                )
        );

        try {
            Shift shift = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_SHIFT",
                    "Create shift record",
                    Map.of(
                            "code", dto.getCode()
                    ),
                    "SHIFT_CREATION_FAILED",
                    () -> {
                        Shift newShift = new Shift();
                        applyShiftData(newShift, dto);

                        newShift = shiftRepository.save(newShift);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "SHIFT",
                                newShift.getId()
                        );

                        return newShift;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return shift;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Shift updateShift(
            Integer shiftId,
            ShiftCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_SHIFT_EVENT_CODE,
                actingEmployee,
                String.valueOf(shiftId),
                "Update shift",
                Map.of(
                        "shiftId", shiftId,
                        "code", dto.getCode()
                )
        );

        try {
            Shift shift = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_SHIFT",
                    "Update shift record",
                    Map.of(
                            "shiftId", shiftId,
                            "code", dto.getCode()
                    ),
                    "SHIFT_UPDATE_FAILED",
                    () -> {
                        Shift existingShift = shiftRepository.findById(shiftId)
                                .orElseThrow(() -> new RuntimeException("Shift not found " + shiftId));

                        applyShiftData(existingShift, dto);

                        existingShift = shiftRepository.save(existingShift);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "SHIFT",
                                existingShift.getId()
                        );

                        return existingShift;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return shift;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyShiftData(
            Shift shift,
            ShiftCreateDto dto
    ){
        shift.setCode(dto.getCode());
        shift.setDescription(dto.getDescription());
    }
}
