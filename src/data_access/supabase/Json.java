package data_access.supabase;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A small JSON reader and writer, so the Supabase client needs no extra libraries.
 * Objects become {@code Map<String, Object>}, arrays become {@code List<Object>}, numbers
 * become {@link BigDecimal}, and null stays null.
 *
 * @author Tony Lin
 */
public final class Json {
    private static final int HEX = 16;
    private static final int UNICODE_DIGITS = 4;
    private static final int FIRST_PRINTABLE = 0x20;

    private final String text;
    private int position;

    private Json(String text) {
        this.text = text;
    }

    /**
     * Parses JSON text.
     *
     * @param text the JSON
     * @return the parsed value
     * @throws IllegalArgumentException if the text isn't valid JSON
     */
    public static Object parse(String text) {
        final Json parser = new Json(text);
        parser.skipWhitespace();
        final Object value = parser.readValue();
        parser.skipWhitespace();
        if (parser.position != text.length()) {
            throw parser.error("Unexpected text after the JSON value");
        }
        return value;
    }

    /**
     * Writes a value as JSON.
     *
     * @param value a map, collection, array of objects, string, number, boolean or null
     * @return the JSON text
     */
    public static String write(Object value) {
        final StringBuilder out = new StringBuilder();
        writeValue(value, out);
        return out.toString();
    }

    private Object readValue() {
        if (position >= text.length()) {
            throw error("Unexpected end of JSON");
        }
        final char next = text.charAt(position);
        final Object value;
        if (next == '{') {
            value = readObject();
        }
        else if (next == '[') {
            value = readArray();
        }
        else if (next == '"') {
            value = readString();
        }
        else if (text.startsWith("true", position)) {
            position += "true".length();
            value = Boolean.TRUE;
        }
        else if (text.startsWith("false", position)) {
            position += "false".length();
            value = Boolean.FALSE;
        }
        else if (text.startsWith("null", position)) {
            position += "null".length();
            value = null;
        }
        else {
            value = readNumber();
        }
        return value;
    }

    private Map<String, Object> readObject() {
        final Map<String, Object> object = new LinkedHashMap<>();
        position++;
        skipWhitespace();
        if (peek('}')) {
            position++;
            return object;
        }
        while (true) {
            skipWhitespace();
            if (!peek('"')) {
                throw error("Expected a property name");
            }
            final String key = readString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            object.put(key, readValue());
            skipWhitespace();
            if (peek(',')) {
                position++;
            }
            else {
                expect('}');
                return object;
            }
        }
    }

    private List<Object> readArray() {
        final List<Object> array = new ArrayList<>();
        position++;
        skipWhitespace();
        if (peek(']')) {
            position++;
            return array;
        }
        while (true) {
            skipWhitespace();
            array.add(readValue());
            skipWhitespace();
            if (peek(',')) {
                position++;
            }
            else {
                expect(']');
                return array;
            }
        }
    }

    private String readString() {
        position++;
        final StringBuilder value = new StringBuilder();
        while (position < text.length()) {
            final char next = text.charAt(position);
            position++;
            if (next == '"') {
                return value.toString();
            }
            if (next == '\\') {
                value.append(readEscape());
            }
            else {
                value.append(next);
            }
        }
        throw error("Unterminated string");
    }

    private char readEscape() {
        if (position >= text.length()) {
            throw error("Unterminated escape");
        }
        final char code = text.charAt(position);
        position++;
        final char result;
        switch (code) {
            case 'b':
                result = '\b';
                break;
            case 'f':
                result = '\f';
                break;
            case 'n':
                result = '\n';
                break;
            case 'r':
                result = '\r';
                break;
            case 't':
                result = '\t';
                break;
            case 'u':
                if (position + UNICODE_DIGITS > text.length()) {
                    throw error("Bad unicode escape");
                }
                try {
                    result = (char) Integer.parseInt(text.substring(position, position + UNICODE_DIGITS), HEX);
                }
                catch (NumberFormatException exception) {
                    throw error("Bad unicode escape");
                }
                position += UNICODE_DIGITS;
                break;
            default:
                result = code;
                break;
        }
        return result;
    }

    private BigDecimal readNumber() {
        final int start = position;
        while (position < text.length() && "+-0123456789.eE".indexOf(text.charAt(position)) >= 0) {
            position++;
        }
        if (start == position) {
            throw error("Unexpected character '" + text.charAt(position) + "'");
        }
        try {
            return new BigDecimal(text.substring(start, position));
        }
        catch (NumberFormatException exception) {
            throw error("Bad number");
        }
    }

    private void skipWhitespace() {
        while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
            position++;
        }
    }

    private boolean peek(char expected) {
        return position < text.length() && text.charAt(position) == expected;
    }

    private void expect(char expected) {
        if (!peek(expected)) {
            throw error("Expected '" + expected + "'");
        }
        position++;
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " at position " + position);
    }

    private static void writeValue(Object value, StringBuilder out) {
        if (value == null) {
            out.append("null");
        }
        else if (value instanceof String) {
            writeString((String) value, out);
        }
        else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        }
        else if (value instanceof Map) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                if (!first) {
                    out.append(',');
                }
                first = false;
                writeString(String.valueOf(entry.getKey()), out);
                out.append(':');
                writeValue(entry.getValue(), out);
            }
            out.append('}');
        }
        else if (value instanceof Collection) {
            writeArray((Collection<?>) value, out);
        }
        else if (value instanceof Object[]) {
            writeArray(Arrays.asList((Object[]) value), out);
        }
        else {
            writeString(value.toString(), out);
        }
    }

    private static void writeArray(Collection<?> values, StringBuilder out) {
        out.append('[');
        boolean first = true;
        for (Object item : values) {
            if (!first) {
                out.append(',');
            }
            first = false;
            writeValue(item, out);
        }
        out.append(']');
    }

    private static void writeString(String value, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            final char next = value.charAt(i);
            switch (next) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (next < FIRST_PRINTABLE) {
                        out.append(String.format("\\u%04x", (int) next));
                    }
                    else {
                        out.append(next);
                    }
                    break;
            }
        }
        out.append('"');
    }
}
