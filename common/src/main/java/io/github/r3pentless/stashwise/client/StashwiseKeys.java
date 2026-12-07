package io.github.r3pentless.stashwise.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.r3pentless.stashwise.Stashwise;
import net.minecraft.client.KeyMapping;

import java.util.List;

/** Skroty klawiszowe moda (zmieniane w Opcje > Sterowanie > Stashwise). Rejestruje je kod loadera. */
public final class StashwiseKeys {

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Stashwise.id("main"));

    /** Wyszukiwanie globalne (w swiecie). */
    public static final KeyMapping GLOBAL_SEARCH = key("global_search", InputConstants.KEY_Y);
    /** Wrzuc do pobliskich skrzyn (w swiecie). */
    public static final KeyMapping DEPOSIT_NEARBY = key("deposit_nearby", InputConstants.KEY_Z);
    /** Sortuj otwarta skrzynie. */
    public static final KeyMapping SORT = key("sort", InputConstants.KEY_R);
    /** Wrzuc pasujace do otwartej skrzyni. */
    public static final KeyMapping DEPOSIT_MATCHING = key("deposit_matching", InputConstants.UNKNOWN.getValue());
    /** Wez pasujace z otwartej skrzyni. */
    public static final KeyMapping TAKE_MATCHING = key("take_matching", InputConstants.UNKNOWN.getValue());
    /** Przytrzymaj i kliknij slot, zeby go zablokowac. */
    public static final KeyMapping LOCK_SLOT = key("lock_slot", InputConstants.KEY_LALT);

    public static final List<KeyMapping> ALL = List.of(GLOBAL_SEARCH, DEPOSIT_NEARBY, SORT, DEPOSIT_MATCHING, TAKE_MATCHING, LOCK_SLOT);

    private StashwiseKeys() {
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key." + Stashwise.MOD_ID + "." + name, InputConstants.Type.KEYBOARD, code, CATEGORY);
    }

    /** Czy klawisz skrotu jest fizycznie wcisniety (dziala tez przy otwartym ekranie, gdzie stan skrotow nie jest aktualizowany). */
    public static boolean isHeld(KeyMapping mapping) {
        if (mapping.isUnbound()) {
            return false;
        }
        InputConstants.Key key = InputConstants.getKey(mapping.saveString());
        return key.getType() == InputConstants.Type.KEYBOARD && InputConstants.isKeyDown(key.getValue());
    }
}
