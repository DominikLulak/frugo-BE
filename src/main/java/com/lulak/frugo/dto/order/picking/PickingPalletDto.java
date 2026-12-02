package com.lulak.frugo.dto.order.picking;

import java.util.List;

public record PickingPalletDto(
        Integer palletId,
        String palletNumber,
        boolean closed,
        String locationPath,
        List<PickingPalletItemDto> items
) {
}
