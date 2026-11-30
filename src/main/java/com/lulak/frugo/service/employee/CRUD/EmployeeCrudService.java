package com.lulak.frugo.service.employee.CRUD;

import com.lulak.frugo.dto.employee.CRUD.EmployeeCreateDto;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.employee.EmployeeLogin;
import com.lulak.frugo.model.employee.JobPosition;
import com.lulak.frugo.model.employee.Shift;
import com.lulak.frugo.repository.employee.EmployeeLoginRepository;
import com.lulak.frugo.repository.employee.EmployeeRepository;
import com.lulak.frugo.repository.employee.department.JobPositionRepository;
import com.lulak.frugo.repository.referenceData.ShiftRepository;
import com.lulak.frugo.security.PasswordService;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class EmployeeCrudService {

    private static final String CREATE_EVENT_CODE = "EMPLOYEE_CREATED";
    private static final String UPDATE_EVENT_CODE = "EMPLOYEE_UPDATED";
    private static final String EMPLOYEE_LOGIN_CREATED = "EMPLOYEE_LOGIN_CREATED";
    private static final String EMPLOYEE_LOGIN_DELETED = "EMPLOYEE_LOGIN_DELETED";
    private static final String EMPLOYEE_STATUS_CHANGED = "EMPLOYEE_STATUS_CHANGED";

    private final ShiftRepository shiftRepository;
    private final JobPositionRepository jobPositionRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeLoginRepository employeeLoginRepository;
    private final PasswordService passwordService;
    private final EventLogTrackingService eventLogTrackingService;
    private final CurrentEmployeeService currentEmployeeService;

    public EmployeeCrudService(
            ShiftRepository shiftRepository,
            JobPositionRepository jobPositionRepository,
            EmployeeRepository employeeRepository,
            EmployeeLoginRepository employeeLoginRepository,
            PasswordService passwordService,
            EventLogTrackingService eventLogTrackingService,
            CurrentEmployeeService currentEmployeeService){
        this.shiftRepository = shiftRepository;
        this.jobPositionRepository = jobPositionRepository;
        this.employeeRepository = employeeRepository;
        this.employeeLoginRepository = employeeLoginRepository;
        this.passwordService = passwordService;
        this.eventLogTrackingService = eventLogTrackingService;
        this.currentEmployeeService = currentEmployeeService;
    }

    @Transactional
    public Employee createEmployee(
            EmployeeCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_EVENT_CODE,
                actingEmployee,
                null,
                "Create employee",
                Map.of(
                        "shiftId", dto.getShiftId(),
                        "jobPositionId", dto.getJobPositionId()
                )
        );

        try{
            Employee employee = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_EMPLOYEE",
                    "Create employee record",
                    Map.of(
                            "shiftId", dto.getShiftId(),
                            "jobPositionId", dto.getJobPositionId()
                    ),
                    "EMPLOYEE_CREATE_FAILED",
                    () -> {
                        Shift shift = shiftRepository.findById(dto.getShiftId())
                                .orElseThrow(() -> new RuntimeException(
                                        "Shift not found " + dto.getShiftId()
                                ));
                        JobPosition jobPosition = jobPositionRepository.findById(dto.getJobPositionId())
                                .orElseThrow(() -> new RuntimeException(
                                        "Job position not found " + dto.getJobPositionId()
                                ));

                        Employee newEmployee = new Employee();
                        newEmployee.setEmployeeNumber(
                                "TEMP-" + UUID.randomUUID()
                        );
                        newEmployee.setHireDate(LocalDate.now());
                        newEmployee.setActive(true);

                        applyEmployeeData(newEmployee, dto, shift, jobPosition);

                        newEmployee = employeeRepository.save(newEmployee);
                        newEmployee.setEmployeeNumber(String.format(
                                "EMP%03d",
                                newEmployee.getId()
                        ));

                        newEmployee = employeeRepository.save(newEmployee);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                newEmployee.getId()
                        );

                        return newEmployee;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return employee;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }

    }

    @Transactional
    public Employee updateEmployee(
            Integer employeeId,
            EmployeeCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_EVENT_CODE,
                actingEmployee,
                String.valueOf(employeeId),
                "Update employee",
                Map.of(
                        "employeeId", employeeId,
                        "shiftId", dto.getShiftId(),
                        "jobPositionId", dto.getJobPositionId()
                )
        );

        try{
            Employee employee = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_EMPLOYEE",
                    "Update employee record",
                    Map.of(
                            "employeeId", employeeId,
                            "shiftId", dto.getShiftId(),
                            "jobPositionId", dto.getJobPositionId()
                    ),
                    "EMPLOYEE_UPDATE_FAILED",
                    () -> {
                        Shift shift = shiftRepository.findById(dto.getShiftId())
                                .orElseThrow(() -> new RuntimeException("Shift not found " + dto.getShiftId()));

                        JobPosition jobPosition = jobPositionRepository.findById(dto.getJobPositionId())
                                .orElseThrow(() -> new RuntimeException("Job position not found " + dto.getJobPositionId()));

                        Employee existingEmployee = employeeRepository.findById(employeeId)
                                .orElseThrow(() -> new RuntimeException("Employee not found " + employeeId));


                        applyEmployeeData(existingEmployee, dto, shift, jobPosition);

                        existingEmployee = employeeRepository.save(existingEmployee);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                existingEmployee.getId()
                        );

                        return existingEmployee;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return employee;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public EmployeeLogin createLogin(
            Integer employeeId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                EMPLOYEE_LOGIN_CREATED,
                actingEmployee,
                String.valueOf(employeeId),
                "Create employee login",
                Map.of("employeeId", employeeId)
        );

        try{
            EmployeeLogin employeeLogin = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_EMPLOYEE_LOGIN",
                    "Create login credentials for employee",
                    Map.of("employeeId", employeeId),
                    "EMPLOYEE_LOGIN_CREATE_FAILED",
                    () -> {
                        Employee employee = employeeRepository
                                .findById(employeeId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Employee not found " + employeeId
                                ));

                        EmployeeLogin newLogin = new EmployeeLogin();

                        String username = removeDiacritics(
                                employee.getLastName()
                                        .toUpperCase(Locale.ROOT)
                                + "_"
                                + employee.getFirstName()
                                        .toUpperCase(Locale.ROOT)
                        );

                        String hashedPassword = passwordService.hashPassword(
                                "_FRUGO"
                                + employee
                                        .getEmployeeNumber()
                                + "_"
                        );

                        newLogin.setEmployee(employee);
                        newLogin.setUsername(username);
                        newLogin.setPasswordHash(hashedPassword);

                        newLogin = employeeLoginRepository.save(newLogin);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                employee.getId()
                        );

                        return newLogin;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return employeeLogin;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public void deleteLogin(
            Integer employeeId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                EMPLOYEE_LOGIN_DELETED,
                actingEmployee,
                String.valueOf(employeeId),
                "Delete employee login",
                Map.of("employeeId", employeeId)
        );

        try{
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "DELETE_EMPLOYEE_LOGIN",
                    "Delete employee login credentials",
                    Map.of("employeeId", employeeId),
                    "EMPLOYEE_LOGIN_DETAIL_FAILED",
                    () -> {
                        EmployeeLogin employeeLogin = employeeLoginRepository
                                .findEmployeeLoginByEmployeeId(employeeId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Employee login not found"
                                ));

                        Integer actingEmployeeId = currentEmployeeService.getCurrentEmployeeId();

                        if(actingEmployeeId.equals(employeeId)){
                            throw new IllegalStateException(
                                    "Cannot delete own account"
                            );
                        }

                        employeeLoginRepository.delete(employeeLogin);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                employeeId
                        );
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Employee setEmployeeActive(
            Integer employeeId,
            boolean active
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                EMPLOYEE_STATUS_CHANGED,
                actingEmployee,
                String.valueOf(employeeId),
                active ? "Activate employee" : "Deactivate employee",
                Map.of(
                        "employeeId", employeeId,
                        "active", active
                )
        );

        try {
            Employee employee = eventLogTrackingService.executeStep(
                    eventLogId,
                    "SET_EMPLOYEE_ACTIVE_STATUS",
                    active ? "Activate employee" : "Deactivate employee",
                    Map.of(
                            "employeeId", employeeId,
                            "active", active
                    ),
                    "EMPLOYEE_STATUS_CHANGE_FAILED",
                    () -> {
                        Employee targetEmployee = employeeRepository.findById(employeeId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Employee not found " + employeeId
                                ));

                        Integer actingEmployeeId = currentEmployeeService.getCurrentEmployeeId();

                        boolean isOwnAccount = employeeLoginRepository
                                .findEmployeeLoginByEmployeeId(employeeId)
                                .map(login -> login
                                        .getEmployeeId()
                                        .equals(actingEmployeeId)
                                )
                                .orElse(false);
                        if(isOwnAccount){
                            throw new IllegalStateException(
                                    "Cannot edit status of own account"
                            );
                        }

                        targetEmployee.setActive(active);

                        if(active){
                            targetEmployee.setTerminationDate(null);
                        }else{
                            employeeLoginRepository.findEmployeeLoginByEmployeeId(employeeId)
                                    .ifPresent(employeeLoginRepository::delete);
                            targetEmployee.setTerminationDate(LocalDate.now());
                        }

                        targetEmployee = employeeRepository.save(targetEmployee);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                targetEmployee.getId()
                        );
                        return targetEmployee;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return employee;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private String removeDiacritics(String value){
        return Normalizer
                .normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private void applyEmployeeData(
            Employee employee,
            EmployeeCreateDto dto,
            Shift shift,
            JobPosition jobPosition
    ){
        employee.setFirstName(dto.getFirstName());
        employee.setLastName(dto.getLastName());
        employee.setAddress(dto.getAddress());
        employee.setCity(dto.getCity());
        employee.setPostalCode(dto.getPostalCode());
        employee.setBirthDate(dto.getBirthDate());
        employee.setShift(shift);
        employee.setJobPosition(jobPosition);
        employee.setSystemUsername(dto.getSystemUsername());
        employee.setPhone(dto.getPhone());
        employee.setEmail(dto.getEmail());
    }
}
