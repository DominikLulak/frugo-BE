package com.lulak.frugo.service.employee.CRUD;

import com.lulak.frugo.dto.employee.department.CRUD.DepartmentCrudDto;
import com.lulak.frugo.dto.employee.department.CRUD.JobPositionCrudDto;
import com.lulak.frugo.model.employee.Department;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.employee.JobPosition;
import com.lulak.frugo.repository.employee.department.DepartmentRepository;
import com.lulak.frugo.repository.employee.department.JobPositionRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;

@Service
public class DepartmentCrudService {

    private static final String CREATE_DEPARTMENT_EVENT_CODE = "DEPARTMENT_CREATED";
    private static final String UPDATE_DEPARTMENT_EVENT_CODE = "DEPARTMENT_UPDATED";
    private static final String CREATE_JOB_POSITION_EVENT_CODE = "JOB_POSITION_CREATED";
    private static final String UPDATE_JOB_POSITION_EVENT_CODE = "JOB_POSITION_UPDATED";

    private final DepartmentRepository departmentRepository;
    private final JobPositionRepository jobPositionRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public DepartmentCrudService(
            DepartmentRepository departmentRepository,
            JobPositionRepository jobPositionRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.departmentRepository = departmentRepository;
        this.jobPositionRepository = jobPositionRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Department createDepartment(
            DepartmentCrudDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_DEPARTMENT_EVENT_CODE,
                actingEmployee,
                null,
                "Create department",
                Map.of(
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try{
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_DEPARTMENT",
                    "Validate department data",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "DEPARTMENT_VALIDATION_FAILED",
                    () -> {
                        if(departmentRepository.existsByName(dto.getName())){
                            throw new RuntimeException("Department name already exists.");
                        }
                        if(departmentRepository.existsByCode(dto.getCode())){
                            throw new RuntimeException("Department code already exists.");
                        }
                    }
            );

            Department department = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_DEPARTMENT",
                    "Create department",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "DEPARTMENT_CREATE_FAILED",
                    () -> {
                        Department newDepartment = new Department();
                        applyDepartmentData(newDepartment, dto);

                        newDepartment = departmentRepository.save(newDepartment);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "DEPARTMENT",
                                newDepartment.getId()
                        );

                        return newDepartment;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return department;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Department updateDepartment(
            Integer departmentId,
            DepartmentCrudDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_DEPARTMENT_EVENT_CODE,
                actingEmployee,
                String.valueOf(departmentId),
                "Update department",
                Map.of(
                        "departmentId", departmentId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try{
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_DEPARTMENT",
                    "Validate department data",
                    Map.of(
                            "departmentId", departmentId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "DEPARTMENT_VALIDATION_FAILED",
                    () -> {
                        Department existingDepartment = departmentRepository.findById(departmentId)
                                .orElseThrow(() -> new RuntimeException("Department not found " + departmentId));

                        if(!existingDepartment.getName().equals(dto.getName())
                                && departmentRepository.existsByNameAndIdNot(dto.getName(), departmentId)){
                            throw new RuntimeException("Department name already exists");
                        }
                        if(!existingDepartment.getCode().equals(dto.getCode())
                                && departmentRepository.existsByCodeAndIdNot(dto.getCode(), departmentId)){
                            throw new RuntimeException("Department code already exists");
                        }
                    }
            );

            Department department = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_DEPARTMENT",
                    "Update department",
                    Map.of(
                            "departmentId", departmentId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "DEPARTMENT_UPDATE_FAILED",
                    () -> {
                        Department existingDepartment = departmentRepository.findById(departmentId)
                                .orElseThrow(() -> new RuntimeException("Department not found " + departmentId));

                        applyDepartmentData(existingDepartment, dto);

                        existingDepartment = departmentRepository.save(existingDepartment);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "DEPARTMENT",
                                existingDepartment.getId()
                        );

                        return existingDepartment;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return department;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public JobPosition createJobPosition(
            Integer departmentId,
            JobPositionCrudDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_JOB_POSITION_EVENT_CODE,
                actingEmployee,
                null,
                "Create job position",
                Map.of(
                        "departmentId", departmentId,
                        "name", dto.getName(),
                        "code", dto.getCode()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_JOB_POSITION",
                    "Validate job position data",
                    Map.of(
                            "departmentId", departmentId,
                            "name", dto.getName(),
                            "code", dto.getCode()
                    ),
                    "JOB_POSITION_VALIDATION_FAILED",
                    () -> {
                        if(jobPositionRepository.existsByName(dto.getName())){
                            throw new RuntimeException("Job position name already exists");
                        }
                        if(jobPositionRepository.existsByCode(dto.getCode())){
                            throw new RuntimeException("Job position code already exists");
                        }
                    }
            );

            JobPosition jobPosition = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_JOB_POSITION",
                    "Create job position",
                    Map.of(
                            "departmentId", departmentId,
                            "name", dto.getName(),
                            "code", dto.getCode()
                    ),
                    "CREATE_JOB_POSITION_FAILED",
                    () -> {
                        Department department = departmentRepository.findById(departmentId)
                                .orElseThrow(() -> new RuntimeException("Department not found " + departmentId));

                        JobPosition newJobPosition = new JobPosition();
                        newJobPosition.setDepartment(department);

                        applyJobPositionData(newJobPosition, dto);

                        newJobPosition = jobPositionRepository.save(newJobPosition);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "JOB_POSITION",
                                newJobPosition.getId()
                        );

                        return newJobPosition;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return jobPosition;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public JobPosition updateJobPosition(
            Integer departmentId,
            Integer jobPositionId,
            JobPositionCrudDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_JOB_POSITION_EVENT_CODE,
                actingEmployee,
                String.valueOf(jobPositionId),
                "Update job position",
                Map.of(
                        "departmentId", departmentId,
                        "jobPositionId", jobPositionId,
                        "name", dto.getName(),
                        "code", dto.getCode()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_JOB_POSITION",
                    "Validate job position",
                    Map.of(
                            "departmentId", departmentId,
                            "jobPositionId", jobPositionId,
                            "name", dto.getName(),
                            "code", dto.getCode()
                    ),
                    "JOB_POSITION_VALIDATION_FAILED",
                    () -> {
                        JobPosition existingJobPosition = jobPositionRepository.findById(jobPositionId)
                                .orElseThrow(() -> new RuntimeException("Job position not found " + jobPositionId));

                        if(!Objects.equals(
                                existingJobPosition.getDepartment().getId(),
                                departmentId
                        )){
                            throw new RuntimeException("Job position does not belong to department " + departmentId);
                        }

                        if(!existingJobPosition.getName().equals(dto.getName())
                                && jobPositionRepository.existsByNameAndIdNot(dto.getName(), jobPositionId)){
                            throw new RuntimeException("Job position name already exists");
                        }
                        if(!existingJobPosition.getCode().equals(dto.getCode())
                                && jobPositionRepository.existsByCodeAndIdNot(dto.getCode(), jobPositionId)){
                            throw new RuntimeException("Job position code already exists");
                        }
                    }
            );

            JobPosition jobPosition = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_JOB_POSITION",
                    "Update job position",
                    Map.of(

                    ),
                    "UPDATE_JOB_POSISTION_FAILED",
                    () -> {
                        JobPosition existingJobPosition = jobPositionRepository.findById(jobPositionId)
                                .orElseThrow(() -> new RuntimeException("Job position not found " + jobPositionId));


                        applyJobPositionData(existingJobPosition, dto);

                        existingJobPosition = jobPositionRepository.save(existingJobPosition);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "JOB_POSITION",
                                existingJobPosition.getId()
                        );

                        return existingJobPosition;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return jobPosition;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyDepartmentData(
            Department department,
            DepartmentCrudDto dto
    ){
        department.setName(dto.getName());
        department.setCode(dto.getCode());
        department.setDescription(dto.getDescription());
    }

    private void applyJobPositionData(
            JobPosition jobPosition,
            JobPositionCrudDto dto
    ){
        jobPosition.setName(dto.getName());
        jobPosition.setCode(dto.getCode());
        jobPosition.setDescription(dto.getDescription());
    }
}
