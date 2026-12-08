package io.github.r3pentless.stashwise.fabric;

import io.github.r3pentless.stashwise.client.ContainerAddon;
import io.github.r3pentless.stashwise.client.StashwiseClient;
import io.github.r3pentless.stashwise.client.StashwiseKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Wejscie Fabric: tylko podpina wspolny kod pod zdarzenia Fabric API. Mod jest kliencki. */
public final class StashwiseFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        StashwiseClient.init(FabricLoader.getInstance().getConfigDir());
        StashwiseKeys.ALL.forEach(KeyMappingHelper::registerKeyMapping);

        ClientTickEvents.END_CLIENT_TICK.register(StashwiseClient::onClientTick);
        ClientPlayConnectionEvents.JOIN.register((listener, sender, mc) -> StashwiseClient.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, mc) -> StashwiseClient.onDisconnect());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(StashwiseClient.command()));

        // Zdarzenia konkretnego ekranu Fabric czysci przy kazdym init, wiec rejestracja tutaj sie nie dubluje.
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) {
                return;
            }
            ContainerAddon.onInit(screen, Screens.getWidgets(screen)::add);
            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) ->
                    ContainerAddon.onRender(s, graphics, mouseX, mouseY));
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !ContainerAddon.onKeyPressed(s, event));
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !ContainerAddon.onMouseClicked(s, event));
            ScreenEvents.remove(screen).register(ContainerAddon::onRemoved);
        });
    }
}
