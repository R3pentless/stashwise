package io.github.r3pentless.stashwise.client;

import io.github.r3pentless.stashwise.Stashwise;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Most do serwera zintegrowanego (singiel i host LAN-u). W wersji 1.0 funkcje, ktore siegaja do skrzyn
 * spoza otwartego okna, dzialaja tylko tu; obsluga serwerow dedykowanych przez pakiety przyjdzie w aktualizacji.
 * Operacja wykonuje sie na watku serwera, wynik wraca na watek klienta.
 */
public final class ClientBridge {

    private ClientBridge() {
    }

    /** Czy gra dziala na serwerze zintegrowanym, do ktorego mamy dostep. */
    public static boolean available() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.getSingleplayerServer() != null;
    }

    public static <T> void run(Function<ServerPlayer, T> operation, Consumer<T> onClient) {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return;
        }
        UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                return;
            }
            T result;
            try {
                result = operation.apply(player);
            } catch (RuntimeException e) {
                Stashwise.LOG.error("Operacja Stashwise nie powiodla sie", e);
                return;
            }
            mc.execute(() -> onClient.accept(result));
        });
    }

    /** Wersja bez wyniku, np. ustawienie przelacznika. */
    public static void runOnServer(Consumer<ServerPlayer> operation) {
        run(player -> {
            operation.accept(player);
            return Boolean.TRUE;
        }, ignored -> {
        });
    }
}
