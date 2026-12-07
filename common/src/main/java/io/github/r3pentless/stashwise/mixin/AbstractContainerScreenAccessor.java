package io.github.r3pentless.stashwise.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Odczyt pozycji okna i slotu pod kursorem (pola chronione w vanilli). Tylko odczyt. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    @Accessor("leftPos")
    int stashwise$leftPos();

    @Accessor("topPos")
    int stashwise$topPos();

    @Accessor("imageWidth")
    int stashwise$imageWidth();

    @Accessor("imageHeight")
    int stashwise$imageHeight();

    @Accessor("hoveredSlot")
    @Nullable Slot stashwise$hoveredSlot();
}
