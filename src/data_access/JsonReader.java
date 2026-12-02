package data_access;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parses JSON values into maps, lists, strings, numbers, booleans, and null. */
public final class JsonReader {
    private final String json;
    private int index;

    public JsonReader(String json) {
        if (json == null) {
            throw new IllegalArgumentException("JSON input is required.");
        }
        this.json = json;
    }

    public Object read() {
        Object value = readValue();
        skipWhitespace();
        if (index != json.length()) {
            throw invalidJson();
        }
        return value;
    }

    private Object readValue() {
        skipWhitespace();
        if (index >= json.length()) {
            throw invalidJson();
        }

        char character = json.charAt(index);
        if (character == '{') {
            return readObject();
        }
        if (character == '[') {
            return readArray();
        }
        if (character == '"') {
            return readString();
        }
        if (character == 't') {
            return readLiteral("true", Boolean.TRUE);
        }
        if (character == 'f') {
            return readLiteral("false", Boolean.FALSE);
        }
        if (character == 'n') {
            return readLiteral("null", null);
        }
        return readNumber();
    }

    private Map<String, Object> readObject() {
        index++;
        Map<String, Object> object = new LinkedHashMap<>();
        skipWhitespace();
        if (consume('}')) {
            return object;
        }
        do {
            skipWhitespace();
            if (index >= json.length() || json.charAt(index) != '"') {
                throw invalidJson();
            }
            String key = readString();
            skipWhitespace();
            require(':');
            object.put(key, readValue());
            skipWhitespace();
            if (consume('}')) {
                return object;
            }
            require(',');
        } while (true);
    }

    private List<Object> readArray() {
        index++;
        List<Object> array = new ArrayList<>();
        skipWhitespace();
        if (consume(']')) {
            return array;
        }
        do {
            array.add(readValue());
            skipWhitespace();
            if (consume(']')) {
                return array;
            }
            require(',');
        } while (true);
    }

    private String readString() {
        require('"');
        StringBuilder value = new StringBuilder();
        while (index < json.length()) {
            char character = json.charAt(index++);
            if (character == '"') {
                return value.toString();
            }
            if (character != '\\') {
                value.append(character);
                continue;
            }
            if (index >= json.length()) {
                throw invalidJson();
            }
            char escaped = json.charAt(index++);
            switch (escaped) {
                case '"':
                case '\\':
                case '/':
                    value.append(escaped);
                    break;
                case 'b':
                    value.append('\b');
                    break;
                case 'f':
                    value.append('\f');
                    break;
                case 'n':
                    value.append('\n');
                    break;
                case 'r':
                    value.append('\r');
                    break;
                case 't':
                    value.append('\t');
                    break;
                case 'u':
                    if (index + 4 > json.length()) {
                        throw invalidJson();
                    }
                    try {
                        value.append((char) Integer.parseInt(json.substring(index, index + 4), 16));
                    }
                    catch (NumberFormatException exception) {
                        throw invalidJson();
                    }
                    index += 4;
                    break;
                default:
                    throw invalidJson();
            }
        }
        throw invalidJson();
    }

    private Object readNumber() {
        int start = index;
        while (index < json.length() && "-+0123456789.eE".indexOf(json.charAt(index)) >= 0) {
            index++;
        }
        if (start == index) {
            throw invalidJson();
        }
        try {
            return Double.valueOf(json.substring(start, index));
        }
        catch (NumberFormatException exception) {
            throw invalidJson();
        }
    }

    private Object readLiteral(String literal, Object value) {
        if (!json.startsWith(literal, index)) {
            throw invalidJson();
        }
        index += literal.length();
        return value;
    }

    private void require(char expected) {
        skipWhitespace();
        if (!consume(expected)) {
            throw invalidJson();
        }
    }

    private boolean consume(char expected) {
        if (index < json.length() && json.charAt(index) == expected) {
            index++;
            return true;
        }
        return false;
    }

    private void skipWhitespace() {
        while (index < json.length() && Character.isWhitespace(json.charAt(index))) {
            index++;
        }
    }

    private IllegalArgumentException invalidJson() {
        return new IllegalArgumentException("Invalid JSON input.");
    }
}
