package io.github.r3pentless.stashwise.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.r3pentless.stashwise.client.ConfigScreen;
import io.github.r3pentless.stashwise.client.GlobalSearchScreen;
import io.github.r3pentless.stashwise.client.IconButton;
import io.github.r3pentless.stashwise.client.SearchField;
import io.github.r3pentless.stashwise.client.StashwiseKeys;
import io.github.r3pentless.stashwise.config.StashwiseConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Test end-to-end w prawdziwym kliencie: swiat jednoosobowy (serwer zintegrowany), potem serwer dedykowany.
 * Kazdy krok robi zrzut ekranu (fabric/build/run/clientGameTest/screenshots) i sprawdza stan po stronie serwera.
 * Uruchomienie: ./gradlew :fabric:runClientGameTest (bez monitora: Xvfb z GLX i SDL_VIDEO_FORCE_EGL=1).
 */
public class StashwiseClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1280, 720);
        StashwiseConfig.apply(new StashwiseConfig());
        singleplayer(context);
        dedicatedServer(context);
    }

    // ------------------------------------------------------------------ singiel

    private void singleplayer(ClientGameTestContext context) {
        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            TestServerConnection connection = sp.getConnection();
            TestServerContext server = sp.getServer();
            connection.waitForChunksRender();
            server.runCommand("gamemode survival @a");
            server.runCommand("time set day");
            server.runCommand("weather clear");
            server.runCommand("gamerule show_advancement_messages false");

            BlockPos p = server.computeOnServer(s -> firstPlayer(s).blockPosition());
            BlockPos chestA = p.offset(2, 0, 0);
            BlockPos chestA2 = chestA.north();
            BlockPos chestB = p.offset(-4, 0, 0);
            BlockPos chestC = p.offset(0, 0, -3);
            BlockPos table = p.offset(0, 0, 2);

            setblock(server, chestA, "minecraft:chest[facing=west,type=left]");
            setblock(server, chestA2, "minecraft:chest[facing=west,type=right]");
            setblock(server, chestB, "minecraft:chest[facing=east]");
            setblock(server, chestC, "minecraft:chest[facing=south]");
            setblock(server, table, "minecraft:crafting_table");
            server.runCommand("fill " + (p.getX() - 3) + " " + p.getY() + " " + (p.getZ() - 1) + " "
                    + (p.getX() - 3) + " " + (p.getY() + 2) + " " + (p.getZ() + 1) + " minecraft:stone_bricks");

            server.runOnServer(s -> {
                Container a = container(s, chestA);
                Object[][] messy = {
                        {0, Items.STONE, 13}, {2, Items.DIRT, 40}, {3, Items.DIAMOND, 3}, {5, Items.IRON_INGOT, 20},
                        {8, Items.STONE, 50}, {10, Items.OAK_LOG, 7}, {12, Items.IRON_INGOT, 30}, {14, Items.APPLE, 5},
                        {17, Items.BREAD, 10}, {20, Items.COBBLESTONE, 64}, {23, Items.STONE, 7}, {26, Items.IRON_SWORD, 1},
                        {29, Items.COBBLESTONE, 12}, {31, Items.TORCH, 33}, {35, Items.IRON_PICKAXE, 1}, {40, Items.DIRT, 9},
                        {44, Items.GOLDEN_APPLE, 2}, {47, Items.REDSTONE, 18}, {51, Items.TORCH, 20}, {53, Items.OAK_LOG, 9},
                };
                for (Object[] e : messy) {
                    a.setItem((int) e[0], new ItemStack((Item) e[1], (int) e[2]));
                }
                container(s, chestB).setItem(4, new ItemStack(Items.DIAMOND, 12));
                container(s, chestC).setItem(0, new ItemStack(Items.OAK_PLANKS, 8));
            });

            // 1. Okno skrzyni: pole wyszukiwania i przyciski.
            openBlock(context, connection, chestA);
            context.waitForScreen(ContainerScreen.class);
            context.waitTicks(5);
            shot(context, "01_chest_messy");
            Map<Item, Integer> before = server.computeOnServer(s -> totals(container(s, chestA)));

            // 2. Wyszukiwanie w skrzyni podswietla pasujace sloty; 'E' i Esc nie zamykaja okna, gdy pole jest aktywne.
            context.runOnClient(mc -> {
                SearchField field = find(mc.gui.screen(), SearchField.class, null);
                mc.gui.screen().setFocused(field);
            });
            context.getInput().typeChars("iron");
            context.waitTicks(3);
            shot(context, "02_chest_search");
            context.getInput().pressKey(mc -> mc.keyInventory);
            context.waitTicks(2);
            check(context.computeOnClient(mc -> mc.gui.screen() instanceof ContainerScreen), "E w polu wyszukiwania zamknelo okno");
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(2);
            check(context.computeOnClient(mc -> mc.gui.screen() instanceof ContainerScreen), "Esc w polu wyszukiwania zamknal okno");

            // 3. Sortowanie skrotem klawiszowym (R).
            context.runOnClient(mc -> find(mc.gui.screen(), SearchField.class, null).setValue(""));
            context.getInput().pressKey(StashwiseKeys.SORT);
            connection.waitForServerboundPackets();
            context.waitTicks(5);
            shot(context, "03_chest_sorted");
            server.runOnServer(s -> assertSorted(container(s, chestA), before));

            // 4. Wrzuc pasujace: tylko typy obecne w skrzyni, bez paska szybkiego wyboru.
            server.runOnServer(s -> {
                Inventory inv = firstPlayer(s).getInventory();
                inv.setItem(0, new ItemStack(Items.IRON_INGOT, 4));
                inv.setItem(9, new ItemStack(Items.IRON_INGOT, 10));
                inv.setItem(10, new ItemStack(Items.DIRT, 5));
                inv.setItem(11, new ItemStack(Items.GOLD_INGOT, 3));
                firstPlayer(s).containerMenu.broadcastChanges();
            });
            connection.waitForClientboundPackets();
            context.waitTicks(2);
            pressIcon(context, "stashwise.button.deposit");
            connection.waitForServerboundPackets();
            context.waitTicks(3);
            server.runOnServer(s -> {
                Inventory inv = firstPlayer(s).getInventory();
                check(inv.getItem(9).isEmpty() && inv.getItem(10).isEmpty(), "Wrzuc pasujace nie przenioslo zelaza/ziemi");
                check(inv.getItem(11).is(Items.GOLD_INGOT), "Wrzuc pasujace przenioslo zloto, ktorego nie bylo w skrzyni");
                check(inv.getItem(0).getCount() == 4, "Wrzuc pasujace ruszylo pasek szybkiego wyboru");
            });
            shot(context, "04_chest_deposit_matching");

            // 5. Wez pasujace: uzupelnia jablka.
            server.runOnServer(s -> {
                Inventory inv = firstPlayer(s).getInventory();
                inv.setItem(0, ItemStack.EMPTY);
                inv.setItem(11, ItemStack.EMPTY);
                inv.setItem(12, new ItemStack(Items.APPLE, 1));
                firstPlayer(s).containerMenu.broadcastChanges();
            });
            connection.waitForClientboundPackets();
            context.waitTicks(2);
            pressIcon(context, "stashwise.button.take");
            connection.waitForServerboundPackets();
            context.waitTicks(3);
            server.runOnServer(s -> check(firstPlayer(s).getInventory().countItem(Items.APPLE) == 6, "Wez pasujace nie zabralo jablek"));
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(3);

            // 6. Wrzuc do pobliskich skrzyn (Z), slot 10 zablokowany.
            StashwiseConfig locked = StashwiseConfig.get().copy();
            locked.lockedSlots = new LinkedHashSet<>(Set.of(10));
            StashwiseConfig.apply(locked);
            server.runOnServer(s -> {
                Inventory inv = firstPlayer(s).getInventory();
                inv.clearContent();
                inv.setItem(9, new ItemStack(Items.DIAMOND, 5));
                inv.setItem(10, new ItemStack(Items.DIAMOND, 2));
                inv.setItem(11, new ItemStack(Items.COBBLESTONE, 20));
                inv.setItem(12, new ItemStack(Items.EMERALD, 4));
            });
            connection.waitForClientboundPackets();
            context.getInput().pressKey(StashwiseKeys.DEPOSIT_NEARBY);
            context.waitTicks(5);
            shot(context, "05_deposit_nearby");
            server.runOnServer(s -> {
                Inventory inv = firstPlayer(s).getInventory();
                check(inv.getItem(9).isEmpty(), "Autosort nie przeniosl diamentow");
                check(inv.getItem(10).getCount() == 2, "Autosort ruszyl zablokowany slot");
                check(inv.getItem(11).isEmpty(), "Autosort nie przeniosl bruku");
                check(inv.getItem(12).is(Items.EMERALD), "Autosort przeniosl szmaragdy bez pasujacej skrzyni");
                check(container(s, chestB).countItem(Items.DIAMOND) + container(s, chestA).countItem(Items.DIAMOND) == 20,
                        "Diamenty nie trafily do skrzyn");
            });

            // 7. Wyszukiwanie globalne (Y), Enter obrysowuje wyniki; obrys widac przez sciane.
            context.getInput().pressKey(StashwiseKeys.GLOBAL_SEARCH);
            context.waitForScreen(GlobalSearchScreen.class);
            context.getInput().typeChars("diam");
            context.waitTicks(10);
            shot(context, "06_global_search");
            context.getInput().pressKey(InputConstants.KEY_RETURN);
            context.waitFor(mc -> mc.gui.screen() == null);
            context.getInput().lookAt(chestB);
            context.waitTicks(5);
            shot(context, "07_highlight_through_wall");

            // 8. Crafting ze skrzyn: patyki z desek, ktore leza tylko w skrzyni C.
            server.runCommand("recipe give @a *");
            context.runOnClient(mc -> mc.gui.toastManager().clear());
            openBlock(context, connection, table);
            context.waitForScreen(CraftingScreen.class);
            context.waitTicks(3);
            pressIcon(context, "stashwise.button.craft");
            int displayId = server.computeOnServer(StashwiseClientGameTest::stickDisplayId);
            check(displayId >= 0, "Nie znaleziono receptury patyka");
            context.runOnClient(mc -> mc.gameMode.handlePlaceRecipe(mc.player.containerMenu.containerId, new RecipeDisplayId(displayId), false));
            connection.waitForServerboundPackets();
            context.waitTicks(5);
            shot(context, "08_craft_from_chests");
            server.runOnServer(s -> {
                ServerPlayer player = firstPlayer(s);
                check(player.containerMenu instanceof CraftingMenu, "Stol rzemieslniczy sie zamknal");
                int planksInGrid = 0;
                for (int i = 1; i <= 9; i++) {
                    ItemStack stack = player.containerMenu.getSlot(i).getItem();
                    if (stack.is(Items.OAK_PLANKS)) {
                        planksInGrid += stack.getCount();
                    }
                }
                check(planksInGrid == 2, "W siatce powinny byc 2 deski, jest " + planksInGrid);
                check(container(s, chestC).countItem(Items.OAK_PLANKS) == 6, "Deski nie zostaly wziete ze skrzyni C");
            });
            pressIcon(context, "stashwise.button.craft");
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(3);

            // 9. Ekran ustawien.
            context.setScreen(() -> new ConfigScreen(null));
            context.waitTicks(3);
            shot(context, "09_config_screen");
            context.setScreen(() -> null);

            StashwiseConfig.apply(new StashwiseConfig());
        }
    }

    // ------------------------------------------------------------------ serwer dedykowany

    private void dedicatedServer(ClientGameTestContext context) {
        try (TestDedicatedServerContext server = context.worldBuilder().createServer();
             TestDedicatedServerConnection connection = server.connect()) {
            connection.waitForChunksRender();
            server.runCommand("gamemode survival @a");
            BlockPos p = server.computeOnServer(s -> firstPlayer(s).blockPosition());
            BlockPos chest = p.offset(2, 0, 0);
            setblock(server, chest, "minecraft:chest[facing=west]");
            server.runOnServer(s -> {
                Container c = container(s, chest);
                c.setItem(1, new ItemStack(Items.STONE, 10));
                c.setItem(5, new ItemStack(Items.DIRT, 3));
                c.setItem(9, new ItemStack(Items.STONE, 60));
            });
            Map<Item, Integer> before = server.computeOnServer(s -> totals(container(s, chest)));

            // W otwartej skrzyni wszystko idzie przez klikniecia, wiec dziala na serwerze bez moda.
            openBlock(context, connection, chest);
            context.waitForScreen(ContainerScreen.class);
            context.waitTicks(3);
            context.getInput().pressKey(StashwiseKeys.SORT);
            connection.waitForServerboundPackets();
            context.waitTicks(5);
            shot(context, "10_dedicated_server_sorted");
            server.runOnServer(s -> assertSorted(container(s, chest), before));
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(2);

            // Funkcje globalne na serwerze dedykowanym: tylko komunikat, bez bledu i bez ekranu.
            context.getInput().pressKey(StashwiseKeys.DEPOSIT_NEARBY);
            context.getInput().pressKey(StashwiseKeys.GLOBAL_SEARCH);
            context.waitTicks(3);
            check(context.computeOnClient(mc -> mc.gui.screen() == null), "Na serwerze otworzyl sie ekran wyszukiwania globalnego");
            shot(context, "11_dedicated_server_message");
        }
    }

    // ------------------------------------------------------------------ pomocnicze

    private static ServerPlayer firstPlayer(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static Container container(MinecraftServer server, BlockPos pos) {
        BlockEntity be = server.overworld().getBlockEntity(pos);
        if (!(be instanceof Container single)) {
            throw new AssertionError("Brak kontenera w " + pos);
        }
        BlockState state = server.overworld().getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock chestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            Container combined = ChestBlock.getContainer(chestBlock, state, server.overworld(), pos, true);
            if (combined != null) {
                return combined;
            }
        }
        return single;
    }

    private static void setblock(TestServerContext server, BlockPos pos, String block) {
        server.runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block);
    }

    private static void openBlock(ClientGameTestContext context, TestServerConnection connection, BlockPos pos) {
        context.getInput().lookAt(pos);
        context.waitTick();
        context.getInput().pressKey(mc -> mc.keyUse);
        connection.waitForServerboundPackets();
        connection.waitForClientboundPackets();
    }

    private static Map<Item, Integer> totals(Container container) {
        Map<Item, Integer> m = new HashMap<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (!s.isEmpty()) {
                m.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }
        return m;
    }

    private static void assertSorted(Container container, Map<Item, Integer> before) {
        check(totals(container).equals(before), "Sortowanie zmienilo zawartosc: " + before + " -> " + totals(container));
        boolean gap = false;
        Map<Item, Integer> partial = new HashMap<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (s.isEmpty()) {
                gap = true;
                continue;
            }
            check(!gap, "Dziura w posortowanej skrzyni na slocie " + i);
            if (s.getCount() < s.getMaxStackSize()) {
                partial.merge(s.getItem(), 1, Integer::sum);
            }
        }
        partial.forEach((item, n) -> check(n == 1, "Niescalone stacki: " + BuiltInRegistries.ITEM.getKey(item)));
    }

    private static int stickDisplayId(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        for (int i = 0; i < 100_000; i++) {
            RecipeManager.ServerDisplayInfo info = manager.getRecipeFromDisplay(new RecipeDisplayId(i));
            if (info == null) {
                return -1;
            }
            if (info.parent().id().identifier().getPath().equals("stick")) {
                return i;
            }
        }
        return -1;
    }

    private static <T> T find(Screen screen, Class<T> type, String translationKey) {
        for (GuiEventListener child : screen.children()) {
            if (!type.isInstance(child)) {
                continue;
            }
            if (translationKey == null) {
                return type.cast(child);
            }
            if (child instanceof IconButton b && b.getMessage().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals(translationKey)) {
                return type.cast(child);
            }
        }
        throw new AssertionError("Nie znaleziono " + type.getSimpleName() + " " + translationKey + " na " + screen);
    }

    private static void pressIcon(ClientGameTestContext context, String key) {
        context.runOnClient(mc -> {
            IconButton button = find(mc.gui.screen(), IconButton.class, key);
            check(button.active, "Przycisk " + key + " jest wylaczony");
            button.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Zrzut ekranu bez powiadomien (osiagniecia, przepisy, czat bez podpisu), ktore zaslaniaja interfejs moda. */
    private static void shot(ClientGameTestContext context, String name) {
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.takeScreenshot(name);
    }
}
