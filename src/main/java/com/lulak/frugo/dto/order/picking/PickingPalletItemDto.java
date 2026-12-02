package com.lulak.frugo.dto.order.picking;

public record PickingPalletItemDto(
        Integer warehouseItemId,
        String etiNumber,
        String productCode,
        String productName,
        Integer quantity
) {
}
