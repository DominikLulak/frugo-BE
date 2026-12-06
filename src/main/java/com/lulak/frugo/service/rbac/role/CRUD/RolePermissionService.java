package com.lulak.frugo.service.rbac.role.CRUD;

import com.lulak.frugo.model.auth.Permission;
import com.lulak.frugo.model.auth.Role;
import com.lulak.frugo.model.auth.RolePermission;
import com.lulak.frugo.model.auth.RolePermissionId;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.repository.rbac.PermissionRepository;
import com.lulak.frugo.repository.rbac.RolePermissionRepository;
import com.lulak.frugo.repository.rbac.RoleRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RolePermissionService {

    private static final String ROLE_PERMISSION_ADDED_EVENT_CODE  = "ROLE_PERMISSION_ADDED";
    private static final String ROLE_PERMISSION_REMOVED_EVENT_CODE  = "ROLE_PERMISSION_REMOVED";

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public RolePermissionService(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            RolePermissionRepository rolePermissionRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public void addPermissionRoRole(
            Integer roleId,
            Integer permissionId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                ROLE_PERMISSION_ADDED_EVENT_CODE ,
                actingEmployee,
                roleId + ":" + permissionId,
                "Add permission to role",
                Map.of(
                        "roleId", roleId,
                        "permissionId", permissionId
                )
        );

        try {
            PermissionAssignment assignment =
                eventLogTrackingService.executeStep(
                    eventLogId,
                    "VALIDATE_ROLE_PERMISSION_ASSIGNMENT",
                    "Validate permission assignment",
                    Map.of(
                            "roleId", roleId,
                            "permissionId", permissionId
                    ),
                    "ROLE_PERMISSION_ASSIGNMENT_VALIDATION_FAILED",
                    () -> {
                        Role role = roleRepository.findById(roleId)
                                .orElseThrow(() -> new RuntimeException("Role not found " + roleId));

                        if("GOD".equals(role.getCode())){
                            throw new IllegalStateException("GOD role permission cannot be edited!");
                        }

                        Permission permission = permissionRepository.findById(permissionId)
                                .orElseThrow(() -> new RuntimeException("Permission not found " + permissionId));

                        if(rolePermissionRepository.existsByRole_IdAndPermission_Id(roleId, permissionId)){
                            throw new RuntimeException("Permission already assigned to this role");
                        }

                        return new PermissionAssignment(role, permission);
                    }
            );

            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "CREATE_ROLE_PERMISSION_ASSIGNMENT",
                    "Add permission to role",
                    Map.of(
                            "roleId", roleId,
                            "permissionId", permissionId

                    ),
                    "ROLE_PERMISSION_ASSIGNMENT_CREATE_FAILED",
                    () -> {
                        RolePermission rolePermission = new RolePermission();

                        rolePermission.setId(new RolePermissionId(roleId, permissionId));
                        rolePermission.setRole(assignment.role);
                        rolePermission.setPermission(assignment.permission);

                        rolePermissionRepository.save(rolePermission);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                assignment.role().getId()
                        );

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PERMISSION",
                                assignment.permission().getId()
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
    public void removePermissionFromRole(
            Integer roleId,
            Integer permissionId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                ROLE_PERMISSION_REMOVED_EVENT_CODE ,
                actingEmployee,
                roleId + ":" + permissionId,
                "Remove permission from role",
                Map.of(
                        "roleId", roleId,
                        "permissionId", permissionId
                )
        );

        try {
            PermissionAssignment assignment =
                    eventLogTrackingService.executeStep(
                            eventLogId,
                            "VALIDATE_ROLE_PERMISSION_REMOVAL",
                            "Validate permission removal",
                            Map.of(
                                    "roleId", roleId,
                                    "permissionId", permissionId
                            ),
                            "ROLE_PERMISSION_REMOVAL_VALIDATION_FAILED",
                            () -> {
                                Role role = roleRepository.findById(roleId)
                                        .orElseThrow(() -> new RuntimeException("Role not found " + roleId));
                                if("GOD".equals(role.getCode())){
                                    throw new IllegalStateException("GOD role permission cannot be edited!");
                                }

                                Permission permission = permissionRepository.findById(permissionId)
                                        .orElseThrow(() -> new RuntimeException("Permission not found " + permissionId));

                                if(!rolePermissionRepository.existsByRole_IdAndPermission_Id(roleId, permissionId)){
                                    throw new RuntimeException("Permission is not assigned to this role");
                                }

                                return new PermissionAssignment(role, permission);
                            }
                    );

            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "DELETE_ROLE_PERMISSION_ASSIGNMENT",
                    "Delete permission from role",
                    Map.of(
                            "roleId", roleId,
                            "permissionId", permissionId
                    ),
                    "ROLE_PERMISSION_ASSIGNMENT_DELETE_FAILED",
                    () -> {
                        rolePermissionRepository.deleteByRole_IdAndPermission_Id(roleId, permissionId);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                assignment.role.getId()
                        );

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PERMISSION",
                                assignment.permission.getId()
                                );
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    public record PermissionAssignment(
            Role role,
            Permission permission
    ){}
}
