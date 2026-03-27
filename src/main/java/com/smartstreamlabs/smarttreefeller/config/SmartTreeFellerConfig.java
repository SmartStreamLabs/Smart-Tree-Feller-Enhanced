package com.smartstreamlabs.smarttreefeller.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.smartstreamlabs.smarttreefeller.SmartTreeFellerMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SmartTreeFellerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("smarttreefeller.json");

    public boolean enabled = true;
    public boolean requireAxe = true;
    public boolean disableWhenSneaking = true;
    public boolean survivalOnly = true;
    public boolean naturalTreesOnly = true;
    public int maxLogsPerTree = 256;
    public int searchRadius = 8;
    public boolean antiLagMode = true;
    public int logsPerTick = 8;
    public boolean autoReplant = true;
    public boolean extraXpEnabled = true;
    public int extraXpPerLog = 1;
    public boolean extraDurabilityCost = true;
    public boolean playStartSound = true;
    public boolean actionBarMessage = true;
    public int leafCheckRadius = 3;
    public int minimumLeaves = 3;

    public static SmartTreeFellerConfig load() {
        SmartTreeFellerConfig config = null;

        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                config = GSON.fromJson(reader, SmartTreeFellerConfig.class);
            } catch (IOException | JsonSyntaxException exception) {
                SmartTreeFellerMod.LOGGER.warn("Failed to read config, using defaults.", exception);
            }
        }

        if (config == null) {
            config = new SmartTreeFellerConfig();
        }

        config.sanitize();
        config.save();
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException exception) {
            SmartTreeFellerMod.LOGGER.error("Failed to save config.", exception);
        }
    }

    public void sanitize() {
        maxLogsPerTree = Math.max(1, maxLogsPerTree);
        searchRadius = Math.max(1, searchRadius);
        logsPerTick = Math.max(1, logsPerTick);
        extraXpPerLog = Math.max(0, extraXpPerLog);
        leafCheckRadius = Math.max(1, leafCheckRadius);
        minimumLeaves = Math.max(1, minimumLeaves);
    }
}
