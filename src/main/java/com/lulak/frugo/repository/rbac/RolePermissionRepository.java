package com.lulak.frugo.repository.rbac;

import com.lulak.frugo.model.auth.RolePermission;
import com.lulak.frugo.model.auth.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    List<RolePermission> findAllByRole_Id(Integer roleId);

    boolean existsByRole_IdAndPermission_Id(
            Integer roleId,
            Integer permissionId
    );
}
