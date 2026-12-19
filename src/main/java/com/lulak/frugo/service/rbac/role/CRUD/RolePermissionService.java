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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RolePermissionService {

    private static final String ROLE_PERMISSIONS_UPDATED_EVENT_CODE =
            "ROLE_PERMISSIONS_UPDATED";

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public RolePermissionService(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            RolePermissionRepository rolePermissionRepository,
            CurrentEmployeeService currentEmployeeService,
            EventLogTrackingService eventLogTrackingService
    ) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public void updateRolePermissions(
            Integer roleId,
            List<Integer> permissionIds
    ) {
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();
        List<Integer> requestedIds = permissionIds == null
                ? List.of()
                : new ArrayList<>(permissionIds);

        Long eventLogId = eventLogTrackingService.startEvent(
                ROLE_PERMISSIONS_UPDATED_EVENT_CODE,
                actingEmployee,
                roleId + ":permissions",
                "Update role permissions",
                Map.of(
                        "roleId", roleId,
                        "permissionIds", requestedIds,
                        "permissionCount", requestedIds.size()
                )
        );

        try {
            PermissionChanges changes = eventLogTrackingService.executeStep(
                    eventLogId,
                    "VALIDATE_ROLE_PERMISSION_UPDATE",
                    "Validate the selected role permissions",
                    Map.of(
                            "roleId", roleId,
                            "permissionIds", requestedIds
                    ),
                    "ROLE_PERMISSION_UPDATE_VALIDATION_FAILED",
                    () -> validatePermissionChanges(roleId, requestedIds)
            );

            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "SAVE_ROLE_PERMISSION_UPDATE",
                    "Apply role permission changes",
                    Map.of(
                            "roleId", roleId,
                            "addedPermissionIds", changes.toAdd().stream()
                                    .map(Permission::getId)
                                    .toList(),
                            "removedPermissionIds", changes.toRemove().stream()
                                    .map(assignment ->
                                            assignment.getPermission().getId()
                                    )
                                    .toList()
                    ),
                    "ROLE_PERMISSION_UPDATE_FAILED",
                    () -> applyPermissionChanges(eventLogId, changes)
            );

            eventLogTrackingService.completeEvent(eventLogId);
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private PermissionChanges validatePermissionChanges(
            Integer roleId,
            List<Integer> requestedIds
    ) {
        if (requestedIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException(
                    "Permission IDs must be positive numbers"
            );
        }

        Set<Integer> requestedIdSet = new HashSet<>(requestedIds);
        if (requestedIdSet.size() != requestedIds.size()) {
            throw new IllegalArgumentException(
                    "Duplicate permission IDs were submitted"
            );
        }

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Role not found: " + roleId
                ));

        if ("GOD".equals(role.getCode())) {
            throw new IllegalStateException(
                    "GOD role permissions cannot be edited"
            );
        }

        List<Permission> requestedPermissions =
                permissionRepository.findAllById(requestedIds);
        Set<Integer> foundIds = requestedPermissions.stream()
                .map(Permission::getId)
                .collect(Collectors.toSet());

        if (!foundIds.equals(requestedIdSet)) {
            throw new IllegalArgumentException(
                    "One or more permissions were not found"
            );
        }

        List<RolePermission> currentAssignments =
                rolePermissionRepository.findAllByRole_Id(roleId);
        Set<Integer> currentPermissionIds = currentAssignments.stream()
                .map(assignment -> assignment.getPermission().getId())
                .collect(Collectors.toSet());

        List<Permission> toAdd = requestedPermissions.stream()
                .filter(permission ->
                        !currentPermissionIds.contains(permission.getId())
                )
                .toList();

        List<RolePermission> toRemove = currentAssignments.stream()
                .filter(assignment ->
                        !requestedIdSet.contains(
                                assignment.getPermission().getId()
                        )
                )
                .toList();

        return new PermissionChanges(role, toAdd, toRemove);
    }

    private void applyPermissionChanges(
            Long eventLogId,
            PermissionChanges changes
    ) {
        List<RolePermission> assignmentsToAdd = changes.toAdd().stream()
                .map(permission -> {
                    RolePermission assignment = new RolePermission();
                    assignment.setId(new RolePermissionId(
                            changes.role().getId(),
                            permission.getId()
                    ));
                    assignment.setRole(changes.role());
                    assignment.setPermission(permission);
                    return assignment;
                })
                .toList();

        rolePermissionRepository.saveAll(assignmentsToAdd);
        rolePermissionRepository.deleteAll(changes.toRemove());

        eventLogTrackingService.addEntity(
                eventLogId,
                "ROLE",
                changes.role().getId()
        );

        changes.toAdd().forEach(permission ->
                eventLogTrackingService.addEntity(
                        eventLogId,
                        "PERMISSION",
                        permission.getId()
                )
        );

        changes.toRemove().forEach(assignment ->
                eventLogTrackingService.addEntity(
                        eventLogId,
                        "PERMISSION",
                        assignment.getPermission().getId()
                )
        );
    }

    private record PermissionChanges(
            Role role,
            List<Permission> toAdd,
            List<RolePermission> toRemove
    ) {
    }
}
