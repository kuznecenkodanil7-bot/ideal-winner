package dev.raidmine.stafftool.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.raidmine.stafftool.RaidMineStaffMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("raidmine-staff.json");

    public boolean hudEnabled = true;
    public int hudYOffset = 8; // legacy, kept for config migration
    public float hudX = 0.5F;
    public float hudY = 0.015F;
    public float hudScale = 0.90F;
    public boolean requireConfirmation = true;
    public boolean restrictToRaidMine = true;
    public List<String> allowedAddressFragments = new ArrayList<>(List.of("raidmine"));

    public String warnCommand = "warn {player} {reason}";
    public String muteCommand = "mute {player} {duration} {reason}";
    public String banCommand = "ban {player} {duration} {reason}";
    public String permanentBanCommand = "ban {player} permanent {reason}";
    public String kickCommand = "kick {player} {reason}";

    public static ModConfig load() {
        if (!Files.exists(PATH)) {
            ModConfig created = new ModConfig();
            created.save();
            return created;
        }

        try (Reader reader = Files.newBufferedReader(PATH)) {
            ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
            if (loaded == null) {
                loaded = new ModConfig();
            }
            loaded.normalize();
            return loaded;
        } catch (Exception exception) {
            RaidMineStaffMod.LOGGER.error("Could not read {}. Defaults will be used.", PATH, exception);
            return new ModConfig();
        }
    }

    public void save() {
        normalize();
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException exception) {
            RaidMineStaffMod.LOGGER.error("Could not save {}", PATH, exception);
        }
    }

    private void normalize() {
        hudYOffset = Math.max(0, Math.min(120, hudYOffset));
        hudX = clamp(hudX, 0F, 1F, 0.5F);
        hudY = clamp(hudY, 0F, 1F, 0.015F);
        hudScale = clamp(hudScale, 0.65F, 1.60F, 0.90F);
        if (allowedAddressFragments == null || allowedAddressFragments.isEmpty()) {
            allowedAddressFragments = new ArrayList<>(List.of("raidmine"));
        }
        warnCommand = fallback(warnCommand, "warn {player} {reason}");
        muteCommand = fallback(muteCommand, "mute {player} {duration} {reason}");
        banCommand = fallback(banCommand, "ban {player} {duration} {reason}");
        permanentBanCommand = fallback(permanentBanCommand, "ban {player} permanent {reason}");
        kickCommand = fallback(kickCommand, "kick {player} {reason}");
    }

    private static float clamp(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static String fallback(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
