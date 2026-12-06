package com.lulak.frugo.dto.order.picking;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

public record PickingOrderItemRequestDto(
        @NotNull
        @Positive
        Integer orderItemId,

        @NotNull
        @Positive
        Integer quantity,

        @Positive
        Integer palletId
) {
}
