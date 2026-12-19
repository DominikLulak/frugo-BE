package com.lulak.frugo.repository.product;

import com.lulak.frugo.dto.product.StockItemSearchPageDto;

public interface WarehouseItemSearchRepository {
    StockItemSearchPageDto search(String query, int page, int size);
}
