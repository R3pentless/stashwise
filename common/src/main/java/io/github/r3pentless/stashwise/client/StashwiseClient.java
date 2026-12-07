package io.github.r3pentless.stashwise.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.r3pentless.stashwise.Stashwise;
import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.server.Operations;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.Set;

/** Punkt wejscia klienta wspolny dla Fabric i NeoForge. Kod loadera tylko podpina te metody pod swoje zdarzenia. */
public final class StashwiseClient {

    private static boolean openConfigNextTick;

    private StashwiseClient() {
    }

    public static void init(Path configDir) {
        StashwiseConfig.init(configDir);
        Stashwise.LOG.info("Stashwise gotowy");
    }

    /** Koniec ticku klienta: skroty dzialajace w swiecie (poza oknami). */
    public static void onClientTick(Minecraft mc) {
        Highlights.tick(mc);
        if (openConfigNextTick && mc.gui.screen() == null) {
            openConfigNextTick = false;
            mc.gui.setScreen(new ConfigScreen(null));
        }
        if (mc.player == null) {
            return;
        }
        while (StashwiseKeys.GLOBAL_SEARCH.consumeClick()) {
            if (mc.gui.screen() == null) {
                GlobalSearchScreen.open("");
            }
        }
        while (StashwiseKeys.DEPOSIT_NEARBY.consumeClick()) {
            depositNearby();
        }
    }

    public static void depositNearby() {
        if (!StashwiseConfig.get().enableAutoDeposit) {
            ClickActions.report(Component.translatable("stashwise.disabled"));
            return;
        }
        if (!ClientBridge.available()) {
            ClickActions.report(Component.translatable("stashwise.singleplayer_only"));
            return;
        }
        Set<Integer> locked = Set.copyOf(StashwiseConfig.get().lockedSlots);
        ClientBridge.run(player -> Operations.depositNearby(player, locked), result -> {
            if (result.moved() == 0) {
                ClickActions.report(Component.translatable("stashwise.deposit.none"));
            } else {
                ClickActions.report(Component.translatable("stashwise.deposit.done", result.moved(), result.chestsUsed()));
            }
        });
    }

    /** Wejscie do swiata: przelacznik craftingu jest per sesja. */
    public static void onJoin() {
        ContainerAddon.syncCraftToggle();
    }

    /** Wyjscie ze swiata: czyscimy stan, zeby nic nie przeciekalo miedzy swiatami. */
    public static void onDisconnect() {
        Operations.clear();
        ContainerAddon.reset();
        Highlights.clear();
    }

    /** Komendy klienta {@code /stashwise reload} i {@code /stashwise config}; typ zrodla zalezy od loadera. */
    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal(Stashwise.MOD_ID)
                .then(LiteralArgumentBuilder.<S>literal("reload").executes(ctx -> {
                    String error = StashwiseConfig.reload();
                    message(error == null
                            ? Component.translatable("stashwise.command.reloaded").withStyle(ChatFormatting.GREEN)
                            : Component.translatable("stashwise.command.reload_failed", error).withStyle(ChatFormatting.RED));
                    return error == null ? 1 : 0;
                }))
                .then(LiteralArgumentBuilder.<S>literal("config").executes(ctx -> {
                    openConfigNextTick = true;
                    return 1;
                }));
    }

    private static void message(Component text) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(text);
        }
    }
}
