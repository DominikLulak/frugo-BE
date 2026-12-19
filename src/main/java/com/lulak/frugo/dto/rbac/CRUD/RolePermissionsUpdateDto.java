package com.lulak.frugo.dto.rbac.CRUD;

import java.util.List;

public record RolePermissionsUpdateDto(
        List<Integer> permissionIds
) {
}
