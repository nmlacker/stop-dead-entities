package local.stopdeadentities;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public enum Visual { VANILLA, FADE, INSTANT }
    public enum Curve { LINEAR, FAST_START, SLOW_START }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stopdeadentities.json");
    private static Config instance;

    public boolean enabled = true;

    /** Independent of {@link #visual}: applies in every mode. */
    public boolean clickThrough = true;
    public Visual visual = Visual.FADE;

    public int fadeDelayTicks = 0;
    public int fadeDurationTicks = 8;
    public Curve fadeCurve = Curve.LINEAR;

    public boolean removeTipOver = false;
    public boolean removeRedTint = false;
    public boolean removePoofParticles = false;

    public boolean fadeSounds = true;
    public int soundFadeTicks = 10;
    public boolean soundPitchDrop = true;

    public boolean affectPlayers = true;
    public boolean affectBosses = false;
    public List<String> excludedEntities = new ArrayList<>();

    public static Config get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Config load() {
        Config config = null;
        if (Files.exists(FILE)) {
            try {
                config = GSON.fromJson(Files.readString(FILE), Config.class);
            } catch (IOException | RuntimeException e) {
                StopDeadEntities.LOGGER.error("Could not read {}, using defaults", FILE, e);
            }
        }
        if (config == null) config = new Config();
        config.sanitize();
        return config;
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            StopDeadEntities.LOGGER.error("Could not save {}", FILE, e);
        }
    }

    private void sanitize() {
        if (visual == null) visual = Visual.FADE;
        if (fadeCurve == null) fadeCurve = Curve.LINEAR;
        if (excludedEntities == null) excludedEntities = new ArrayList<>();
        fadeDelayTicks = Math.clamp(fadeDelayTicks, 0, 19);
        fadeDurationTicks = Math.clamp(fadeDurationTicks, 1, 20);
        soundFadeTicks = Math.clamp(soundFadeTicks, 0, 100);
    }
}
