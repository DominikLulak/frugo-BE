package com.lulak.frugo.repository.product;

import com.lulak.frugo.dto.product.AdminWarehouseItemListDto;
import com.lulak.frugo.dto.product.StockItemSearchPageDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Repository
public class WarehouseItemSearchRepositoryImpl implements WarehouseItemSearchRepository {
    private static final String FROM = """
            FROM WarehouseItem w
            JOIN w.product p JOIN p.productType pt JOIN pt.category c
            JOIN w.location l JOIN l.sector s JOIN s.warehouse wh
            LEFT JOIN PalletWarehouseItem pwi ON pwi.warehouseItem.id = w.id
            LEFT JOIN pwi.pallet pallet
            """;
    private static final Pattern CLAUSE = Pattern.compile(
            "^([A-Za-z][A-Za-z0-9_]*)\\s+(startsWith|notContains|contains|in|!=|>=|<=|=|>|<)\\s+(.+)$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Map<String, Field> FIELDS = Map.ofEntries(
            Map.entry("categoryCode", new Field("c.code", Type.TEXT)),
            Map.entry("productType", new Field("pt.name", Type.TEXT)),
            Map.entry("productName", new Field("p.name", Type.TEXT)),
            Map.entry("productCode", new Field("p.productCode", Type.TEXT)),
            Map.entry("palletNumber", new Field("pallet.palletNumber", Type.TEXT)),
            Map.entry("etiNumber", new Field("w.etiNumber", Type.TEXT)),
            Map.entry("quantity", new Field("w.quantity", Type.NUMBER)),
            Map.entry("allocatedQuantity", new Field("w.allocatedQuantity", Type.NUMBER)),
            Map.entry("availableQuantity", new Field("(w.quantity - w.allocatedQuantity)", Type.NUMBER)),
            Map.entry("expirationDate", new Field("w.expirationDate", Type.DATE)),
            Map.entry("warehouseCode", new Field("wh.code", Type.TEXT)),
            Map.entry("locationCode", new Field("l.code", Type.TEXT)),
            Map.entry("terminal", new Field("l.terminal", Type.BOOLEAN))
    );

    private final EntityManager entityManager;

    public WarehouseItemSearchRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public StockItemSearchPageDto search(String query, int page, int size) {
        if (size < 1 || size > 100 || page < 0 || page > Integer.MAX_VALUE / size)
            throw new IllegalArgumentException("Neplatné stránkování.");
        List<Filter> filters = parse(query == null ? "" : query);
        String where = filters.isEmpty() ? "" : " WHERE " + String.join(" AND ", filters.stream().map(Filter::expression).toList());

        Query countQuery = entityManager.createQuery("SELECT COUNT(w.id) " + FROM + where);
        bind(countQuery, filters);
        long total = (long) countQuery.getSingleResult();

        Query dataQuery = entityManager.createQuery("""
                SELECT new com.lulak.frugo.dto.product.AdminWarehouseItemListDto(
                    w.id, c.code, pt.name, p.name, p.productCode, pallet.palletNumber,
                    w.etiNumber, w.quantity, w.allocatedQuantity,
                    (w.quantity - w.allocatedQuantity), w.expirationDate, wh.code, l.code, l.terminal
                )
                """ + FROM + where + " ORDER BY w.id");
        bind(dataQuery, filters);
        dataQuery.setFirstResult(page * size);
        dataQuery.setMaxResults(size);
        @SuppressWarnings("unchecked")
        List<AdminWarehouseItemListDto> rows = dataQuery.getResultList();
        return new StockItemSearchPageDto(rows, page, size, total, (int) Math.ceil((double) total / size));
    }

    private List<Filter> parse(String query) {
        if (query.length() > 4000) throw new IllegalArgumentException("Filtrační dotaz je příliš dlouhý.");
        List<String> clauses = splitAnd(query);
        if (clauses.size() > 20) throw new IllegalArgumentException("Filtr může obsahovat nejvýše 20 podmínek.");
        List<Filter> filters = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (String clause : clauses) {
            Matcher matcher = CLAUSE.matcher(clause);
            if (!matcher.matches()) throw new IllegalArgumentException("Neplatná podmínka filtru: " + clause);
            String name = matcher.group(1);
            Field field = FIELDS.get(name);
            if (field == null) throw new IllegalArgumentException("Neznámý sloupec filtru: " + name);
            if (!used.add(name)) throw new IllegalArgumentException("Sloupec " + name + " je uveden vícekrát.");
            String operator = matcher.group(2);
            List<?> values = values(matcher.group(3).trim(), operator, field.type());
            String parameter = "filter" + filters.size();
            filters.add(new Filter(field, operator, parameter, values));
        }
        return filters;
    }

