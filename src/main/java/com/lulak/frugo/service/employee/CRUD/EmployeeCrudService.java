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
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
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

    private String removeDiacritics(String value){
        return Normalizer
                .normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    public EmployeeCrudService(
            ShiftRepository shiftRepository,
            JobPositionRepository jobPositionRepository,
            EmployeeRepository employeeRepository,
            EmployeeLoginRepository employeeLoginRepository,
            PasswordService passwordService,
            EventLogTrackingService eventLogTrackingService
    ){
        this.shiftRepository = shiftRepository;
        this.jobPositionRepository = jobPositionRepository;
        this.employeeRepository = employeeRepository;
        this.employeeLoginRepository = employeeLoginRepository;
        this.passwordService = passwordService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Employee createEmployee(
            EmployeeCreateDto dto
    ){
        Employee actingEmployee = getCurrentEmployee();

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

        Long currentStepId = null;

        try{
            currentStepId = eventLogTrackingService.startStep(
                    eventLogId,
                    "CREATE_EMPLOYEE",
                    "Create employee record",
                    Map.of(
                            "shiftId", dto.getShiftId(),
                            "jobPositionId", dto.getJobPositionId()
                    )
            );

            Shift shift = shiftRepository.findById(dto.getShiftId())
                    .orElseThrow(() -> new RuntimeException("Shift not found " + dto.getShiftId()));

            JobPosition jobPosition = jobPositionRepository.findById(dto.getJobPositionId())
                    .orElseThrow(() -> new RuntimeException("Job position not found " + dto.getJobPositionId()));

            Employee employee = new Employee();

            employee.setEmployeeNumber("TEMP-" + UUID.randomUUID());
            employee.setFirstName(dto.getFirstName());
            employee.setLastName(dto.getLastName());
            employee.setAddress(dto.getAddress());
            employee.setCity(dto.getCity());
            employee.setPostalCode(dto.getPostalCode());
            employee.setBirthDate(dto.getBirthDate());
            employee.setHireDate(LocalDate.now());
            employee.setShift(shift);
            employee.setJobPosition(jobPosition);
            employee.setActive(true);
            employee.setSystemUsername(dto.getSystemUsername());
            employee.setPhone(dto.getPhone());
            employee.setEmail(dto.getEmail());

            employee = employeeRepository.save(employee);
            String employeeNumber = String.format(
                    "EMP%03d",
                    employee.getId()
            );
            employee.setEmployeeNumber(employeeNumber);
            employeeRepository.save(employee);

            eventLogTrackingService.addEntity(
                    eventLogId,
                    "EMPLOYEE",
                    employee.getId()
            );

            eventLogTrackingService.completeStep(currentStepId);
            currentStepId = null;

            eventLogTrackingService.completeEvent(eventLogId);
            return employee;
        }catch (RuntimeException e){
            if(currentStepId != null){
                eventLogTrackingService.failStep(
                        currentStepId,
                        "EMPLOYEE_CREATE_FAILED",
                        e.getMessage()
                );
            }

            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }

    }

    @Transactional
    public Employee updateEmployee(
            Integer employeeId,
            EmployeeCreateDto dto
    ){
        Employee actingEmployee = getCurrentEmployee();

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

        Long currentStepId = null;

        try{
            currentStepId = eventLogTrackingService.startStep(
                    eventLogId,
                    "UPDATE_EMPLOYEE",
                    "Update employee record",
                    Map.of(
                            "employeeId", employeeId,
                            "shiftId", dto.getShiftId(),
                            "jobPositionId", dto.getJobPositionId()
                    )
            );

            Shift shift = shiftRepository.findById(dto.getShiftId())
                    .orElseThrow(() -> new RuntimeException("Shift not found " + dto.getShiftId()));

            JobPosition jobPosition = jobPositionRepository.findById(dto.getJobPositionId())
                    .orElseThrow(() -> new RuntimeException("Job position not found " + dto.getJobPositionId()));

            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employee not found " + employeeId));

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

            employee = employeeRepository.save(employee);

            eventLogTrackingService.addEntity(
                    eventLogId,
                    "EMPLOYEE",
                    employee.getId()
            );

            eventLogTrackingService.completeStep(currentStepId);
            currentStepId = null;

            eventLogTrackingService.completeEvent(eventLogId);

            return employee;
        }catch (RuntimeException e){
            if(currentStepId != null){
                eventLogTrackingService.failStep(
                        currentStepId,
                        "EMPLOYEE_UPDATE_FAILED",
                        e.getMessage()
                );
            }

            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public EmployeeLogin createLogin(
            Integer employeeId
    ){
        Employee actingEmployee = getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                EMPLOYEE_LOGIN_CREATED,
                actingEmployee,
                String.valueOf(employeeId),
                "Create employee login",
                Map.of("employeeId", employeeId)
        );

        Long currentStepId = null;

        try{
            currentStepId = eventLogTrackingService.startStep(
                    eventLogId,
                    "CREATE_EMPLOYEE_LOGIN",
                    "Create login credentials for employee",
                    Map.of("employeeId", employeeId)
            );

            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employee not found " + employeeId));

            EmployeeLogin employeeLogin = new EmployeeLogin();

            String username = removeDiacritics(employee.getLastName().toUpperCase(Locale.ROOT) + "_" + employee.getFirstName().toUpperCase(Locale.ROOT));
            String hashedPassword = passwordService.hashPassword("_FRUGO" + employee.getEmployeeNumber() + "_");

            employeeLogin.setEmployee(employee);
            employeeLogin.setUsername(username);
            employeeLogin.setPasswordHash(hashedPassword);

            employeeLogin = employeeLoginRepository.save(employeeLogin);

            eventLogTrackingService.addEntity(
                    eventLogId,
                    "EMPLOYEE",
                    employee.getId()
            );

            eventLogTrackingService.completeStep(currentStepId);
            currentStepId = null;
            eventLogTrackingService.completeEvent(eventLogId);

            return employeeLogin;
        }catch (RuntimeException e){
            if(currentStepId != null){
                eventLogTrackingService.failStep(
                        currentStepId,
                        "EMPLOYEE_LOGIN_CREATE_FAILED",
                        e.getMessage()
                );
            }

            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public void deleteLogin(
            Integer employeeId
    ){
        Employee actingEmployee = getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                EMPLOYEE_LOGIN_DELETED,
                actingEmployee,
                String.valueOf(employeeId),
                "Delete employee login",
                Map.of("employeeId", employeeId)
        );

        Long currentStepId = null;

        try{
            currentStepId = eventLogTrackingService.startStep(
                    eventLogId,
                    "DELETE_EMPLOYEE_LOGIN",
                    "Delete employee login credentials",
                    Map.of("employeeId", employeeId)
            );

            EmployeeLogin employeeLogin = employeeLoginRepository.findEmployeeLoginByEmployeeId(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employee login not found."));

            String username = SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getName();
            EmployeeLogin loginOfActiveUser = employeeLoginRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Login not found"));

            if (Objects.equals(
                    employeeLogin.getEmployeeId(),
                    loginOfActiveUser.getEmployeeId()
            )) {
                throw new RuntimeException("Cannot delete own account");
            }

            employeeLoginRepository.delete(employeeLogin);

            eventLogTrackingService.addEntity(
                    eventLogId,
                    "EMPLOYEE",
                    employeeId
            );

            eventLogTrackingService.completeStep(currentStepId);
            currentStepId = null;
            eventLogTrackingService.completeEvent(eventLogId);
        }catch (RuntimeException e){
            if(currentStepId != null){
                eventLogTrackingService.failStep(
                        currentStepId,
                        "EMPLOYEE_LOGIN_DELETE_FAILED",
                        e.getMessage()
                );
            }

            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Employee setEmployeeActive(
            Integer employeeId,
            boolean active
    ){
        Employee actingEmployee = getCurrentEmployee();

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

        Long currentStepId = null;

        try {
            currentStepId = eventLogTrackingService.startStep(
                    eventLogId,
                    "SET_EMPLOYEE_ACTIVE_STATUS",
                    active ? "Activate employee" : "Deactivate employee",
                    Map.of(
                            "employeeId", employeeId,
                            "active", active
                    )
            );

            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employee not found " + employeeId));

            String username = SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getName();

            EmployeeLogin loginOfActiveUser = employeeLoginRepository
                    .findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Login not found"));

            if (employeeLoginRepository
                    .findEmployeeLoginByEmployeeId(employeeId)
                    .map(login -> Objects.equals(
                            login.getEmployeeId(),
                            loginOfActiveUser.getEmployeeId()
                    ))
                    .orElse(false)) {
                throw new RuntimeException("Cannot edit status of own account");
            }

            employee.setActive(active);

            if(!active){
                employeeLoginRepository
                        .findEmployeeLoginByEmployeeId(employeeId)
                        .ifPresent(employeeLoginRepository::delete);

                employee.setTerminationDate(LocalDate.now());
            }else{
                employee.setTerminationDate(null);
            }

            employee = employeeRepository.save(employee);

            eventLogTrackingService.addEntity(
                    eventLogId,
                    "EMPLOYEE",
                    employee.getId()
            );

            eventLogTrackingService.completeStep(currentStepId);
            currentStepId = null;
            eventLogTrackingService.completeEvent(eventLogId);

            return employee;
        }catch (RuntimeException e){
            if(currentStepId != null){
                eventLogTrackingService.failStep(
                        currentStepId,
                        "EMPLOYEE_STATUS_CHANGE_FAILED",
                        e.getMessage()
                );
            }

            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private Employee getCurrentEmployee(){
        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        EmployeeLogin employeeLogin = employeeLoginRepository
                .findByUsername(username)
                .orElseThrow(() -> new IllegalStateException(
                        "Employee login not found " + username
                ));

        return employeeLogin.getEmployee();
    }
}
