package com.lulak.frugo.dto.product;

public record StockItemSearchRequestDto(String query, Integer page, Integer size) {
}