    private List<?> values(String raw, String operator, Type type) {
        try {
            List<?> rawValues;
            if (operator.equalsIgnoreCase("in")) {
                rawValues = parseJsonArray(raw);
            } else rawValues = Collections.singletonList(parseJsonValue(raw));
            if (rawValues.isEmpty() || rawValues.size() > 100) throw new IllegalArgumentException("Seznam musí obsahovat 1 až 100 hodnot.");
            List<Object> converted = new ArrayList<>();
            for (Object value : rawValues) {
                if (type == Type.TEXT && value instanceof String text) converted.add(text.toLowerCase(Locale.ROOT));
                else if (type == Type.NUMBER && value instanceof Number number) {
                    try { converted.add(new java.math.BigDecimal(number.toString()).intValueExact()); }
                    catch (ArithmeticException ex) { throw new IllegalArgumentException("Množství musí být celé číslo."); }
                }
                else if (type == Type.BOOLEAN && value instanceof Boolean bool) converted.add(bool);
                else if (type == Type.DATE && value instanceof String text) converted.add(LocalDate.parse(text));
                else throw new IllegalArgumentException("Hodnota neodpovídá typu sloupce.");
            }
            String op = operator.toLowerCase(Locale.ROOT);
            boolean valid = switch (type) {
                case TEXT -> Set.of("contains", "notcontains", "startswith", "=", "!=", "in").contains(op);
                case NUMBER, DATE -> Set.of("=", "!=", ">", ">=", "<", "<=", "in").contains(op);
                case BOOLEAN -> Set.of("=", "!=", "in").contains(op);
            };
            if (!valid) throw new IllegalArgumentException("Tento operátor nelze pro daný sloupec použít.");
            return converted;
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Datum musí být ve formátu YYYY-MM-DD.");
        } catch (IllegalArgumentException ex) {
            throw ex;
        }
    }

