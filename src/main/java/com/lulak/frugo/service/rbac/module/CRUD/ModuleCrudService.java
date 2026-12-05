package com.lulak.frugo.service.rbac.module.CRUD;

import com.lulak.frugo.dto.rbac.CRUD.ModuleCreateDto;
import com.lulak.frugo.dto.rbac.CRUD.PermissionCreateDto;
import com.lulak.frugo.model.auth.*;
import com.lulak.frugo.model.auth.Module;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.repository.rbac.ModuleRepository;
import com.lulak.frugo.repository.rbac.PermissionRepository;
import com.lulak.frugo.repository.rbac.RolePermissionRepository;
import com.lulak.frugo.repository.rbac.RoleRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ModuleCrudService {

    private static final String CREATE_MODULE_EVENT_LOG = "MODULE_CREATED";
    private static final String UPDATE_MODULE_EVENT_LOG = "MODULE_UPDATED";
    private static final String CREATE_PERMISSION_EVENT_LOG = "PERMISSION_CREATED";
    private static final String UPDATE_PERMISSION_EVENT_LOG = "PERMISSION_UPDATED";

    private final ModuleRepository moduleRepository;
    private final PermissionRepository permissionRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public ModuleCrudService(
            ModuleRepository moduleRepository,
            PermissionRepository permissionRepository,
            CurrentEmployeeService currentEmployeeService,
            EventLogTrackingService eventLogTrackingService,
            RoleRepository roleRepository,
            RolePermissionRepository rolePermissionRepository
    ){
        this.moduleRepository = moduleRepository;
        this.permissionRepository = permissionRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Transactional
    public Module createModule(
            ModuleCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_MODULE_EVENT_LOG,
                actingEmployee,
                null,
                "Create module",
                Map.of(
                        "code", dto.getModuleCode(),
                        "name", dto.getModuleName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_MODULE",
                    "Validate module data",
                    Map.of(
                            "code", dto.getModuleCode(),
                            "name", dto.getModuleName()
                    ),
                    "MODULE_VALIDATION_FAILED",
                    () -> {
                        if(moduleRepository.existsByCode(dto.getModuleCode())){
                            throw new RuntimeException("Module code already exists");
                        }
                        if(moduleRepository.existsByName(dto.getModuleName())){
                            throw new RuntimeException("Module name already exists");
                        }
                    }
            );

            Module module = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_MODULE",
                    "Create module",
                    Map.of(
                            "code", dto.getModuleCode(),
                            "name", dto.getModuleName()
                    ),
                    "MODULE_CREATION_FAILED",
                    () -> {
                        Module newModule = new Module();
                        applyModuleData(newModule, dto);

                        newModule = moduleRepository.save(newModule);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "MODULE",
                                newModule.getId()
                        );

                        return newModule;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return module;
        } catch (Exception e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Module updateModule(
            Integer moduleId,
            ModuleCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_MODULE_EVENT_LOG,
                actingEmployee,
                String.valueOf(moduleId),
                "Update module",
                Map.of(
                        "code", dto.getModuleCode(),
                        "name", dto.getModuleName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_MODULE",
                    "Validate module data",
                    Map.of(
                            "code", dto.getModuleCode(),
                            "name", dto.getModuleName()
                    ),
                    "MODULE_VALIDATION_FAILED",
                    () -> {
                        Module module = moduleRepository.findById(moduleId)
                                .orElseThrow(() -> new RuntimeException("Module not found " + moduleId));

                        if(!module.getCode().equals(dto.getModuleCode())
                                && moduleRepository.existsByCodeAndIdNot((dto.getModuleCode()), moduleId)){
                            throw new RuntimeException("Module code already exists");
                        }
                        if(!module.getName().equals(dto.getModuleName())
                                && moduleRepository.existsByNameAndIdNot((dto.getModuleName()), moduleId)){
                            throw new RuntimeException("Module name already exists");
                        }
                    }
            );

            Module module = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_MODULE",
                    "Update module",
                    Map.of(
                            "code", dto.getModuleCode(),
                            "name", dto.getModuleName()
                    ),
                    "MODULE_UPDATE_FAILED",
                    () -> {
                        Module existingModule = moduleRepository.findById(moduleId)
                                .orElseThrow(() -> new RuntimeException("Module not found " + moduleId));

                        applyModuleData(existingModule, dto);

                        existingModule = moduleRepository.save(existingModule);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "MODULE",
                                existingModule.getId()
                        );

                        return existingModule;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return module;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Permission createPermission(
            Integer moduleId,
            PermissionCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_PERMISSION_EVENT_LOG,
                actingEmployee,
                null,
                "Create permission",
                Map.of(
                        "code", dto.getPermissionCode(),
                        "name", dto.getPermissionName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_PERMISSION",
                    "Validate permission data",
                    Map.of(
                            "code", dto.getPermissionCode(),
                            "name", dto.getPermissionName()
                    ),
                    "PERMISSION_VALIDATION_FAILED",
                    () -> {
                        if(permissionRepository.existsByCode(dto.getPermissionCode())){
                            throw new RuntimeException("Permission code already exists");
                        }
                        if(permissionRepository.existsByName(dto.getPermissionName())){
                            throw new RuntimeException("Permission name already exists");
                        }
                    }
            );

            Permission permission = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_PERMISSION",
                    "Create permission",
                    Map.of(
                            "code", dto.getPermissionCode(),
                            "name", dto.getPermissionName()
                    ),
                    "PERMISSIONP_CREATION_FAILED",
                    () -> {
                        Module module = moduleRepository.findById(moduleId)
                                .orElseThrow(() -> new RuntimeException("Module not found"));

                        Permission newPermission = new Permission();
                        newPermission.setModule(module);
                        applyPermissionData(newPermission, dto);

                        newPermission = permissionRepository.save(newPermission);

                        Role godRole = assignPermissionToGodRole(newPermission);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PERMISSION",
                                newPermission.getId()
                        );
                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "ROLE",
                                godRole.getId()
                        );

                        return newPermission;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return permission;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Permission updatePermission(
            Integer permissionId,
            PermissionCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_PERMISSION_EVENT_LOG,
                actingEmployee,
                String.valueOf(permissionId),
                "Update permission",
                Map.of(
                        "permissionId", permissionId,
                        "code", dto.getPermissionCode(),
                        "name", dto.getPermissionName()
                )
        );

        try {
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "VALIDATE_PERMISSION",
                    "Validate permission data",
                    Map.of(
                            "permissionId", permissionId,
                            "code", dto.getPermissionCode(),
                            "name", dto.getPermissionName()
                    ),
                    "PERMISSION_VALIDATION_FAILED",
                    () -> {
                        Permission existingPermission = permissionRepository.findById(permissionId)
                                .orElseThrow(() -> new RuntimeException("Permission not found " + permissionId));

                        if(!existingPermission.getCode().equals(dto.getPermissionCode())
                                && permissionRepository.existsByCodeAndIdNot((dto.getPermissionCode()), permissionId)){
                            throw new RuntimeException("Permission code already exists");
                        }
                        if(!existingPermission.getName().equals(dto.getPermissionName())
                                && permissionRepository.existsByNameAndIdNot((dto.getPermissionName()), permissionId)){
                            throw new RuntimeException("Permission name already exists");
                        }
                    }
            );

            Permission permission = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_PERMISSION",
                    "Update permission",
                    Map.of(
                            "permissionId", permissionId,
                            "code", dto.getPermissionCode(),
                            "name", dto.getPermissionName()
                    ),
                    "PERMISSION_UPDATE_FAILED",
                    () -> {
                        Permission existingPermission = permissionRepository.findById(permissionId)
                                .orElseThrow(() -> new RuntimeException("Permission not found " + permissionId));

                        applyPermissionData(existingPermission, dto);

                        existingPermission = permissionRepository.save(existingPermission);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "PERMISSION",
                                existingPermission.getId()
                        );

                        return existingPermission;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return permission;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyModuleData(
            Module module,
            ModuleCreateDto dto
    ){
        module.setCode(dto.getModuleCode());
        module.setName(dto.getModuleName());
    }

    private void applyPermissionData(
            Permission permission,
            PermissionCreateDto dto
    ){
        permission.setCode(dto.getPermissionCode());
        permission.setName(dto.getPermissionName());
        permission.setDescription(dto.getPermissionDescription());
    }

    private Role assignPermissionToGodRole(Permission permission){
        Role godRole = roleRepository.findByCode("GOD")
                .orElseThrow(() -> new IllegalStateException(
                        "GOD role is not initialized"
                ));

        if(!rolePermissionRepository.existsByRole_IdAndPermission_Id(
                godRole.getId(),
                permission.getId()
        )){
            RolePermission assignment = new RolePermission();
            assignment.setId(new RolePermissionId(
                    godRole.getId(),
                    permission.getId()
            ));
            assignment.setRole(godRole);
            assignment.setPermission(permission);

            rolePermissionRepository.save(assignment);
        }
        return godRole;
    }
}
