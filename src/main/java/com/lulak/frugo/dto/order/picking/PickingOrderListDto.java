package com.lulak.frugo.dto.order.picking;

import java.time.LocalDateTime;

public record PickingOrderListDto(
        Integer orderId,
        String orderNumber,
        String customerName,
        LocalDateTime createdAt,
        Integer remainingLineCount,
        Integer totalRemainingQuantity
){}
