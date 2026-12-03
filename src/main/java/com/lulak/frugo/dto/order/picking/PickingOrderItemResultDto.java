package com.lulak.frugo.dto.order.picking;

public record PickingOrderItemResultDto(
        Integer orderId,
        Integer orderItemId,
        Integer pickedQuantity,
        Integer remainingQuantity,
        Integer palletId,
        String palletNumber,
        Integer pickedWarehouseItemId,
        String pickedEtiNumber,
        boolean allItemsPicked
) {
}
