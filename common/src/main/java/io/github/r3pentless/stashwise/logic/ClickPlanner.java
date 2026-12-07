package io.github.r3pentless.stashwise.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Planuje sortowanie zawartosci skrzyni jako ciag zwyklych klikniec lewym przyciskiem (PICKUP).
 * Klikniecia sa jedynym sposobem, ktory dziala na kazdym serwerze bez moda: serwer sam je weryfikuje.
 * Czysta logika bez Minecrafta, zeby dalo sie ja testowac jednostkowo.
 */
public final class ClickPlanner {

    private ClickPlanner() {
    }

    /** Zawartosc slotu w modelu: klucz (rowne klucze = mozna laczyc w stack), ilosc, maksymalny stack. */
    public record Slot<K>(K key, int count, int max) {
        public Slot {
            Objects.requireNonNull(key);
            if (count <= 0 || max <= 0) {
                throw new IllegalArgumentException("count i max musza byc dodatnie");
            }
        }

        Slot<K> withCount(int newCount) {
            return new Slot<>(key, newCount, max);
        }
    }

    /**
     * Zwraca indeksy slotow do klikniecia lewym przyciskiem. Po wykonaniu klikniec stacki sa scalone,
     * zawartosc ulozona od slotu 0 wedlug {@code order}, a kursor pusty.
     *
     * @param slots zawartosc slotow kontenera, {@code null} = pusty slot (lista nie jest modyfikowana)
     */
    public static <K> List<Integer> planSort(List<Slot<K>> slots, Comparator<K> order) {
        Simulator<K> sim = new Simulator<>(slots);
        merge(sim);
        arrange(sim, order);
        if (sim.cursor != null) {
            throw new IllegalStateException("Kursor nie jest pusty po planowaniu");
        }
        return sim.clicks;
    }

    private static <K> void merge(Simulator<K> sim) {
        int n = sim.slots.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                Slot<K> target = sim.slots.get(i);
                if (target == null || target.count() >= target.max()) {
                    break;
                }
                Slot<K> source = sim.slots.get(j);
                if (source == null || !source.key().equals(target.key())) {
                    continue;
                }
                sim.click(j);
                sim.click(i);
                if (sim.cursor != null) {
                    sim.click(j);
                }
            }
        }
    }

    private static <K> void arrange(Simulator<K> sim, Comparator<K> order) {
        List<Slot<K>> desired = new ArrayList<>();
        for (Slot<K> s : sim.slots) {
            if (s != null) {
                desired.add(s);
            }
        }
        // Wewnatrz tego samego klucza pelne stacki najpierw, niepelny na koncu.
        desired.sort(Comparator.comparing((Slot<K> s) -> s.key(), order).thenComparing(Slot::count, Comparator.reverseOrder()));

        for (int t = 0; t < desired.size(); t++) {
            K wanted = desired.get(t).key();
            Slot<K> current = sim.slots.get(t);
            if (current != null && current.key().equals(wanted)) {
                continue;
            }
            int source = -1;
            for (int s = t + 1; s < sim.slots.size(); s++) {
                Slot<K> candidate = sim.slots.get(s);
                if (candidate != null && candidate.key().equals(wanted)
                        && (source < 0 || candidate.count() > sim.slots.get(source).count())) {
                    source = s;
                }
            }
            if (source < 0) {
                throw new IllegalStateException("Brak zrodla dla pozycji " + t);
            }
            sim.click(source);
            sim.click(t);
            if (sim.cursor != null) {
                sim.click(source);
            }
        }
    }

    /**
     * Wykonuje klikniecia na kopii slotow tak, jak robi to serwer Minecrafta przy PICKUP lewym przyciskiem.
     * Publiczne dla testow.
     */
    public static <K> Simulator<K> simulate(List<Slot<K>> slots, List<Integer> clicks) {
        Simulator<K> sim = new Simulator<>(slots);
        for (int c : clicks) {
            sim.click(c);
        }
        return sim;
    }

    public static final class Simulator<K> {
        final List<Slot<K>> slots;
        Slot<K> cursor;
        final List<Integer> clicks = new ArrayList<>();

        Simulator(List<Slot<K>> initial) {
            this.slots = new ArrayList<>(initial);
        }

        public List<Slot<K>> slots() {
            return slots;
        }

        public Slot<K> cursor() {
            return cursor;
        }

        void click(int index) {
            clicks.add(index);
            Slot<K> inSlot = slots.get(index);
            if (cursor == null) {
                slots.set(index, null);
                cursor = inSlot;
            } else if (inSlot == null) {
                slots.set(index, cursor);
                cursor = null;
            } else if (inSlot.key().equals(cursor.key())) {
                int moved = Math.min(cursor.count(), inSlot.max() - inSlot.count());
                slots.set(index, inSlot.withCount(inSlot.count() + moved));
                int left = cursor.count() - moved;
                cursor = left > 0 ? cursor.withCount(left) : null;
            } else {
                slots.set(index, cursor);
                cursor = inSlot;
            }
        }
    }
}
