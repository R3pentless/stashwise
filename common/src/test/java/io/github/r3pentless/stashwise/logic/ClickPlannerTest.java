package io.github.r3pentless.stashwise.logic;

import io.github.r3pentless.stashwise.logic.ClickPlanner.Slot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClickPlannerTest {

    private static Slot<String> s(String key, int count) {
        return new Slot<>(key, count, key.startsWith("tool") ? 1 : (key.startsWith("pearl") ? 16 : 64));
    }

    private static List<Slot<String>> run(List<Slot<String>> input) {
        List<Integer> clicks = ClickPlanner.planSort(input, Comparator.naturalOrder());
        ClickPlanner.Simulator<String> sim = ClickPlanner.simulate(input, clicks);
        assertNull(sim.cursor(), "kursor musi byc pusty");
        return sim.slots();
    }

    private static Map<String, Integer> totals(List<Slot<String>> slots) {
        Map<String, Integer> m = new HashMap<>();
        for (Slot<String> s : slots) {
            if (s != null) {
                m.merge(s.key(), s.count(), Integer::sum);
            }
        }
        return m;
    }

    @Test
    void mergesPartialStacks() {
        List<Slot<String>> out = run(Arrays.asList(s("stone", 10), null, s("stone", 60), s("stone", 5)));
        assertEquals(s("stone", 64), out.get(0));
        assertEquals(s("stone", 11), out.get(1));
        assertNull(out.get(2));
        assertNull(out.get(3));
    }

    @Test
    void sortsByKeyAndCompacts() {
        List<Slot<String>> out = run(Arrays.asList(null, s("dirt", 3), s("apple", 2), null, s("cobble", 64)));
        assertEquals("apple", out.get(0).key());
        assertEquals("cobble", out.get(1).key());
        assertEquals("dirt", out.get(2).key());
        assertNull(out.get(3));
        assertNull(out.get(4));
    }

    @Test
    void unstackableItemsAreNotMerged() {
        List<Slot<String>> out = run(Arrays.asList(s("tool_pick", 1), s("apple", 1), s("tool_pick", 1)));
        assertEquals("apple", out.get(0).key());
        assertEquals(s("tool_pick", 1), out.get(1));
        assertEquals(s("tool_pick", 1), out.get(2));
    }

    @Test
    void respectsSmallMaxStack() {
        List<Slot<String>> out = run(Arrays.asList(s("pearl", 10), s("pearl", 10), s("pearl", 10)));
        assertEquals(16, out.get(0).count());
        assertEquals(14, out.get(1).count());
        assertNull(out.get(2));
    }

    @Test
    void emptyAndAlreadySortedNeedNoClicks() {
        assertTrue(ClickPlanner.planSort(Arrays.asList(null, null), Comparator.<String>naturalOrder()).isEmpty());
        assertTrue(ClickPlanner.planSort(Arrays.asList(s("a", 64), s("b", 1), null), Comparator.<String>naturalOrder()).isEmpty());
    }

    @Test
    void fullChestIsSortedWithoutLosingItems() {
        List<Slot<String>> input = new ArrayList<>();
        String[] keys = {"stone", "dirt", "tool_sword", "pearl", "apple", "gold"};
        for (int i = 0; i < 54; i++) {
            String k = keys[i % keys.length];
            input.add(s(k, k.startsWith("tool") ? 1 : 1 + (i * 7) % (k.startsWith("pearl") ? 16 : 64)));
        }
        List<Slot<String>> out = run(input);
        assertEquals(totals(input), totals(out));
        assertSortedAndMerged(out);
    }

    @Test
    void randomisedLayoutsKeepItemsAndEndSorted() {
        Random random = new Random(42);
        String[] keys = {"a", "b", "c", "pearl", "tool_x", "z"};
        for (int round = 0; round < 500; round++) {
            int size = 1 + random.nextInt(54);
            List<Slot<String>> input = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                if (random.nextInt(3) == 0) {
                    input.add(null);
                } else {
                    String k = keys[random.nextInt(keys.length)];
                    int max = k.startsWith("tool") ? 1 : (k.startsWith("pearl") ? 16 : 64);
                    input.add(new Slot<>(k, 1 + random.nextInt(max), max));
                }
            }
            List<Slot<String>> out = run(input);
            assertEquals(totals(input), totals(out), "runda " + round);
            assertSortedAndMerged(out);
        }
    }

    private static void assertSortedAndMerged(List<Slot<String>> out) {
        boolean seenEmpty = false;
        String previous = null;
        Map<String, Integer> partials = new HashMap<>();
        for (Slot<String> s : out) {
            if (s == null) {
                seenEmpty = true;
                continue;
            }
            assertTrue(!seenEmpty, "przerwa w srodku posortowanej zawartosci");
            if (previous != null) {
                assertTrue(previous.compareTo(s.key()) <= 0, "zla kolejnosc " + previous + " > " + s.key());
            }
            if (s.count() < s.max()) {
                partials.merge(s.key(), 1, Integer::sum);
            }
            previous = s.key();
        }
        partials.forEach((k, n) -> assertEquals(1, n, "wiecej niz jeden niepelny stack " + k));
    }
}
