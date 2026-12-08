package io.github.r3pentless.stashwise.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TomlLiteTest {

    @Test
    void parsesAllValueTypes() throws Exception {
        Map<String, Object> m = TomlLite.parse("""
                # komentarz
                a = 12   # liczba
                b = true
                c = "x # nie komentarz"
                d = ["minecraft:barrel", "mod:crate"]
                e = [1, 2, 3]
                f = []
                """);
        assertEquals(12L, m.get("a"));
        assertEquals(true, m.get("b"));
        assertEquals("x # nie komentarz", m.get("c"));
        assertEquals(List.of("minecraft:barrel", "mod:crate"), m.get("d"));
        assertEquals(List.of(1L, 2L, 3L), m.get("e"));
        assertEquals(List.of(), m.get("f"));
    }

    @Test
    void reportsLineOfError() {
        TomlLite.ParseException e = assertThrows(TomlLite.ParseException.class, () -> TomlLite.parse("a = 1\nb = oops\n"));
        assertTrue(e.getMessage().startsWith("linia 2"));
        assertThrows(TomlLite.ParseException.class, () -> TomlLite.parse("[section]"));
        assertThrows(TomlLite.ParseException.class, () -> TomlLite.parse("a = \"open"));
    }

    @Test
    void formatRoundTrips() throws Exception {
        String text = "s = " + TomlLite.format("quote \" and \\ slash") + "\nl = " + TomlLite.format(List.of("a", 3L));
        Map<String, Object> m = TomlLite.parse(text);
        assertEquals("quote \" and \\ slash", m.get("s"));
        assertEquals(List.of("a", 3L), m.get("l"));
    }

    @Test
    void configClampsAndRoundTrips() throws Exception {
        StashwiseConfig c = StashwiseConfig.fromMap(TomlLite.parse("""
                searchRadius = 999
                highlightColor = "nope"
                sortMode = "count"
                lockedSlots = [3, 40, 9]
                excludedBlocks = ["Minecraft:Barrel"]
                """));
        assertEquals(64, c.searchRadius);
        assertEquals("#FFC83D", c.highlightColor);
        assertEquals(io.github.r3pentless.stashwise.logic.SortMode.COUNT, c.sortMode);
        assertEquals(java.util.Set.of(3, 9), c.lockedSlots);
        assertEquals(List.of("minecraft:barrel"), c.excludedBlocks);

        StashwiseConfig again = StashwiseConfig.fromMap(TomlLite.parse(c.toToml()));
        assertEquals(c.toToml(), again.toToml());
    }
}