    private List<Object> parseJsonArray(String raw) {
        if (raw.length() < 2 || raw.charAt(0) != '[' || raw.charAt(raw.length() - 1) != ']') {
            throw new IllegalArgumentException("Operátor in vyžaduje seznam v hranatých závorkách.");
        }
        String content = raw.substring(1, raw.length() - 1).trim();
        if (content.isEmpty()) return List.of();

        List<Object> result = new ArrayList<>();
        int start = 0;
        boolean quoted = false;
        boolean escaped = false;
        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (quoted) {
                if (escaped) escaped = false;
                else if (ch == '\\') escaped = true;
                else if (ch == '"') quoted = false;
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == ',') {
                result.add(parseJsonValue(content.substring(start, i).trim()));
                start = i + 1;
            } else if (ch == '[' || ch == ']') {
                throw new IllegalArgumentException("V seznamu filtru jsou povoleny pouze jednoduché hodnoty.");
            }
        }
        if (quoted || escaped) throw new IllegalArgumentException("Text v seznamu nemá uzavírací uvozovku.");
        result.add(parseJsonValue(content.substring(start).trim()));
        return result;
    }

    private Object parseJsonValue(String raw) {
        if (raw.isEmpty()) throw new IllegalArgumentException("Hodnota filtru je prázdná.");
        if (raw.charAt(0) == '"') return parseJsonString(raw);
        if (raw.equals("true")) return true;
        if (raw.equals("false")) return false;
        if (raw.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) {
            try {
                return new java.math.BigDecimal(raw);
            } catch (NumberFormatException ignored) {
                throw new IllegalArgumentException("Číselná hodnota filtru není platná.");
            }
        }
        throw new IllegalArgumentException("Hodnota filtru nemá platný formát.");
    }

    private String parseJsonString(String raw) {
        if (raw.length() < 2 || raw.charAt(raw.length() - 1) != '"') {
            throw new IllegalArgumentException("Textová hodnota nemá uzavírací uvozovku.");
        }
        StringBuilder result = new StringBuilder();
        for (int i = 1; i < raw.length() - 1; i++) {
            char ch = raw.charAt(i);
            if (ch == '"') throw new IllegalArgumentException("Textová hodnota obsahuje neescapovanou uvozovku.");
            if (ch != '\\') {
                result.append(ch);
                continue;
            }
            if (++i >= raw.length() - 1) throw new IllegalArgumentException("Neplatná escape sekvence v textu.");
            char escaped = raw.charAt(i);
            switch (escaped) {
                case '"', '\\', '/' -> result.append(escaped);
                case 'b' -> result.append('\b');
                case 'f' -> result.append('\f');
                case 'n' -> result.append('\n');
                case 'r' -> result.append('\r');
                case 't' -> result.append('\t');
                case 'u' -> {
                    if (i + 4 >= raw.length()) throw new IllegalArgumentException("Neplatná unicode escape sekvence.");
                    String hex = raw.substring(i + 1, i + 5);
                    try {
                        result.append((char) Integer.parseInt(hex, 16));
                    } catch (NumberFormatException ex) {
                        throw new IllegalArgumentException("Neplatná unicode escape sekvence.");
                    }
                    i += 4;
                }
                default -> throw new IllegalArgumentException("Neplatná escape sekvence v textu.");
            }
        }
        return result.toString();
    }

    private void bind(Query query, List<Filter> filters) {
        for (Filter filter : filters) {
            String operator = filter.operator().toLowerCase(Locale.ROOT);
            Object value = filter.values().get(0);
            if (operator.equals("in")) query.setParameter(filter.parameter(), filter.values());
            else if (filter.field().type() == Type.TEXT) {
                String text = (String) value;
                if (operator.equals("contains") || operator.equals("notcontains")) text = "%" + text + "%";
                if (operator.equals("startswith")) text += "%";
                query.setParameter(filter.parameter(), text);
            } else query.setParameter(filter.parameter(), value);
        }
    }

    private List<String> splitAnd(String query) {
        List<String> result = new ArrayList<>();
        boolean quoted = false, escaped = false;
        int depth = 0, start = 0;
        for (int i = 0; i < query.length(); i++) {
            char ch = query.charAt(i);
            if (quoted) {
                if (escaped) escaped = false;
                else if (ch == '\\') escaped = true;
                else if (ch == '"') quoted = false;
                continue;
            }
            if (ch == '"') quoted = true;
            else if (ch == '[') depth++;
            else if (ch == ']') depth--;
            else if (depth == 0 && i + 3 <= query.length() && query.regionMatches(true, i, "AND", 0, 3)
                    && (i == 0 || Character.isWhitespace(query.charAt(i - 1)))
                    && (i + 3 == query.length() || Character.isWhitespace(query.charAt(i + 3)))) {
                result.add(query.substring(start, i).trim());
                start = i + 3;
                i += 2;
            }
            if (depth < 0) throw new IllegalArgumentException("Ve filtru je neuzavřený seznam.");
        }
        if (quoted || depth != 0) throw new IllegalArgumentException("Ve filtru chybí uzavírací uvozovka nebo závorka.");
        String last = query.substring(start).trim();
        if (!last.isEmpty()) result.add(last);
        return result;
    }

    private enum Type { TEXT, NUMBER, DATE, BOOLEAN }
    private record Field(String path, Type type) { }
    private record Filter(Field field, String operator, String parameter, List<?> values) {
        String expression() {
            String op = operator.toLowerCase(Locale.ROOT);
            if (op.equals("in")) {
                String path = field.type() == Type.TEXT
                        ? "LOWER(COALESCE(" + field.path() + ", ''))" : field.path();
                return path + " IN :" + parameter;
            }
            if (field.type() == Type.TEXT) {
                String lower = "LOWER(COALESCE(" + field.path() + ", ''))";
                return switch (op) {
                    case "contains", "startswith" -> lower + " LIKE :" + parameter;
                    case "notcontains" -> lower + " NOT LIKE :" + parameter;
                    default -> lower + (op.equals("!=") ? " <> :" : " = :") + parameter;
                };
            }
            return field.path() + " " + (op.equals("!=") ? "<>" : op) + " :" + parameter;
        }
    }
}
