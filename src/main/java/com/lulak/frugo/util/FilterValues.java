package com.lulak.frugo.util;

public final class FilterValues {
    private FilterValues() { }

    public static String normalize(String value) {
        // Keep string query parameters typed as VARCHAR when Hibernate binds them.
        // Passing null into PostgreSQL predicates such as `:value IS NULL` can
        // otherwise be inferred as bytea and make LOWER/LIKE fail.
        return value == null ? "" : value.trim();
    }
}
