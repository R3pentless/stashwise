package io.github.r3pentless.stashwise.logic;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/** Wybor pasujacych przedmiotow i dopasowanie tekstu wyszukiwania. Bez zaleznosci od Minecrafta. */
public final class Matching {

    private Matching() {
    }

    /**
     * Indeksy slotow gracza do wrzucenia do skrzyni: niepuste, nie zablokowane i takiego typu, jaki juz lezy w skrzyni.
     *
     * @param playerTypes typ przedmiotu w kazdym slocie gracza ({@code null} = pusty)
     * @param candidateSlots ktore sloty gracza w ogole wchodza w gre (np. bez paska szybkiego wyboru)
     */
    public static <T> List<Integer> slotsToDeposit(List<T> playerTypes, Collection<Integer> candidateSlots,
                                                   Set<Integer> locked, Set<T> containerTypes) {
        List<Integer> result = new ArrayList<>();
        for (int slot : candidateSlots) {
            if (locked.contains(slot) || slot < 0 || slot >= playerTypes.size()) {
                continue;
            }
            T type = playerTypes.get(slot);
            if (type != null && containerTypes.contains(type)) {
                result.add(slot);
            }
        }
        return result;
    }

    /** Indeksy slotow skrzyni do zabrania: takiego typu, jaki gracz juz ma. */
    public static <T> List<Integer> slotsToTake(List<T> containerTypes, Set<T> playerTypes) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < containerTypes.size(); i++) {
            T type = containerTypes.get(i);
            if (type != null && playerTypes.contains(type)) {
                result.add(i);
            }
        }
        return result;
    }

    /** Normalizacja do porownan: male litery, bez polskich znakow i akcentow, bez nadmiarowych spacji. */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT).replace('ł', 'l');
        String stripped = Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return stripped.trim().replaceAll("\\s+", " ");
    }

    /**
     * Czy przedmiot pasuje do zapytania. Pasuje, gdy ktorykolwiek z tekstow (nazwa z paczki jezykowej,
     * id rejestru, nazwa wlasna) zawiera kazde slowo zapytania. Pusta fraza nie pasuje do niczego.
     */
    public static boolean matchesQuery(String query, Collection<String> texts) {
        String q = normalize(query);
        if (q.isEmpty()) {
            return false;
        }
        String[] words = q.split(" ");
        List<String> normalized = texts.stream().map(Matching::normalize).toList();
        for (String word : words) {
            boolean found = false;
            for (String t : normalized) {
                if (t.contains(word)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    /** Skrot do {@link #matchesQuery(String, Collection)} dla obiektu z funkcja zwracajaca jego teksty. */
    public static <T> boolean matches(String query, T item, Function<T, Collection<String>> texts) {
        return matchesQuery(query, texts.apply(item));
    }
}
