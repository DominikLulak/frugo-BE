package com.lulak.frugo.service.rbac.role.CRUD;

import com.lulak.frugo.dto.rbac.CRUD.RoleCreateDto;
import com.lulak.frugo.model.auth.Role;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.repository.rbac.RoleRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RoleCrudService {

    private static final String CREATE_ROLE_EVENT_LOG = "ROLE_CREATED";
    private static final String UPDATE_ROLE_EVENT_LOG = "ROLE_UPDATED";

    private final RoleRepository roleRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public RoleCrudService(
            RoleRepository roleRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.roleRepository = roleRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Role createRole(
            RoleCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_ROLE_EVENT_LOG,
                actingEmployee,
                null,
                "Create role",
                Map.of(
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_ROLE",
                    "Validate role data",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "ROLE_VALIDATION_FAILED",
                    () -> {
                        if(roleRepository.existsByCode(dto.getCode())){
                            throw new RuntimeException("Role code already exists.");
                        }
                        if(roleRepository.existsByName(dto.getName())){
                            throw new RuntimeException("Role name already exists.");
                        }
                    }
            );

            Role role = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_ROLE",
                    "Create role",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "ROLE_CREATION_FAILED",
                    () -> {
                        Role newRole = new Role();
                        applyRoleData(newRole, dto);

                        newRole = roleRepository.save(newRole);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                newRole.getId()
                        );

                        return newRole;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return role;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Role updateRole(
            Integer roleId,
            RoleCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_ROLE_EVENT_LOG,
                actingEmployee,
                String.valueOf(roleId),
                "Update role",
                Map.of(
                        "roleId", roleId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_ROLE",
                    "Validate role data",
                    Map.of(
                            "roleId", roleId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "ROLE_VALIDATION_FAILED",
                    () -> {
                        Role role = roleRepository.findById(roleId)
                                .orElseThrow(() -> new RuntimeException("Role not found " + roleId));

                        if(!role.getCode().equals(dto.getCode())
                                && roleRepository.existsByCodeAndIdNot((dto.getCode()), roleId)){
                            throw new RuntimeException("Role code already exists");
                        }
                        if(!role.getName().equals(dto.getName())
                                && roleRepository.existsByNameAndIdNot((dto.getName()), roleId)){
                            throw new RuntimeException("Role name already exists");
                        }
                        if(dto.getCode().equals("GOD")){
                            throw new RuntimeException("Cannot edit GOD role!!");
                        }
                    }
            );

            Role role = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_ROLE",
                    "Update role",
                    Map.of(
                            "roleId", roleId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "ROLE_UPDATE_FAILED",
                    () -> {
                        Role existingRole = roleRepository.findById(roleId)
                                .orElseThrow(() -> new RuntimeException("Role not found " + roleId));

                        applyRoleData(existingRole, dto);

                        existingRole = roleRepository.save(existingRole);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                existingRole.getId()
                        );

                        return existingRole;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return role;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyRoleData(
            Role role,
            RoleCreateDto dto
    ){
        role.setCode(dto.getCode());
        role.setName(dto.getName());
    }
}
