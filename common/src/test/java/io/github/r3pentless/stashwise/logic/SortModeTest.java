package io.github.r3pentless.stashwise.logic;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortModeTest {

    private static SortKey key(String id, int category, String name, int total) {
        return new SortKey(id, category, name, id, "", total);
    }

    private static List<String> sorted(SortMode mode, SortKey... keys) {
        List<SortKey> list = new ArrayList<>(List.of(keys));
        list.sort(mode.comparator());
        return list.stream().map(SortKey::id).toList();
    }

    @Test
    void categoryThenNameThenCount() {
        SortKey sword = key("m:sword", 1, "Sword", 1);
        SortKey apple = key("m:apple", 3, "Apple", 5);
        SortKey axe = key("m:axe", 1, "Axe", 1);
        assertEquals(List.of("m:axe", "m:sword", "m:apple"), sorted(SortMode.CATEGORY, sword, apple, axe));
    }

    @Test
    void countDescending() {
        assertEquals(List.of("m:b", "m:a"), sorted(SortMode.COUNT, key("m:a", 0, "A", 3), key("m:b", 0, "B", 90)));
    }

    @Test
    void parseFallsBack() {
        assertEquals(SortMode.NAME, SortMode.parse(" name ", SortMode.CATEGORY));
        assertEquals(SortMode.CATEGORY, SortMode.parse("bogus", SortMode.CATEGORY));
    }

    @Test
    void equalityUsesStackKeyOnly() {
        assertEquals(key("m:a", 0, "A", 1), new SortKey("m:a", 5, "Other", "x", "y", 9));
    }
}
