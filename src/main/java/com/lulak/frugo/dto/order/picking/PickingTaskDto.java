package com.lulak.frugo.dto.order.picking;

public record PickingTaskDto(
        Integer orderItemId,
        Integer warehouseItemId,
        String etiNumber,
        Integer warehouseItemQuantity,
        Integer productId,
        String productCode,
        String productName,
        String categoryCode,
        String warehouseCode,
        String sectorCode,
        String locationCode,
        Integer aisle,
        Integer rack,
        Integer level,
        Integer position,
        Integer allocatedQuantity,
        Integer pickedQuantity,
        Integer remainingQuantity,
        Integer quantityPerPackage
) {
}
