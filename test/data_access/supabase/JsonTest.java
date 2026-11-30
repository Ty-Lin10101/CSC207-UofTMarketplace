package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class JsonTest {
    @Test
    void parsesNestedValues() {
        final Object parsed = Json.parse(" {\"id\": 3, \"price\": 12.50, \"ok\": true, \"none\": null,"
                + " \"tags\": [\"a\", \"b\\\"c\"], \"seller\": {\"name\": \"Maya\\u00e9\\n\"},"
                + " \"empty\": {}, \"list\": []} ");
        final Map<?, ?> object = (Map<?, ?>) parsed;
        assertEquals(new BigDecimal("3"), object.get("id"));
        assertEquals(new BigDecimal("12.50"), object.get("price"));
        assertEquals(Boolean.TRUE, object.get("ok"));
        assertNull(object.get("none"));
        assertEquals(List.of("a", "b\"c"), object.get("tags"));
        assertEquals("Maya\u00e9\n", ((Map<?, ?>) object.get("seller")).get("name"));
        assertEquals(Map.of(), object.get("empty"));
        assertEquals(List.of(), object.get("list"));
        assertEquals(new BigDecimal("-1.5E+3"), Json.parse("-1.5e3"));
        assertEquals("plain", Json.parse("\"plain\""));
    }

    @Test
    void rejectsInvalidJson() {
        for (String bad : new String[] {"", "{", "[1,", "{\"a\" 1}", "\"open", "nul", "{} x", "\"\\u12\"", "@"}) {
            assertThrows(IllegalArgumentException.class, () -> Json.parse(bad), bad);
        }
    }

    @Test
    void writesValuesThatParseBack() {
        final Map<String, Object> value = new LinkedHashMap<>();
        value.put("text", "quote \" slash \\ tab \t line \n bell \u0007");
        value.put("number", 12.5);
        value.put("ids", Arrays.asList(1L, 2L, null));
        value.put("array", new Object[] {"x", null});
        value.put("flag", false);
        value.put("nothing", null);
        final String json = Json.write(value);
        assertEquals("{\"text\":\"quote \\\" slash \\\\ tab \\t line \\n bell \\u0007\",\"number\":12.5,"
                + "\"ids\":[1,2,null],\"array\":[\"x\",null],\"flag\":false,\"nothing\":null}", json);
        final Map<?, ?> parsed = (Map<?, ?>) Json.parse(json);
        assertEquals(value.get("text"), parsed.get("text"));
        assertEquals("\"other\"", Json.write(new StringBuilder("other")));
    }
}
