package io.github.r3pentless.stashwise.server;

import io.github.r3pentless.stashwise.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Czy gracz moze uzyc kontenera tak, jakby go otworzyl reka. Kolejno: tryb widza, ochrona spawnu i granica
 * swiata (te same warunki, ktore vanilla sprawdza przy kliknieciu bloku), a na koncu standardowe zdarzenie uzycia bloku loadera, ktorego sluchaja mody
 * od claimow. Nie omijamy zadnej z tych blokad.
 */
public final class AccessGuard {

    private AccessGuard() {
    }

    public static boolean canUse(ServerPlayer player, BlockPos pos) {
        if (player.isSpectator() || !player.isAlive()) {
            return false;
        }
        ServerLevel level = player.level();
        if (!level.isLoaded(pos) || !player.mayInteract(level, pos)) {
            return false;
        }
        return Services.PLATFORM.allowsBlockUse(player, ChestScanner.hitFor(pos));
    }
}
