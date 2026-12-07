package io.github.r3pentless.stashwise.clienttest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import io.github.r3pentless.stashwise.client.ConfigScreen;
import io.github.r3pentless.stashwise.client.GlobalSearchScreen;
import io.github.r3pentless.stashwise.client.IconButton;
import io.github.r3pentless.stashwise.client.SearchField;
import io.github.r3pentless.stashwise.client.StashwiseKeys;
import io.github.r3pentless.stashwise.config.StashwiseConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Test end-to-end klienta NeoForge (odpowiednik testu Fabric): tworzy swiat jednoosobowy, symuluje klawisze, klikniecia
 * i pisanie, sprawdza stan po stronie serwera i robi zrzuty ekranu do build/run/clientTest/screenshots.
 * Mod ladowany tylko przez ./gradlew :neoforge:runClientTest, nie trafia do jara. Konczy proces kodem 0 albo 1.
 */
@Mod(value = "stashwise_clienttest", dist = Dist.CLIENT)
public class StashwiseNeoForgeClientTest {

    private static final Logger LOG = LogUtils.getLogger();
    private static final AtomicLong TICKS = new AtomicLong();
    private static final long TIMEOUT_MS = 8 * 60_000;

    private Path screenshots;
    private int shotIndex;

    public StashwiseNeoForgeClientTest() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> TICKS.incrementAndGet());
        Thread runner = new Thread(this::runGuarded, "stashwise-client-test");
        runner.setDaemon(true);
        runner.start();
        Thread watchdog = new Thread(() -> {
            sleep(TIMEOUT_MS);
            LOG.error("STASHWISE CLIENT TEST: TIMEOUT");
            Runtime.getRuntime().halt(2);
        }, "stashwise-client-test-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private void runGuarded() {
        try {
            run();
            LOG.info("STASHWISE CLIENT TEST: PASSED ({} screenshots)", shotIndex);
            Runtime.getRuntime().halt(0);
        } catch (Throwable t) {
            LOG.error("STASHWISE CLIENT TEST: FAILED", t);
            Runtime.getRuntime().halt(1);
        }
    }

    // ------------------------------------------------------------------ scenariusz

    private void run() throws Exception {
        waitFor(mc -> mc.gui.overlay() == null && mc.gui.screen() != null, "ekran tytulowy");
        screenshots = client(mc -> mc.gameDirectory.toPath().resolve("screenshots"));
        Files.createDirectories(screenshots);
        clientRun(mc -> {
            mc.options.pauseOnLostFocus = false;
            mc.options.onboardAccessibility = false;
            mc.getWindow().setWindowed(1280, 720);
        });
        StashwiseConfig.apply(new StashwiseConfig());
        waitTicks(10);

        clientRun(mc -> {
            try {
                String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), "stashwise-test", "");
                LevelSettings settings = new LevelSettings(folder, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                        true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(folder, settings, new WorldOptions(1L, false, false),
                        WorldPresets::createTestWorldDimensions, new TitleScreen());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitFor(mc -> mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null,
                "wejscie do swiata");
        waitTicks(60);
        command("time set day");
        command("weather clear");
        command("gamerule show_advancement_messages false");

        BlockPos p = server(s -> firstPlayer(s).blockPosition());
        BlockPos chestA = p.offset(2, 0, 0);
        BlockPos chestB = p.offset(-4, 0, 0);
        BlockPos chestC = p.offset(0, 0, -3);
        BlockPos table = p.offset(0, 0, 2);
        setblock(chestA, "minecraft:chest[facing=west,type=left]");
        setblock(chestA.north(), "minecraft:chest[facing=west,type=right]");
        setblock(chestB, "minecraft:chest[facing=east]");
        setblock(chestC, "minecraft:chest[facing=south]");
        setblock(table, "minecraft:crafting_table");
        command("fill " + (p.getX() - 3) + " " + p.getY() + " " + (p.getZ() - 1) + " "
                + (p.getX() - 3) + " " + (p.getY() + 2) + " " + (p.getZ() + 1) + " minecraft:stone_bricks");
        serverRun(s -> {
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
        waitTicks(5);

        // 1. Okno skrzyni: pole wyszukiwania i przyciski (ScreenEvent.Init.Post).
        openBlock(chestA);
        waitFor(mc -> mc.gui.screen() instanceof ContainerScreen, "okno skrzyni");
        waitTicks(5);
        check(client(mc -> countIcons(mc.gui.screen())) == 4, "W oknie skrzyni powinny byc 4 przyciski");
        shot("01_chest_messy");
        Map<Item, Integer> before = server(s -> totals(container(s, chestA)));

        // 2. Klikniecie myszka w pole (MouseButtonPressed), pisanie (charTyped), E i Esc nie zamykaja okna (KeyPressed.Pre).
        clickAt(client(mc -> centerOf(find(mc.gui.screen(), SearchField.class, null))));
        check(client(mc -> find(mc.gui.screen(), SearchField.class, null).isFocused()), "Klikniecie nie aktywowalo pola");
        typeChars("iron");
        waitTicks(3);
        check(client(mc -> find(mc.gui.screen(), SearchField.class, null).getValue().equals("iron")), "Pole nie dostalo tekstu");
        shot("02_chest_search");
        pressKey(client(mc -> mc.options.keyInventory));
        waitTicks(2);
        check(client(mc -> mc.gui.screen() instanceof ContainerScreen), "E w polu wyszukiwania zamknelo okno");
        pressKey(InputConstants.KEY_ESCAPE);
        waitTicks(2);
        check(client(mc -> mc.gui.screen() instanceof ContainerScreen), "Esc w polu wyszukiwania zamknal okno");
        check(client(mc -> !find(mc.gui.screen(), SearchField.class, null).isFocused()), "Esc nie zdjal fokusu z pola");

        // 3. Sortowanie klawiszem R.
        clientRun(mc -> find(mc.gui.screen(), SearchField.class, null).setValue(""));
        pressKey(StashwiseKeys.SORT);
        waitTicks(10);
        shot("03_chest_sorted");
        serverRun(s -> assertSorted(container(s, chestA), before));

        // 4. Wrzuc pasujace.
        serverRun(s -> {
            Inventory inv = firstPlayer(s).getInventory();
            inv.setItem(0, new ItemStack(Items.IRON_INGOT, 4));
            inv.setItem(9, new ItemStack(Items.IRON_INGOT, 10));
            inv.setItem(10, new ItemStack(Items.DIRT, 5));
            inv.setItem(11, new ItemStack(Items.GOLD_INGOT, 3));
            firstPlayer(s).containerMenu.broadcastChanges();
        });
        waitTicks(5);
        pressIcon("stashwise.button.deposit");
        waitTicks(10);
        serverRun(s -> {
            Inventory inv = firstPlayer(s).getInventory();
            check(inv.getItem(9).isEmpty() && inv.getItem(10).isEmpty(), "Wrzuc pasujace nie przenioslo zelaza/ziemi");
            check(inv.getItem(11).is(Items.GOLD_INGOT), "Wrzuc pasujace przenioslo zloto");
            check(inv.getItem(0).getCount() == 4, "Wrzuc pasujace ruszylo pasek szybkiego wyboru");
        });
        shot("04_chest_deposit_matching");

        // 5. Wez pasujace.
        serverRun(s -> {
            Inventory inv = firstPlayer(s).getInventory();
            inv.setItem(0, ItemStack.EMPTY);
            inv.setItem(11, ItemStack.EMPTY);
            inv.setItem(12, new ItemStack(Items.APPLE, 1));
            firstPlayer(s).containerMenu.broadcastChanges();
        });
        waitTicks(5);
        pressIcon("stashwise.button.take");
        waitTicks(10);
        serverRun(s -> check(firstPlayer(s).getInventory().countItem(Items.APPLE) == 6, "Wez pasujace nie zabralo jablek"));
        pressKey(InputConstants.KEY_ESCAPE);
        waitTicks(5);
        check(client(mc -> mc.gui.screen() == null), "Esc bez aktywnego pola nie zamknal skrzyni");

        // 6. Wrzuc do pobliskich skrzyn (Z) przez magazyn NeoForge (Capabilities.Item.BLOCK), slot 10 zablokowany.
        StashwiseConfig locked = StashwiseConfig.get().copy();
        locked.lockedSlots = new LinkedHashSet<>(Set.of(10));
        StashwiseConfig.apply(locked);
        serverRun(s -> {
            Inventory inv = firstPlayer(s).getInventory();
            inv.clearContent();
            inv.setItem(9, new ItemStack(Items.DIAMOND, 5));
            inv.setItem(10, new ItemStack(Items.DIAMOND, 2));
            inv.setItem(11, new ItemStack(Items.COBBLESTONE, 20));
            inv.setItem(12, new ItemStack(Items.EMERALD, 4));
        });
        waitTicks(5);
        pressKey(StashwiseKeys.DEPOSIT_NEARBY);
        waitTicks(10);
        shot("05_deposit_nearby");
        serverRun(s -> {
            Inventory inv = firstPlayer(s).getInventory();
            check(inv.getItem(9).isEmpty(), "Wrzucanie nie przenioslo diamentow");
            check(inv.getItem(10).getCount() == 2, "Wrzucanie ruszylo zablokowany slot");
            check(inv.getItem(11).isEmpty(), "Wrzucanie nie przenioslo bruku");
            check(inv.getItem(12).is(Items.EMERALD), "Wrzucanie przenioslo szmaragdy bez pasujacej skrzyni");
            check(container(s, chestB).countItem(Items.DIAMOND) + container(s, chestA).countItem(Items.DIAMOND) == 20,
                    "Diamenty nie trafily do skrzyn");
        });

        // 7. Wyszukiwanie globalne (Y), Enter obrysowuje wyniki.
        pressKey(StashwiseKeys.GLOBAL_SEARCH);
        waitFor(mc -> mc.gui.screen() instanceof GlobalSearchScreen, "ekran wyszukiwania globalnego");
        typeChars("diam");
        waitTicks(10);
        shot("06_global_search");
        pressKey(InputConstants.KEY_RETURN);
        waitFor(mc -> mc.gui.screen() == null, "zamkniecie wyszukiwania po Enter");
        clientRun(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(chestB)));
        waitTicks(5);
        shot("07_highlight_through_wall");

        // 8. Crafting ze skrzyn (mixin na serwerze zintegrowanym).
        command("recipe give @a *");
        waitTicks(5);
        openBlock(table);
        waitFor(mc -> mc.gui.screen() instanceof CraftingScreen, "stol rzemieslniczy");
        waitTicks(3);
        pressIcon("stashwise.button.craft");
        waitTicks(5);
        int displayId = server(StashwiseNeoForgeClientTest::stickDisplayId);
        check(displayId >= 0, "Nie znaleziono receptury patyka");
        clientRun(mc -> mc.gameMode.handlePlaceRecipe(mc.player.containerMenu.containerId, new RecipeDisplayId(displayId), false));
        waitTicks(10);
        shot("08_craft_from_chests");
        serverRun(s -> {
            ServerPlayer player = firstPlayer(s);
            check(player.containerMenu instanceof CraftingMenu, "Stol rzemieslniczy sie zamknal");
            int planks = 0;
            for (int i = 1; i <= 9; i++) {
                ItemStack stack = player.containerMenu.getSlot(i).getItem();
                if (stack.is(Items.OAK_PLANKS)) {
                    planks += stack.getCount();
                }
            }
            check(planks == 2, "W siatce powinny byc 2 deski, jest " + planks);
            check(container(s, chestC).countItem(Items.OAK_PLANKS) == 6, "Deski nie zostaly wziete ze skrzyni C");
        });
        pressIcon("stashwise.button.craft");
        pressKey(InputConstants.KEY_ESCAPE);
        waitTicks(3);

        // 9. Ekran ustawien.
        clientRun(mc -> mc.gui.setScreen(new ConfigScreen(null)));
        waitTicks(5);
        shot("09_config_screen");
        clientRun(mc -> mc.gui.setScreen(null));
        StashwiseConfig.apply(new StashwiseConfig());
        waitTicks(2);
    }

    // ------------------------------------------------------------------ watki i czekanie

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static <T> T client(Function<Minecraft, T> fn) {
        return mc().submit(() -> fn.apply(mc())).join();
    }

    private static void clientRun(Consumer<Minecraft> fn) {
        client(mc -> {
            fn.accept(mc);
            return null;
        });
    }

    private static <T> T server(Function<MinecraftServer, T> fn) {
        MinecraftServer s = mc().getSingleplayerServer();
        return s.submit(() -> fn.apply(s)).join();
    }

    private static void serverRun(Consumer<MinecraftServer> fn) {
        server(s -> {
            fn.accept(s);
            return null;
        });
    }

    private static void command(String command) {
        serverRun(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), command));
    }

    private static void waitTicks(int n) {
        long target = TICKS.get() + n;
        while (TICKS.get() < target) {
            sleep(5);
        }
    }

    private static void waitFor(Predicate<Minecraft> condition, String what) {
        long deadline = System.currentTimeMillis() + 120_000;
        while (!(mc() != null && client(condition::test))) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Nie doczekano sie: " + what);
            }
            sleep(50);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------ wejscie

    private static void pressKey(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        check(key.getType() == InputConstants.Type.KEYBOARD,
                "Klawisz " + mapping.getName() + " nie jest klawiszem klawiatury");
        pressKey(key.getValue());
    }

    private static void pressKey(int keyCode) {
        clientRun(mc -> {
            long window = mc.getWindow().handle();
            mc.keyboardHandler.keyPress(window, InputConstants.PRESS, new KeyEvent(keyCode, 0, 0));
            mc.keyboardHandler.keyPress(window, InputConstants.RELEASE, new KeyEvent(keyCode, 0, 0));
        });
        waitTicks(1);
    }

    private static void typeChars(String text) {
        text.codePoints().forEach(c -> {
            clientRun(mc -> mc.keyboardHandler.charTyped(mc.getWindow().handle(), new CharacterEvent(c)));
            waitTicks(1);
        });
    }

    /** Klikniecie lewym przyciskiem w punkcie GUI (wspolrzedne przeskalowane). */
    private static void clickAt(double[] gui) {
        clientRun(mc -> {
            long window = mc.getWindow().handle();
            double scale = mc.getWindow().getGuiScale();
            mc.mouseHandler.onMove(window, gui[0] * scale, gui[1] * scale, 0, 0);
            mc.mouseHandler.onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), InputConstants.PRESS);
            mc.mouseHandler.onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), InputConstants.RELEASE);
        });
        waitTicks(2);
    }

    private static double[] centerOf(SearchField field) {
        return new double[]{field.getX() + field.getWidth() / 2.0, field.getY() + field.getHeight() / 2.0};
    }

    private static void openBlock(BlockPos pos) {
        clientRun(mc -> {
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(pos));
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        });
        waitTicks(5);
    }

    private static void pressIcon(String key) {
        clickAt(client(mc -> {
            IconButton button = find(mc.gui.screen(), IconButton.class, key);
            check(button.active, "Przycisk " + key + " jest wylaczony");
            return new double[]{button.getX() + 6, button.getY() + 6};
        }));
    }

    private void shot(String name) {
        String file = String.format("%04d_%s.png", shotIndex++, name);
        clientRun(mc -> mc.mouseHandler.onMove(mc.getWindow().handle(), 1, 1, 0, 0));
        waitTicks(1);
        clientRun(mc -> {
            mc.gui.toastManager().clear();
            Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
                try (image) {
                    image.writeToFile(screenshots.resolve(file));
                } catch (Exception e) {
                    LOG.error("Zrzut {} nie zapisany", file, e);
                }
            });
        });
        waitTicks(3);
    }

    // ------------------------------------------------------------------ swiat

    private static ServerPlayer firstPlayer(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void setblock(BlockPos pos, String block) {
        command("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block);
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

    private static int countIcons(Screen screen) {
        int n = 0;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof IconButton) {
                n++;
            }
        }
        return n;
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
