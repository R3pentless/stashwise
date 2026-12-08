package io.github.r3pentless.stashwise.config;

import io.github.r3pentless.stashwise.Stashwise;
import io.github.r3pentless.stashwise.logic.SortMode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Konfiguracja moda w {@code config/stashwise.toml}. Jedna instancja, podmieniana atomowo przy przeladowaniu,
 * wiec watek serwera zintegrowanego i watek klienta zawsze widza spojny komplet wartosci.
 */
public final class StashwiseConfig {

    public static final String FILE_NAME = "stashwise.toml";

    private static volatile StashwiseConfig current = new StashwiseConfig();
    private static Path file;

    public int searchRadius = 24;
    public int craftRadius = 8;
    public int depositRadius = 8;
    public int maxChestsScanned = 64;
    public int cacheMillis = 500;
    public boolean enableGlobalSearch = true;
    public boolean enableAutoDeposit = true;
    public boolean enableCraftFromChests = true;
    public boolean showButtons = true;
    public int highlightSeconds = 10;
    public String highlightColor = "#FFC83D";
    public List<String> excludedBlocks = new ArrayList<>();
    public SortMode sortMode = SortMode.CATEGORY;
    public Set<Integer> lockedSlots = new LinkedHashSet<>();

    public static StashwiseConfig get() {
        return current;
    }

    /** Wczytuje config z katalogu; brakujacy plik tworzy z wartosciami domyslnymi. */
    public static synchronized void init(Path configDir) {
        file = configDir.resolve(FILE_NAME);
        reload();
    }

    /** Ponownie czyta plik. Zwraca komunikat bledu albo {@code null}, gdy wszystko w porzadku. */
    public static synchronized String reload() {
        if (file == null) {
            return "config not initialised";
        }
        try {
            if (Files.notExists(file)) {
                current = new StashwiseConfig();
                save();
                return null;
            }
            StashwiseConfig loaded = fromMap(TomlLite.parse(Files.readString(file, StandardCharsets.UTF_8)));
            current = loaded;
            // Dopisuje nowe klucze z kolejnych wersji i poprawione (przyciete) wartosci.
            save();
            return null;
        } catch (TomlLite.ParseException | IOException e) {
            Stashwise.LOG.warn("Nie udalo sie wczytac {}: {}", file, e.getMessage());
            return e.getMessage();
        }
    }

    /** Zapisuje biezacy config z opisami pol. */
    public static synchronized void save() {
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, current.toToml(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Stashwise.LOG.warn("Nie udalo sie zapisac {}: {}", file, e.getMessage());
        }
    }

    /** Podmienia config (np. z ekranu ustawien) i zapisuje go. */
    public static synchronized void apply(StashwiseConfig updated) {
        updated.clamp();
        current = updated;
        save();
    }

    public StashwiseConfig copy() {
        StashwiseConfig c = new StashwiseConfig();
        c.searchRadius = searchRadius;
        c.craftRadius = craftRadius;
        c.depositRadius = depositRadius;
        c.maxChestsScanned = maxChestsScanned;
        c.cacheMillis = cacheMillis;
        c.enableGlobalSearch = enableGlobalSearch;
        c.enableAutoDeposit = enableAutoDeposit;
        c.enableCraftFromChests = enableCraftFromChests;
        c.showButtons = showButtons;
        c.highlightSeconds = highlightSeconds;
        c.highlightColor = highlightColor;
        c.excludedBlocks = new ArrayList<>(excludedBlocks);
        c.sortMode = sortMode;
        c.lockedSlots = new LinkedHashSet<>(lockedSlots);
        return c;
    }

