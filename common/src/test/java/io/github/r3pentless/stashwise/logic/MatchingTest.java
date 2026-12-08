package io.github.r3pentless.stashwise.logic;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchingTest {

    @Test
    void depositSkipsLockedEmptyAndUnknownTypes() {
        List<String> player = Arrays.asList("stone", null, "dirt", "stone", "gold");
        List<Integer> result = Matching.slotsToDeposit(player, List.of(0, 1, 2, 3, 4), Set.of(3), Set.of("stone", "gold"));
        assertEquals(List.of(0, 4), result);
    }

    @Test
    void depositOnlyConsidersCandidateSlots() {
        List<String> player = Arrays.asList("stone", "stone", "stone");
        assertEquals(List.of(2), Matching.slotsToDeposit(player, List.of(2, 7), Set.of(), Set.of("stone")));
    }

    @Test
    void takeReturnsContainerSlotsOfKnownTypes() {
        List<String> chest = Arrays.asList(null, "apple", "stone", "apple");
        assertEquals(List.of(1, 3), Matching.slotsToTake(chest, Set.of("apple")));
    }

    @Test
    void queryIsCaseAndAccentInsensitive() {
        assertTrue(Matching.matchesQuery("ŻELAZ", List.of("Sztabka żelaza")));
        assertTrue(Matching.matchesQuery("zelaz", List.of("Sztabka żelaza")));
        assertTrue(Matching.matchesQuery("łuk", List.of("Luk")));
        assertTrue(Matching.matchesQuery("iron ingot", List.of("Sztabka żelaza", "minecraft:iron_ingot".replace('_', ' '))));
    }

    @Test
    void everyWordMustMatchSomewhere() {
        assertTrue(Matching.matchesQuery("diamond pick", List.of("Diamond Pickaxe")));
        assertFalse(Matching.matchesQuery("diamond shovel", List.of("Diamond Pickaxe")));
        assertFalse(Matching.matchesQuery("   ", List.of("anything")));
    }
}
