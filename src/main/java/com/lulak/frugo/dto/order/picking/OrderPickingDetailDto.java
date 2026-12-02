package com.lulak.frugo.dto.order.picking;

import java.time.LocalDateTime;
import java.util.List;

public record OrderPickingDetailDto(
        Integer orderId,
        String orderNumber,
        String customerName,
        LocalDateTime createdAt,
        String orderStatusCode,
        Integer shipmentId,
        String shipmentNumber,
        String shipmentStatusCode,
        List<PickingTaskDto> tasks,
        List<PickingPalletDto> pallets
) {
}
