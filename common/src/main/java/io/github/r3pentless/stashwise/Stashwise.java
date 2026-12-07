package io.github.r3pentless.stashwise;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Stale wspolne dla obu loaderow. */
public final class Stashwise {
    public static final String MOD_ID = "stashwise";
    public static final String MOD_NAME = "Stashwise";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    private Stashwise() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