    static StashwiseConfig fromMap(Map<String, Object> map) {
        StashwiseConfig c = new StashwiseConfig();
        c.searchRadius = intValue(map, "searchRadius", c.searchRadius);
        c.craftRadius = intValue(map, "craftRadius", c.craftRadius);
        c.depositRadius = intValue(map, "depositRadius", c.depositRadius);
        c.maxChestsScanned = intValue(map, "maxChestsScanned", c.maxChestsScanned);
        c.cacheMillis = intValue(map, "cacheMillis", c.cacheMillis);
        c.enableGlobalSearch = boolValue(map, "enableGlobalSearch", c.enableGlobalSearch);
        c.enableAutoDeposit = boolValue(map, "enableAutoDeposit", c.enableAutoDeposit);
        c.enableCraftFromChests = boolValue(map, "enableCraftFromChests", c.enableCraftFromChests);
        c.showButtons = boolValue(map, "showButtons", c.showButtons);
        c.highlightSeconds = intValue(map, "highlightSeconds", c.highlightSeconds);
        if (map.get("highlightColor") instanceof String s) {
            c.highlightColor = s;
        }
        if (map.get("excludedBlocks") instanceof List<?> list) {
            c.excludedBlocks = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof String s && !s.isBlank()) {
                    c.excludedBlocks.add(s.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        if (map.get("sortMode") instanceof String s) {
            c.sortMode = SortMode.parse(s, c.sortMode);
        }
        if (map.get("lockedSlots") instanceof List<?> list) {
            c.lockedSlots = new LinkedHashSet<>();
            for (Object o : list) {
                if (o instanceof Long l && l >= 0 && l < 36) {
                    c.lockedSlots.add(l.intValue());
                }
            }
        }
        c.clamp();
        return c;
    }

    void clamp() {
        searchRadius = clamp(searchRadius, 1, 64);
        craftRadius = clamp(craftRadius, 1, 32);
        depositRadius = clamp(depositRadius, 1, 32);
        maxChestsScanned = clamp(maxChestsScanned, 1, 512);
        cacheMillis = clamp(cacheMillis, 0, 5000);
        highlightSeconds = clamp(highlightSeconds, 1, 120);
        if (parseColor(highlightColor) == null) {
            highlightColor = "#FFC83D";
        }
    }

    /** Kolor obrysu jako ARGB (pelna nieprzezroczystosc). */
    public int highlightArgb() {
        Integer rgb = parseColor(highlightColor);
        return 0xFF000000 | (rgb == null ? 0xFFC83D : rgb);
    }

    static Integer parseColor(String hex) {
        if (hex == null) {
            return null;
        }
        String h = hex.trim();
        if (h.startsWith("#")) {
            h = h.substring(1);
        }
        if (!h.matches("[0-9a-fA-F]{6}")) {
            return null;
        }
        return Integer.parseInt(h, 16);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int intValue(Map<String, Object> map, String key, int fallback) {
        return map.get(key) instanceof Long l ? (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, l)) : fallback;
    }

    private static boolean boolValue(Map<String, Object> map, String key, boolean fallback) {
        return map.get(key) instanceof Boolean b ? b : fallback;
    }

    String toToml() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Stashwise configuration. Reload in game with /stashwise reload.\n");
        sb.append("# Konfiguracja Stashwise. Przeladowanie w grze: /stashwise reload.\n\n");
        entry(sb, "searchRadius", searchRadius, "Radius in blocks for global search (1-64).");
        entry(sb, "craftRadius", craftRadius, "Radius in blocks for crafting from nearby chests (1-32).");
        entry(sb, "depositRadius", depositRadius, "Radius in blocks for 'deposit to nearby chests' (1-32).");
        entry(sb, "maxChestsScanned", maxChestsScanned, "Maximum containers scanned per action, nearest first (1-512).");
        entry(sb, "cacheMillis", cacheMillis, "How long scan results are reused, in milliseconds (0-5000).");
        entry(sb, "enableGlobalSearch", enableGlobalSearch, "Enable global search across nearby chests.");
        entry(sb, "enableAutoDeposit", enableAutoDeposit, "Enable 'deposit to nearby chests'.");
        entry(sb, "enableCraftFromChests", enableCraftFromChests, "Enable the 'Use chests' toggle in the crafting table.");
        entry(sb, "showButtons", showButtons, "Show Stashwise buttons in chest screens (key bindings work either way).");
        entry(sb, "highlightSeconds", highlightSeconds, "How long a found chest stays outlined, in seconds (1-120).");
        entry(sb, "highlightColor", highlightColor, "Outline colour as #RRGGBB.");
        entry(sb, "excludedBlocks", excludedBlocks, "Block ids Stashwise ignores, e.g. [\"minecraft:barrel\"].");
        entry(sb, "sortMode", sortMode.name(), "CATEGORY, NAME, COUNT or ID.");
        entry(sb, "lockedSlots", new ArrayList<>(lockedSlots),
                "Locked player inventory slots (0-8 hotbar, 9-35 main). Toggle in game with the lock key + click.");
        return sb.toString();
    }

    private static void entry(StringBuilder sb, String key, Object value, String comment) {
        sb.append("# ").append(comment).append('\n');
        sb.append(key).append(" = ").append(TomlLite.format(value)).append("\n\n");
    }
}
