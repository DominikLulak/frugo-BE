package com.lulak.frugo.dto.product;

import java.util.List;

public record StockItemSearchPageDto(
        List<AdminWarehouseItemListDto> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
