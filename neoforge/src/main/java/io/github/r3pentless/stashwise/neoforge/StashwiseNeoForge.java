package io.github.r3pentless.stashwise.neoforge;

import io.github.r3pentless.stashwise.Stashwise;
import io.github.r3pentless.stashwise.client.ConfigScreen;
import io.github.r3pentless.stashwise.client.ContainerAddon;
import io.github.r3pentless.stashwise.client.StashwiseClient;
import io.github.r3pentless.stashwise.client.StashwiseKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Wejscie NeoForge: tylko po stronie klienta, podpina wspolny kod pod zdarzenia NeoForge. */
@Mod(value = Stashwise.MOD_ID, dist = Dist.CLIENT)
public final class StashwiseNeoForge {

    public StashwiseNeoForge(IEventBus modBus, ModContainer container) {
        StashwiseClient.init(FMLPaths.CONFIGDIR.get());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigScreen(parent));

        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(StashwiseKeys.CATEGORY);
            StashwiseKeys.ALL.forEach(event::register);
        });

        var bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Post.class, event -> StashwiseClient.onClientTick(Minecraft.getInstance()));
        bus.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> StashwiseClient.onJoin());
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> StashwiseClient.onDisconnect());
        bus.addListener(RegisterClientCommandsEvent.class,
                event -> event.getDispatcher().register(StashwiseClient.<CommandSourceStack>command()));

        bus.addListener(ScreenEvent.Init.Post.class, event -> ContainerAddon.onInit(event.getScreen(), event::addListener));
        bus.addListener(ScreenEvent.Render.Post.class, event ->
                ContainerAddon.onRender(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY()));
        bus.addListener(ScreenEvent.KeyPressed.Pre.class, event -> {
            if (ContainerAddon.onKeyPressed(event.getScreen(), event.getKeyEvent())) {
                event.setCanceled(true);
            }
        });
        bus.addListener(ScreenEvent.MouseButtonPressed.Pre.class, event -> {
            if (ContainerAddon.onMouseClicked(event.getScreen(), event.getMouseButtonEvent())) {
                event.setCanceled(true);
            }
        });
        bus.addListener(ScreenEvent.Closing.class, event -> ContainerAddon.onRemoved(event.getScreen()));
    }
}
