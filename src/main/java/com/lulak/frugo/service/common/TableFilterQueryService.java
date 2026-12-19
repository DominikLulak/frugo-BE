package com.lulak.frugo.service.common;

import org.springframework.stereotype.Service;

import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.Temporal;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TableFilterQueryService {
    private static final Pattern CLAUSE = Pattern.compile(
            "^([A-Za-z][A-Za-z0-9_]*)\\s+(startsWith|notContains|contains|in|!=|>=|<=|=|>|<)\\s+(.+)$",
            Pattern.CASE_INSENSITIVE
    );

    public <T> List<T> filter(List<T> rows, String query) {
        if (query == null || query.isBlank()) return rows;
        if (query.length() > 4000) throw new IllegalArgumentException("Filtrační dotaz je příliš dlouhý.");
        if (rows.isEmpty()) return rows;
        List<Condition> conditions = parse(rows.get(0).getClass(), query);
        return rows.stream().filter(row -> conditions.stream().allMatch(condition -> matches(row, condition))).toList();
    }

    private List<Condition> parse(Class<?> dtoType, String query) {
        List<String> clauses = splitAnd(query);
        if (clauses.size() > 20) throw new IllegalArgumentException("Filtr může obsahovat nejvýše 20 podmínek.");
        Set<String> used = new HashSet<>();
        List<Condition> result = new ArrayList<>();
        for (String clause : clauses) {
            Matcher matcher = CLAUSE.matcher(clause);
            if (!matcher.matches()) throw new IllegalArgumentException("Neplatná podmínka filtru: " + clause);
            String field = matcher.group(1);
            if (!hasProperty(dtoType, field)) throw new IllegalArgumentException("Neznámý sloupec filtru: " + field);
            if (!used.add(field)) throw new IllegalArgumentException("Sloupec " + field + " je uveden vícekrát.");
            String operator = matcher.group(2).toLowerCase(Locale.ROOT);
            List<String> values = parseValues(matcher.group(3).trim(), operator.equals("in"));
            if (values.isEmpty() || values.size() > 100) throw new IllegalArgumentException("Seznam musí obsahovat 1 až 100 hodnot.");
            result.add(new Condition(field, operator, values));
        }
        return result;
    }

    private boolean hasProperty(Class<?> type, String name) {
        try {
            for (var descriptor : Introspector.getBeanInfo(type).getPropertyDescriptors()) {
                if (descriptor.getName().equals(name) && descriptor.getReadMethod() != null) return true;
            }
        } catch (Exception ignored) { }
        try { type.getDeclaredField(name); return true; } catch (NoSuchFieldException ignored) { }
        try { type.getMethod(name); return true; } catch (NoSuchMethodException ignored) { }
        return false;
    }

    private Object property(Object target, String name) {
        try {
            String capitalized = Introspector.decapitalize(name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1));
            for (Method method : target.getClass().getMethods()) {
                if ((method.getName().equals("get" + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1))
                        || method.getName().equals("is" + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1))
                        || method.getName().equals(name) || method.getName().equals("get" + capitalized))
                        && method.getParameterCount() == 0) return method.invoke(target);
            }
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Sloupec filtru nelze přečíst: " + name);
        }
    }

    private boolean matches(Object row, Condition condition) {
        Object raw = property(row, condition.field());
        String operator = condition.operator();
        if (operator.equals("in")) return condition.values().stream().anyMatch(value -> compare(raw, value) == 0);
        String expected = condition.values().get(0);
        if (raw == null) return operator.equals("notcontains");
        if (raw instanceof CharSequence || raw instanceof Enum<?>) {
            String actual = raw.toString().toLowerCase(Locale.ROOT);
            String value = expected.toLowerCase(Locale.ROOT);
            return switch (operator) {
                case "contains" -> actual.contains(value);
                case "notcontains" -> !actual.contains(value);
                case "startswith" -> actual.startsWith(value);
                case "=" -> actual.equals(value);
                case "!=" -> !actual.equals(value);
                default -> throw new IllegalArgumentException("Operátor " + operator + " není platný pro text.");
            };
        }
        int compared = compare(raw, expected);
        return switch (operator) {
            case "=" -> compared == 0;
            case "!=" -> compared != 0;
            case ">" -> compared > 0;
            case ">=" -> compared >= 0;
            case "<" -> compared < 0;
            case "<=" -> compared <= 0;
            default -> throw new IllegalArgumentException("Operátor " + operator + " není platný pro tento sloupec.");
        };
    }

    private int compare(Object actual, String expected) {
        if (actual == null) return -1;
        if (actual instanceof Number number) {
            try { return new BigDecimal(number.toString()).compareTo(new BigDecimal(expected)); }
            catch (NumberFormatException ex) { throw new IllegalArgumentException("Číselný filtr obsahuje neplatnou hodnotu."); }
        }
        if (actual instanceof Boolean bool) {
            if (!expected.equals("true") && !expected.equals("false")) throw new IllegalArgumentException("Boolean filtr může obsahovat pouze true nebo false.");
            return Boolean.compare(bool, Boolean.parseBoolean(expected));
        }
        if (actual instanceof LocalDate date) {
            try { return date.compareTo(LocalDate.parse(expected)); }
            catch (DateTimeParseException ex) { throw new IllegalArgumentException("Datum musí být ve formátu YYYY-MM-DD."); }
        }
        if (actual instanceof LocalDateTime dateTime) {
            try {
                if (expected.length() == 10) return dateTime.toLocalDate().compareTo(LocalDate.parse(expected));
                return dateTime.compareTo(LocalDateTime.parse(expected));
            } catch (DateTimeParseException ex) { throw new IllegalArgumentException("Datum musí být ve formátu YYYY-MM-DD."); }
        }
        if (actual instanceof Temporal) return actual.toString().compareTo(expected);
        return actual.toString().compareToIgnoreCase(expected);
    }

    private List<String> parseValues(String raw, boolean list) {
        if (!list) return List.of(parseValue(raw));
        if (!raw.startsWith("[") || !raw.endsWith("]")) throw new IllegalArgumentException("Operátor in vyžaduje seznam v hranatých závorkách.");
        String content = raw.substring(1, raw.length() - 1).trim();
        if (content.isEmpty()) return List.of();
        List<String> result = new ArrayList<>(); int start = 0; boolean quoted = false; boolean escaped = false;
        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (quoted) { if (escaped) escaped = false; else if (ch == '\\') escaped = true; else if (ch == '"') quoted = false; }
            else if (ch == '"') quoted = true;
            else if (ch == ',') { result.add(parseValue(content.substring(start, i).trim())); start = i + 1; }
        }
        if (quoted || escaped) throw new IllegalArgumentException("Text v seznamu nemá uzavírací uvozovku.");
        result.add(parseValue(content.substring(start).trim()));
        return result;
    }

    private String parseValue(String raw) {
        if (raw.startsWith("\"")) {
            if (raw.length() < 2 || raw.charAt(raw.length() - 1) != '"') throw new IllegalArgumentException("Text nemá uzavírací uvozovku.");
            StringBuilder value = new StringBuilder();
            for (int i = 1; i < raw.length() - 1; i++) {
                char ch = raw.charAt(i);
                if (ch == '"') throw new IllegalArgumentException("Text obsahuje neescapovanou uvozovku.");
                if (ch != '\\') { value.append(ch); continue; }
                if (++i >= raw.length() - 1) throw new IllegalArgumentException("Neplatná escape sekvence v textu.");
                char escaped = raw.charAt(i);
                switch (escaped) {
                    case '"', '\\', '/' -> value.append(escaped);
                    case 'b' -> value.append('\b');
                    case 'f' -> value.append('\f');
                    case 'n' -> value.append('\n');
                    case 'r' -> value.append('\r');
                    case 't' -> value.append('\t');
                    case 'u' -> {
                        if (i + 4 >= raw.length()) throw new IllegalArgumentException("Neplatná unicode escape sekvence.");
                        try { value.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16)); }
                        catch (NumberFormatException ex) { throw new IllegalArgumentException("Neplatná unicode escape sekvence."); }
                        i += 4;
                    }
                    default -> throw new IllegalArgumentException("Neplatná escape sekvence v textu.");
                }
            }
            return value.toString();
        }
        if (raw.equals("true") || raw.equals("false") || raw.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) return raw;
        throw new IllegalArgumentException("Textovou hodnotu zapište do uvozovek.");
    }

    private List<String> splitAnd(String query) {
        List<String> parts = new ArrayList<>(); int start = 0; boolean quoted = false; boolean escaped = false; int depth = 0;
        for (int i = 0; i < query.length(); i++) {
            char ch = query.charAt(i);
            if (quoted) { if (escaped) escaped = false; else if (ch == '\\') escaped = true; else if (ch == '"') quoted = false; continue; }
            if (ch == '"') quoted = true;
            else if (ch == '[') depth++;
            else if (ch == ']') depth--;
            else if (depth == 0 && query.regionMatches(true, i, "AND", 0, 3)
                    && (i == 0 || Character.isWhitespace(query.charAt(i - 1)))
                    && (i + 3 == query.length() || Character.isWhitespace(query.charAt(i + 3)))) {
                parts.add(query.substring(start, i).trim()); start = i + 3; i += 2;
            }
            if (depth < 0) throw new IllegalArgumentException("Ve filtru je neuzavřený seznam.");
        }
        if (quoted || depth != 0) throw new IllegalArgumentException("Ve filtru chybí uzavírací uvozovka nebo závorka.");
        String last = query.substring(start).trim(); if (!last.isEmpty()) parts.add(last);
        return parts;
    }

    private record Condition(String field, String operator, List<String> values) { }
}
