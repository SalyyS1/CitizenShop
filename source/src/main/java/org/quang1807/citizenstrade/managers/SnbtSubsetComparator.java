package org.quang1807.citizenstrade.managers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Compares hidden item data from Bukkit's SNBT snapshots. */
public final class SnbtSubsetComparator {
    private SnbtSubsetComparator() {
    }

    static boolean requiredIsSubset(String requiredSnbt, String playerSnbt, Set<String> ignoredTopLevelKeys) {
        return firstDifference(requiredSnbt, playerSnbt, ignoredTopLevelKeys) == null;
    }

    static String firstDifference(String requiredSnbt, String playerSnbt, Set<String> ignoredTopLevelKeys) {
        Map<?, ?> required = parseCompound(requiredSnbt);
        Map<?, ?> player = parseCompound(playerSnbt);
        for (Map.Entry<?, ?> entry : required.entrySet()) {
            String key = (String) entry.getKey();
            if (ignoredTopLevelKeys.contains(key)) continue;
            Object expected = entry.getValue();
            Object actual = player.get(key);
            String diff;
            if ("minecraft:attribute_modifiers".equals(key) || "AttributeModifiers".equals(key)) {
                diff = attributeDifference(key, withoutZeroModifiers(expected), withoutZeroModifiers(actual));
            } else {
                if ("display".equals(key) && expected instanceof Map) {
                    // Legacy name and lore share this compound with hidden data such as leather color.
                    Map<?, ?> otherDisplay = new LinkedHashMap<>((Map<?, ?>) expected);
                    otherDisplay.remove("Name");
                    otherDisplay.remove("Lore");
                    if (otherDisplay.isEmpty()) continue;
                    expected = otherDisplay;
                }
                diff = difference(key, expected, actual);
            }
            if (diff != null) return diff;
        }
        return null;
    }

    /** Reads string tags from the named compound, or from the root for the legacy item layout. */
    public static String[] readStringTags(String snbt, String compoundKey, String... keys) {
        Map<?, ?> root = parseCompound(snbt);
        Object custom = root.get(compoundKey);
        if (custom != null && !(custom instanceof Map)) {
            throw new IllegalArgumentException("Item custom data is not a compound");
        }
        Map<?, ?> tags = custom == null ? root : (Map<?, ?>) custom;
        String[] result = new String[keys.length];
        int found = 0;
        for (int i = 0; i < keys.length; i++) {
            Object value = tags.get(keys[i]);
            if (value == null) continue;
            if (!(value instanceof String) || ((String) value).length() <= 2) {
                throw new IllegalArgumentException("Invalid item identity tag: " + keys[i]);
            }
            result[i] = ((String) value).substring(2);
            found++;
        }
        if (found == 0) return null;
        if (found != keys.length) throw new IllegalArgumentException("Incomplete item identity tags");
        return result;
    }

    /** Removes inactive modifiers but keeps independent fields, such as tooltip configuration. */
    private static Object withoutZeroModifiers(Object value) {
        if (value instanceof Map && ((Map<?, ?>) value).get("modifiers") instanceof List) {
            Map<Object, Object> copy = new LinkedHashMap<>((Map<?, ?>) value);
            Object modifiers = withoutZeroModifiers(copy.get("modifiers"));
            if (modifiers == null) copy.remove("modifiers");
            else copy.put("modifiers", modifiers);
            return copy.isEmpty() ? null : copy;
        }
        if (!(value instanceof List)) return value;
        List<Object> kept = new ArrayList<>();
        for (Object modifier : (List<?>) value) {
            Object amount = modifier instanceof Map ? ((Map<?, ?>) modifier).get(
                    ((Map<?, ?>) modifier).containsKey("amount") ? "amount" : "Amount") : null;
            if (!isZeroNumber(amount)) kept.add(modifier);
        }
        return kept.isEmpty() ? null : kept;
    }

