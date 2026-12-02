package data_access;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class JsonReaderTest {
    @Test
    void readsNestedJsonValuesAndEscapedStrings() {
        Object parsed = new JsonReader("{\"name\":\"A\\nB\",\"values\":[1,2.5,true,false,null],"
                + "\"nested\":{\"key\":\"value\"}}").read();

        assertTrue(parsed instanceof Map);
        Map<?, ?> object = (Map<?, ?>) parsed;
        assertEquals("A\nB", object.get("name"));
        assertEquals(Arrays.asList(1.0, 2.5, true, false, null), object.get("values"));
        assertEquals("value", ((Map<?, ?>) object.get("nested")).get("key"));
    }

    @Test
    void readsTopLevelJsonValuesAndRejectsMalformedInput() {
        assertEquals("text", new JsonReader("\"text\"").read());
        assertEquals(12.0, new JsonReader("12").read());
        assertTrue((Boolean) new JsonReader("true").read());
        assertFalse((Boolean) new JsonReader("false").read());
        assertNull(new JsonReader("null").read());

        assertThrows(IllegalArgumentException.class, () -> new JsonReader("{broken}").read());
        assertThrows(IllegalArgumentException.class, () -> new JsonReader("[1,]").read());
        assertThrows(IllegalArgumentException.class, () -> new JsonReader("\"unfinished").read());
        assertThrows(IllegalArgumentException.class, () -> new JsonReader("true trailing").read());
        assertThrows(IllegalArgumentException.class, () -> new JsonReader(null));
    }
}
