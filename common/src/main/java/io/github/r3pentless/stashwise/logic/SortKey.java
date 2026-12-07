package io.github.r3pentless.stashwise.logic;

import java.util.Objects;

/**
 * Klucz sortowania jednego rodzaju przedmiotu (typ + komponenty). Rownosc wyznacza {@code stackKey}: dwa klucze
 * sa rowne tylko, gdy przedmioty mozna polaczyc w jeden stack. Pozostale pola sluza wylacznie do porzadku.
 *
 * @param stackKey obiekt z rownoscia "ten sam przedmiot i te same komponenty"
 * @param category numer kategorii (mniejszy = wczesniej)
 * @param name nazwa wyswietlana
 * @param id identyfikator rejestru, np. minecraft:stone
 * @param variant opis komponentow (rozroznia np. rozne zaklecia), stabilny dla tego samego stackKey
 * @param totalCount laczna ilosc tego rodzaju w skrzyni
 */
public record SortKey(Object stackKey, int category, String name, String id, String variant, int totalCount) {

    @Override
    public boolean equals(Object o) {
        return o instanceof SortKey other && stackKey.equals(other.stackKey);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(stackKey);
    }
}