    private static boolean isZeroNumber(Object token) {
        if (!(token instanceof String) || !((String) token).startsWith("t:")) return false;
        String number = ((String) token).substring(2).replaceAll("[bBsSlLfFdD]$", "");
        try {
            return new BigDecimal(number).signum() == 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String attributeDifference(String path, Object required, Object player) {
        if (required == null) return null;
        if (required instanceof List && player instanceof List) {
            return unorderedDifference(path, (List<?>) required, (List<?>) player);
        }
        if (required instanceof Map && player instanceof Map) {
            Map<?, ?> expected = (Map<?, ?>) required;
            Map<?, ?> actual = (Map<?, ?>) player;
            for (Map.Entry<?, ?> entry : expected.entrySet()) {
                String key = (String) entry.getKey();
                String field = path + "." + key;
                Object owned = actual.get(key);
                String diff = "modifiers".equals(key) && entry.getValue() instanceof List && owned instanceof List
                        ? unorderedDifference(field, (List<?>) entry.getValue(), (List<?>) owned)
                        : difference(field, entry.getValue(), owned);
                if (diff != null) return diff;
            }
            return null;
        }
        return difference(path, required, player);
    }

    /** Attribute entries are explicitly additive and unordered, but one entry cannot count twice. */
    private static String unorderedDifference(String path, List<?> required, List<?> player) {
        Map<Object, Integer> remaining = new HashMap<>();
        for (Object value : player) remaining.merge(value, 1, Integer::sum);
        for (int i = 0; i < required.size(); i++) {
            Object value = required.get(i);
            Integer count = remaining.get(value);
            if (count == null) return path + "[" + i + "]: missing modifier " + show(value);
            if (count == 1) remaining.remove(value);
            else remaining.put(value, count - 1);
        }
        return null;
    }

    private static String difference(String path, Object required, Object player) {
        if (player == null) return path + ": missing on player item (shop=" + show(required) + ")";
        if (required instanceof Map && player instanceof Map) {
            Map<?, ?> actual = (Map<?, ?>) player;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) required).entrySet()) {
                String diff = difference(path + "." + entry.getKey(), entry.getValue(), actual.get(entry.getKey()));
                if (diff != null) return diff;
            }
            return null;
        }
        // Value-bearing lists use structural equality: order, count and complete entries matter.
        // Typed arrays also include the array kind in their equality check.
        return required.equals(player) ? null : path + ": shop=" + show(required) + " player=" + show(player);
    }

    private static String show(Object value) {
        String text = String.valueOf(value);
        return text.length() > 160 ? text.substring(0, 157) + "..." : text;
    }

    private static Map<?, ?> parseCompound(String text) {
        if (text == null) throw new IllegalArgumentException("Missing item data");
        Parser parser = new Parser(text);
        Object value = parser.readValue();
        parser.skipSpaces();
        if (parser.pos != text.length() || !(value instanceof Map)) {
            throw new IllegalArgumentException("Item data is not a standalone compound");
        }
        return (Map<?, ?>) value;
    }

    private static final class TypedArray {
        private final char kind;
        private final List<Object> values;

        private TypedArray(char kind, List<Object> values) {
            this.kind = kind;
            this.values = values;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof TypedArray)) return false;
            TypedArray array = (TypedArray) other;
            return kind == array.kind && values.equals(array.values);
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, values);
        }

        @Override
        public String toString() {
            return kind + ";" + values;
        }
    }

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        Object readValue() {
            skipSpaces();
            char c = peek();
            if (c == '{') return readCompound();
            if (c == '[') return readSequence();
            if (c == '"' || c == '\'') return "s:" + readQuoted();
            return "t:" + readToken();
        }

        private Map<String, Object> readCompound() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++; // {
            skipSpaces();
            if (consume('}')) return map;
            do {
                skipSpaces();
                char c = peek();
                String key = (c == '"' || c == '\'') ? readQuoted() : readToken();
                skipSpaces();
                expect(':');
                if (map.put(key, readValue()) != null) throw error("Duplicate compound key");
                skipSpaces();
                if (consume('}')) return map;
                expect(',');
            } while (true);
        }

        private Object readSequence() {
            pos++; // [
            skipSpaces();
            char kind = 0;
            if (pos + 1 < s.length() && s.charAt(pos + 1) == ';' && "BIL".indexOf(s.charAt(pos)) >= 0) {
                kind = s.charAt(pos);
                pos += 2;
                skipSpaces();
            }
            List<Object> values = new ArrayList<>();
            if (!consume(']')) {
                do {
                    values.add(readValue());
                    skipSpaces();
                    if (consume(']')) break;
                    expect(',');
                } while (true);
            }
            return kind == 0 ? values : new TypedArray(kind, values);
        }

        private String readQuoted() {
            char quote = s.charAt(pos++);
            StringBuilder sb = new StringBuilder();
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '\\' && pos < s.length()) {
                    sb.append(s.charAt(pos++));
                } else if (c == quote) {
                    return sb.toString();
                } else {
                    sb.append(c);
                }
            }
            throw error("Unclosed string");
        }

        private String readToken() {
            int start = pos;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (",:}]{[;\"'".indexOf(c) >= 0 || Character.isWhitespace(c)) break;
                pos++;
            }
            if (start == pos) throw error("Empty token");
            return s.substring(start, pos);
        }

        void skipSpaces() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private char peek() {
            if (pos >= s.length()) throw error("Unexpected end");
            return s.charAt(pos);
        }

        private boolean consume(char c) {
            if (pos >= s.length() || s.charAt(pos) != c) return false;
            pos++;
            return true;
        }

        private void expect(char c) {
            if (!consume(c)) throw error("Expected " + c);
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at " + pos);
        }
    }
}
