package io.github.profetgit.snappyblocks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * `config/snappy_blocks.json`, re-read when the file changes (PRD §5.6). Unknown keys are kept and missing keys get
 * their defaults (PRD §8).
 */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = SnappyBlocks.platform().configDir().resolve(SnappyBlocks.ID + ".json");

    public boolean enabled = true;
    public boolean pop = true;
    /** The placing animation while `pop` is on: "pop", "twirl" or "drop" ({@code pop/Place}). */
    public String popStyle = "pop";
    /** 40-150 (%): how fast a placed block grows into place ({@code pop/Pops}). */
    public int popSpeed = 100;
    public boolean pulse = true;
    /** The mining animation while `pulse` is on: "pulse", "shake" or "wobble" ({@code pulse/Pulses}). */
    public String pulseStyle = "pulse";
    /** 25-150 (%): 100 moves the block once per hit, higher does that quicker; lower is one slow, unbroken movement. */
    public int pulseSpeed = 100;
    /** 25-200 (%): how strong the mining animation is: how far the block moves and how hard hit chips fly. */
    public int pulseStrength = 100;
    public boolean burst = true;
    /** The break animation while `burst` is on: "burst" or "twirl" ({@code burst/Break}). */
    public String breakStyle = "burst";
    /** 50-150 (%): how fast the break animation plays; slower leaves its first beat as quick ({@code burst/Break}). */
    public int breakSpeed = 100;
    /** 25-200 (%): how strong the break animation is: how far the block moves, how many chips fly and how far. */
    public int breakStrength = 100;
    /** The mod's own chips of a break and of mining hits ("Snappy chips"). Off leaves vanilla's and other mods'. */
    public boolean chips = true;
    /** What happens where a block is placed: "off", "bits", "poof", "shockwave" or "explosion" ({@code burst/Puff}). */
    public String placeEffect = "off";
    /** 25-200 (%): how strong the placing effect is: how many pieces or clouds, how far they go, how solid dust is. */
    public int placeStrength = 100;
    /** Block particles (the mod's chips and vanilla's crumbs) as small cubes instead of flat quads. */
    public boolean cubes = false;
    public boolean items = true;
    public boolean pickup = true;
    /** How a drop lands while `items` is on: "hop" or "slime" ({@code item/ItemFx}). */
    public String landingStyle = "slime";
    /** 50-150 (%), scales every amplitude. */
    public int intensity = 100;
    /** Reduced motion: amplitudes x0.3, no hit-stop, no hop. */
    public boolean calm = false;
    /** Feel numbers (see {@link Tune}); missing keys take the defaults. */
    public Map<String, Double> tune = new LinkedHashMap<>(Tune.DEFAULTS);

    private static Config current = new Config();
    private static long stamp = -1;
    private static int poll;

    public static Config get() {
        return current;
    }

    static void load() {
        JsonObject raw = new JsonObject();
        try {
            if (Files.exists(FILE)) {
                JsonElement e = JsonParser.parseString(Files.readString(FILE));
                if (e.isJsonObject()) raw = e.getAsJsonObject();
            }
        } catch (IOException | RuntimeException e) {
            SnappyBlocks.LOG.warn("Snappy Blocks: config unreadable, using defaults ({})", e.toString());
        }
        Config c;
        try {
            c = GSON.fromJson(raw, Config.class);
        } catch (RuntimeException e) {
            SnappyBlocks.LOG.warn("Snappy Blocks: config has a bad value, using defaults ({})", e.toString());
            c = new Config();
        }
        c.intensity = Math.clamp(c.intensity, 50, 150);
        c.placeStrength = Math.clamp(c.placeStrength, 25, 200);
        c.breakStrength = Math.clamp(c.breakStrength, 25, 200);
        c.pulseStrength = Math.clamp(c.pulseStrength, 25, 200);
        c.pulseSpeed = Math.clamp(c.pulseSpeed, 25, 150);
        c.popSpeed = Math.clamp(c.popSpeed, 40, 150);
        c.breakSpeed = Math.clamp(c.breakSpeed, 50, 150);
        if (c.tune == null) c.tune = new LinkedHashMap<>();
        for (var e : Tune.DEFAULTS.entrySet()) c.tune.putIfAbsent(e.getKey(), e.getValue());
        current = c;
        write(c, raw);
    }

    /** Writes the settings screen's changes: unknown keys in the file stay. */
    public static synchronized void save() {
        JsonObject raw = new JsonObject();
        try {
            if (Files.exists(FILE)) {
                JsonElement e = JsonParser.parseString(Files.readString(FILE));
                if (e.isJsonObject()) raw = e.getAsJsonObject();
            }
        } catch (IOException | RuntimeException ignored) {
        }
        current.intensity = Math.clamp(current.intensity, 50, 150);
        current.placeStrength = Math.clamp(current.placeStrength, 25, 200);
        current.breakStrength = Math.clamp(current.breakStrength, 25, 200);
        current.pulseStrength = Math.clamp(current.pulseStrength, 25, 200);
        current.pulseSpeed = Math.clamp(current.pulseSpeed, 25, 150);
        current.popSpeed = Math.clamp(current.popSpeed, 40, 150);
        current.breakSpeed = Math.clamp(current.breakSpeed, 50, 150);
        write(current, raw);
    }

    private static void write(Config c, JsonObject raw) {
        JsonObject merged = GSON.toJsonTree(c).getAsJsonObject();
        for (String k : raw.keySet()) if (!merged.has(k)) merged.add(k, raw.get(k));
        try {
            Files.createDirectories(FILE.getParent());
            String text = GSON.toJson(merged);
            if (!Files.exists(FILE) || !Files.readString(FILE).equals(text)) Files.writeString(FILE, text);
            stamp = Files.getLastModifiedTime(FILE).toMillis();
        } catch (IOException e) {
            SnappyBlocks.LOG.warn("Snappy Blocks: could not write the config ({})", e.toString());
        }
    }

    /** Every 40 client ticks: reload when the file's modification time changed. */
    static void pollReload() {
        if (++poll < 40) return;
        poll = 0;
        try {
            if (Files.exists(FILE) && Files.getLastModifiedTime(FILE).toMillis() != stamp) load();
        } catch (IOException ignored) {
        }
    }

    /** The intensity as a factor, with Calm applied. */
    public double amplitude() {
        return intensity / 100.0 * (calm ? 0.3 : 1.0);
    }
}
