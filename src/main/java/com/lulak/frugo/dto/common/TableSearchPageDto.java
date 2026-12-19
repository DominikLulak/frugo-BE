package com.lulak.frugo.dto.common;

import java.util.List;

public record TableSearchPageDto<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) { }
