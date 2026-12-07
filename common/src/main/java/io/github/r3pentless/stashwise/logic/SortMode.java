package io.github.r3pentless.stashwise.logic;

import java.util.Comparator;
import java.util.Locale;

/** Tryb sortowania zawartosci skrzyni. */
public enum SortMode {
    /** Kategoria, potem nazwa, potem ilosc (malejaco). Domyslny. */
    CATEGORY,
    /** Nazwa, potem ilosc. */
    NAME,
    /** Ilosc (malejaco), potem nazwa. */
    COUNT,
    /** Identyfikator rejestru (grupuje przedmioty z jednego moda). */
    ID;

    public static SortMode parse(String value, SortMode fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    /** Porzadek na kluczach sortowania. */
    public Comparator<SortKey> comparator() {
        Comparator<SortKey> byName = Comparator.comparing(SortKey::name, String.CASE_INSENSITIVE_ORDER);
        Comparator<SortKey> byId = Comparator.comparing(SortKey::id);
        Comparator<SortKey> byTotal = Comparator.comparingInt(SortKey::totalCount).reversed();
        Comparator<SortKey> byVariant = Comparator.comparing(SortKey::variant);
        return switch (this) {
            case CATEGORY -> Comparator.comparingInt(SortKey::category).thenComparing(byName).thenComparing(byTotal)
                    .thenComparing(byId).thenComparing(byVariant);
            case NAME -> byName.thenComparing(byTotal).thenComparing(byId).thenComparing(byVariant);
            case COUNT -> byTotal.thenComparing(byName).thenComparing(byId).thenComparing(byVariant);
            case ID -> byId.thenComparing(byVariant).thenComparing(byTotal);
        };
    }
}
