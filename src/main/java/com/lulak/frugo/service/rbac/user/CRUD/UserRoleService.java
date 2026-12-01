package com.lulak.frugo.service.rbac.user.CRUD;

import com.lulak.frugo.model.auth.EmployeeRole;
import com.lulak.frugo.model.auth.EmployeeRoleId;
import com.lulak.frugo.model.auth.Role;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.repository.auth.EmployeeRoleRepository;
import com.lulak.frugo.repository.employee.EmployeeRepository;
import com.lulak.frugo.repository.rbac.RoleRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class UserRoleService {

    private static final String USER_ROLE_ADDED_EVENT_CODE = "USER_ROLE_ADDED";
    private static final String USER_ROLE_REMOVED_EVENT_CODE = "USER_ROLE_REMOVED";

    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final EmployeeRoleRepository employeeRoleRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public UserRoleService(EmployeeRepository employeeRepository, RoleRepository roleRepository, EmployeeRoleRepository employeeRoleRepository, CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService) {
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.employeeRoleRepository = employeeRoleRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public void addRoleToUser(
            Integer employeeId,
            Integer roleId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                USER_ROLE_ADDED_EVENT_CODE,
                actingEmployee,
                employeeId + ":" + roleId,
                "Add role to user",
                Map.of(
                        "employeeId", employeeId,
                        "roleId", roleId
                )
        );

        try {
            RoleAssignment assignment =
                    eventLogTrackingService.executeStep(
                            eventLogId,
                            "VALIDATE_USER_ROLE_ASSIGNMENT",
                            "Validate role assignment",
                            Map.of(
                                    "employeeId", employeeId,
                                    "roleId", roleId
                            ),
                            "USER_ROLE_ASSIGNMENT_VALIDATION_FAILED",
                            () -> {
                                Employee employee = employeeRepository.findById(employeeId)
                                        .orElseThrow(() -> new RuntimeException("Employee not found " + employeeId));

                                Role role = roleRepository.findById(roleId)
                                        .orElseThrow(() -> new RuntimeException("Role not found " + roleId));

                                EmployeeRoleId assignmentId = new EmployeeRoleId(employeeId, roleId);

                                if(employeeRoleRepository.existsById(assignmentId)){
                                    throw new IllegalStateException(
                                            "Employee already has this role"
                                    );
                                }

                                if("GOD".equals(role.getCode())){
                                    String username = currentEmployeeService.getCurrentUsername();

                                    boolean actingUserIsGod = employeeRoleRepository
                                            .existsByUsernameAndRoleCode(username, "GOD");

                                    if(!actingUserIsGod){
                                        throw new IllegalStateException(
                                                "Only a GOD user can assign the GOD role."
                                        );
                                    }
                                }

                                return new RoleAssignment(employee, role);
                            }
                    );

            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "CREATE_USER_ROLE_ASSIGNMENT",
                    "Add role to user",
                    Map.of(
                            "employeeId", employeeId,
                            "roleId", roleId
                    ),
                    "USER_ROLE_ASSIGNMENT_CREATE_FAILED",
                    () -> {
                        EmployeeRole employeeRole = new EmployeeRole();
                        employeeRole.setId(new EmployeeRoleId(employeeId, roleId));
                        employeeRole.setEmployee(assignment.employee());
                        employeeRole.setRole(assignment.role());

                        employeeRoleRepository.save(employeeRole);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                employeeId
                        );

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                roleId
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
    public void removeRoleFromUser(
            Integer targetEmployeeId,
            Integer roleId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                USER_ROLE_REMOVED_EVENT_CODE,
                actingEmployee,
                targetEmployeeId + ":" + roleId,
                "Remove role from user",
                Map.of(
                        "employeeId", targetEmployeeId,
                        "roleId", roleId
                )
        );

        try {
            RoleAssignment assignment = eventLogTrackingService.executeStep(
                    eventLogId,
                    "VALIDATE_USER_ROLE_REMOVAL",
                    "Validate role removal",
                    Map.of(
                            "employeeId", targetEmployeeId,
                            "roleId", roleId
                    ),
                    "USER_ROLE_REMOVAL_VALIDATION_FAILED",
                    () -> {
                        Employee targetEmployee =
                                employeeRepository.findById(targetEmployeeId)
                                        .orElseThrow(() -> new RuntimeException(
                                                "Employee not found " + targetEmployeeId
                                        ));

                        Role role = roleRepository.findById(roleId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Role not found " + roleId
                                ));

                        if(actingEmployee.getId().equals(targetEmployeeId)){
                            throw new IllegalStateException(
                                    "You cannot remove your own role."
                            );
                        }

                        if("GOD".equals(role.getCode())){
                            String username =
                                    currentEmployeeService.getCurrentUsername();

                            boolean actingUserIsGod =
                                    employeeRoleRepository.existsByUsernameAndRoleCode(username, "GOD");

                            if(!actingUserIsGod){
                                throw new IllegalStateException(
                                        "Only a GOD user can remove the GOD role"
                                );
                            }

                            long remainingGodUsers =
                                    employeeRoleRepository
                                            .countActiveGodUsersExcludingEmployee(
                                                    targetEmployeeId,
                                                    "GOD"
                                            );

                            if(remainingGodUsers < 1){
                                throw new IllegalStateException(
                                        "At least one active GOD user must remain"
                                );
                            }
                        }

                        EmployeeRoleId assignmentId = new EmployeeRoleId(targetEmployeeId, roleId);

                        if(!employeeRoleRepository.existsById(assignmentId)){
                            throw new IllegalStateException(
                                    "Employee does not have this role"
                            );
                        }

                        return new RoleAssignment(targetEmployee, role);
                    }
            );

            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "DELETE_USER_ROLE_ASSIGNMENT",
                    "Remove role from user",
                    Map.of(
                            "employeeId", targetEmployeeId,
                            "roleId", roleId
                    ),
                    "USER_ROLE_ASSIGNMENT_DELETE_FAILED",
                    () -> {
                        EmployeeRoleId assignmentId = new EmployeeRoleId(targetEmployeeId, roleId);

                        employeeRoleRepository.deleteById(assignmentId);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "EMPLOYEE",
                                targetEmployeeId
                        );

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                roleId
                        );
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private record RoleAssignment(
            Employee employee,
            Role role
    ){}
}
