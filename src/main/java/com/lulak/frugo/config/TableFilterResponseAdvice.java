package com.lulak.frugo.config;

import com.lulak.frugo.service.common.TableFilterQueryService;
import com.lulak.frugo.dto.common.TableSearchPageDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class TableFilterResponseAdvice implements ResponseBodyAdvice<Object> {
    private final TableFilterQueryService filterService;
    private final HttpServletRequest servletRequest;

    public TableFilterResponseAdvice(TableFilterQueryService filterService, HttpServletRequest servletRequest) {
        this.filterService = filterService;
        this.servletRequest = servletRequest;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (!"true".equalsIgnoreCase(servletRequest.getParameter("tableSearch"))
                || !(body instanceof List<?> rows)) return body;
        String query = servletRequest.getParameter("filterQuery");
        int page = parseIntegerParameter("page", 0);
        int size = parseIntegerParameter("size", 20);
        if (page < 0 || size < 1 || size > 100 || page > Integer.MAX_VALUE / size) {
            throw new IllegalArgumentException("Neplatné stránkování.");
        }
        List<?> filteredRows = filterService.filter(rows, query);
        long total = filteredRows.size();
        int from = Math.min(page * size, filteredRows.size());
        int to = Math.min(from + size, filteredRows.size());
        return new TableSearchPageDto<>(filteredRows.subList(from, to), page, size,
                total, (int) Math.ceil((double) total / size));
    }

    private int parseIntegerParameter(String name, int defaultValue) {
        String value = servletRequest.getParameter(name);
        if (value == null || value.isBlank()) return defaultValue;
        try { return Integer.parseInt(value); }
        catch (NumberFormatException exception) { throw new IllegalArgumentException("Neplatné stránkování."); }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidFilter(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }
}
