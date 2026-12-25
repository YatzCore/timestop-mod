package com.timestop.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.timestop.TimeStopMod;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class TimeStopConfig {

    public static class ConfigValue<T> {
        private T value;
        private final T defaultValue;

        public ConfigValue(T defaultValue) {
            this.defaultValue = defaultValue;
            this.value = defaultValue;
        }

        public T get() {
            return value;
        }

        public void set(T value) {
            this.value = value;
        }

        public T getDefault() {
            return defaultValue;
        }
    }

    public static class SpecDummy {
        public boolean isLoaded() {
            return true;
        }

        public void save() {
            TimeStopConfig.save();
        }
    }

    public static class Client {
        public final ConfigValue<Boolean> enableBubbleRender = new ConfigValue<>(true);
        public final ConfigValue<Boolean> enableBubbleGrid = new ConfigValue<>(false);
        public final ConfigValue<Double> bubbleOpacity = new ConfigValue<>(0.35);
        public final ConfigValue<Boolean> enableSpecularSheen = new ConfigValue<>(true);
        public final ConfigValue<Boolean> enableEquatorRing = new ConfigValue<>(true);
        public final ConfigValue<Boolean> enableShaders = new ConfigValue<>(true);
        public final ConfigValue<Boolean> enableSounds = new ConfigValue<>(true);
        public final ConfigValue<Boolean> enableTimerHud = new ConfigValue<>(true);
        /** Casual mode: harmful effects keep normal speed while your personal clock is accelerated. */
        public final ConfigValue<Boolean> casualAcceleration = new ConfigValue<>(false);
        /** Disables catching projectiles: right-click snatching, the Rune of Snatching and the Orbital rune's auto-catch. */
        public final ConfigValue<Boolean> disableProjectileCatching = new ConfigValue<>(false);
        /** Controls whether rewind start/progress/complete messages are displayed to this client. */
        public final ConfigValue<Boolean> enableRewindMessages = new ConfigValue<>(true);
        public final ConfigValue<String> superhotMobTarget = new ConfigValue<>("HOSTILE");
    }

    public static class Common {
        public final ConfigValue<Double> copperRadius = new ConfigValue<>(8.0);
        public final ConfigValue<Double> gildedRadius = new ConfigValue<>(14.0);
        public final ConfigValue<Double> diamondRadius = new ConfigValue<>(22.0);
        public final ConfigValue<Double> netheriteRadius = new ConfigValue<>(32.0);
        public final ConfigValue<Double> creativeRadius = new ConfigValue<>(64.0);

        public final ConfigValue<Integer> copperDuration = new ConfigValue<>(6);
        public final ConfigValue<Integer> gildedDuration = new ConfigValue<>(10);
        public final ConfigValue<Integer> diamondDuration = new ConfigValue<>(14);
        public final ConfigValue<Integer> netheriteDuration = new ConfigValue<>(20);
        public final ConfigValue<Integer> creativeDuration = new ConfigValue<>(0);

        public final ConfigValue<Integer> copperCooldown = new ConfigValue<>(25);
        public final ConfigValue<Integer> gildedCooldown = new ConfigValue<>(18);
        public final ConfigValue<Integer> diamondCooldown = new ConfigValue<>(12);
        public final ConfigValue<Integer> netheriteCooldown = new ConfigValue<>(6);
        public final ConfigValue<Integer> creativeCooldown = new ConfigValue<>(0);

        public final ConfigValue<Boolean> enableWaterWalkingInStasis = new ConfigValue<>(true);
        public final ConfigValue<Integer> friendRequestExpirySeconds = new ConfigValue<>(60);
        public final ConfigValue<Boolean> allowPlayerProjectilesInStasis = new ConfigValue<>(true);

        // Speed Multipliers
        public final ConfigValue<Double> fastForwardRate = new ConfigValue<>(5.0);
        public final ConfigValue<Double> slowMotionRate = new ConfigValue<>(0.25);
        public final ConfigValue<Double> matrixRate = new ConfigValue<>(0.25);
        public final ConfigValue<Double> superhotIdleRate = new ConfigValue<>(0.05);
        public final ConfigValue<Double> decelerationDrag = new ConfigValue<>(0.10);
        public final ConfigValue<Double> predictionRate = new ConfigValue<>(0.25);
        public final ConfigValue<Double> rewindSpeed = new ConfigValue<>(1.0);

        // Rewind Mechanics
        public final ConfigValue<Integer> rewindHistorySeconds = new ConfigValue<>(30);
        public final ConfigValue<Integer> rewindBurstSeconds = new ConfigValue<>(10);
        public final ConfigValue<Integer> rewindMemoryCapMB = new ConfigValue<>(50);
        public final ConfigValue<Boolean> rollbackPlayerInventory = new ConfigValue<>(true);
        public final ConfigValue<String> rewindMode = new ConfigValue<>("BURST");
    }

    public static double clampFastForward(double val) { return Math.max(1.1, Math.min(50.0, val)); }
    public static double clampSlowMotion(double val) { return Math.max(0.01, Math.min(0.99, val)); }
    public static double clampPrediction(double val) { return Double.isFinite(val) ? Math.max(0.01, Math.min(0.99, val)) : 0.25; }
    public static double clampMatrix(double val) { return Math.max(0.01, Math.min(0.99, val)); }
    public static double clampSuperhotIdle(double val) { return Math.max(0.005, Math.min(0.80, val)); }
    public static double clampDecelerationDrag(double val) { return Math.max(0.001, Math.min(0.95, val)); }
    public static double clampRewindSpeed(double val) { return Math.max(0.1, Math.min(20.0, val)); }
    public static int clampTierDuration(int val) { return Math.max(0, Math.min(3600, val)); }
    public static double clampTierRadius(double val) { return Double.isFinite(val) ? Math.max(1.0, Math.min(512.0, val)) : 8.0; }
    public static int clampTierCooldown(int val) { return Math.max(0, Math.min(3600, val)); }
    public static int clampRewindHistory(int val) { return Math.max(1, Math.min(60, val)); }

    public static int getTierDuration(com.timestop.item.WatchTier tier) {
        return switch (tier) {
            case COPPER -> COMMON.copperDuration.get();
            case GILDED -> COMMON.gildedDuration.get();
            case DIAMOND -> COMMON.diamondDuration.get();
            case NETHERITE -> COMMON.netheriteDuration.get();
            case CREATIVE -> COMMON.creativeDuration.get();
        };
    }
    public static void setTierDuration(com.timestop.item.WatchTier tier, int seconds) {
        int clamped = clampTierDuration(seconds);
        switch (tier) {
            case COPPER -> COMMON.copperDuration.set(clamped);
            case GILDED -> COMMON.gildedDuration.set(clamped);
            case DIAMOND -> COMMON.diamondDuration.set(clamped);
            case NETHERITE -> COMMON.netheriteDuration.set(clamped);
            case CREATIVE -> COMMON.creativeDuration.set(clamped);
        }
    }
    public static double getTierRadius(com.timestop.item.WatchTier tier) {
        return switch (tier) {
            case COPPER -> COMMON.copperRadius.get();
            case GILDED -> COMMON.gildedRadius.get();
            case DIAMOND -> COMMON.diamondRadius.get();
            case NETHERITE -> COMMON.netheriteRadius.get();
            case CREATIVE -> COMMON.creativeRadius.get();
        };
    }
    public static void setTierRadius(com.timestop.item.WatchTier tier, double radius) {
        double clamped = clampTierRadius(radius);
        switch (tier) {
            case COPPER -> COMMON.copperRadius.set(clamped);
            case GILDED -> COMMON.gildedRadius.set(clamped);
            case DIAMOND -> COMMON.diamondRadius.set(clamped);
            case NETHERITE -> COMMON.netheriteRadius.set(clamped);
            case CREATIVE -> COMMON.creativeRadius.set(clamped);
        }
    }
    public static int getTierCooldown(com.timestop.item.WatchTier tier) {
        return switch (tier) {
            case COPPER -> COMMON.copperCooldown.get();
            case GILDED -> COMMON.gildedCooldown.get();
            case DIAMOND -> COMMON.diamondCooldown.get();
            case NETHERITE -> COMMON.netheriteCooldown.get();
            case CREATIVE -> COMMON.creativeCooldown.get();
        };
    }
    public static void setTierCooldown(com.timestop.item.WatchTier tier, int seconds) {
        int clamped = clampTierCooldown(seconds);
        switch (tier) {
            case COPPER -> COMMON.copperCooldown.set(clamped);
            case GILDED -> COMMON.gildedCooldown.set(clamped);
            case DIAMOND -> COMMON.diamondCooldown.set(clamped);
            case NETHERITE -> COMMON.netheriteCooldown.set(clamped);
            case CREATIVE -> COMMON.creativeCooldown.set(clamped);
        }
    }
    public static void resetTierDefaults(com.timestop.item.WatchTier tier) {
        switch (tier) {
            case COPPER -> { COMMON.copperDuration.set(COMMON.copperDuration.getDefault()); COMMON.copperRadius.set(COMMON.copperRadius.getDefault()); COMMON.copperCooldown.set(COMMON.copperCooldown.getDefault()); }
            case GILDED -> { COMMON.gildedDuration.set(COMMON.gildedDuration.getDefault()); COMMON.gildedRadius.set(COMMON.gildedRadius.getDefault()); COMMON.gildedCooldown.set(COMMON.gildedCooldown.getDefault()); }
            case DIAMOND -> { COMMON.diamondDuration.set(COMMON.diamondDuration.getDefault()); COMMON.diamondRadius.set(COMMON.diamondRadius.getDefault()); COMMON.diamondCooldown.set(COMMON.diamondCooldown.getDefault()); }
            case NETHERITE -> { COMMON.netheriteDuration.set(COMMON.netheriteDuration.getDefault()); COMMON.netheriteRadius.set(COMMON.netheriteRadius.getDefault()); COMMON.netheriteCooldown.set(COMMON.netheriteCooldown.getDefault()); }
            case CREATIVE -> { COMMON.creativeDuration.set(COMMON.creativeDuration.getDefault()); COMMON.creativeRadius.set(COMMON.creativeRadius.getDefault()); COMMON.creativeCooldown.set(COMMON.creativeCooldown.getDefault()); }
        }
    }

    public static void resetSpeedsToDefaults() {
        COMMON.fastForwardRate.set(COMMON.fastForwardRate.getDefault());
        COMMON.slowMotionRate.set(COMMON.slowMotionRate.getDefault());
        COMMON.matrixRate.set(COMMON.matrixRate.getDefault());
        COMMON.superhotIdleRate.set(COMMON.superhotIdleRate.getDefault());
        COMMON.decelerationDrag.set(COMMON.decelerationDrag.getDefault());
        COMMON.rewindSpeed.set(COMMON.rewindSpeed.getDefault());
        COMMON.predictionRate.set(COMMON.predictionRate.getDefault());
        save();
    }

    public static final Client CLIENT = new Client();
    public static final Common COMMON = new Common();
    public static final SpecDummy CLIENT_SPEC = new SpecDummy();
    public static final SpecDummy COMMON_SPEC = new SpecDummy();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static File configFile = null;

    public static void setConfigFile(File file) {
        configFile = file;
    }

    /** Client: this player's own values of the server-synced settings while a remote server's values are applied. */
    private static double[] localSyncedSpeeds;
    private static boolean localWaterWalking;
    private static int[] localTierDurations;
    private static double[] localTierRadii;
    private static int[] localTierCooldowns;
    private static int localRewindHistory;

    /** Client: a remote server is about to apply its speed/watch settings. Keep ours for the config file and for later. */
    public static synchronized void beginRemoteSync() {
        if (localSyncedSpeeds != null) return;
        localSyncedSpeeds = new double[]{COMMON.fastForwardRate.get(), COMMON.predictionRate.get(), COMMON.slowMotionRate.get(),
                COMMON.matrixRate.get(), COMMON.superhotIdleRate.get(), COMMON.decelerationDrag.get(), COMMON.rewindSpeed.get()};
        localWaterWalking = COMMON.enableWaterWalkingInStasis.get();
        localTierDurations = new int[]{COMMON.copperDuration.get(), COMMON.gildedDuration.get(), COMMON.diamondDuration.get(), COMMON.netheriteDuration.get(), COMMON.creativeDuration.get()};
        localTierRadii = new double[]{COMMON.copperRadius.get(), COMMON.gildedRadius.get(), COMMON.diamondRadius.get(), COMMON.netheriteRadius.get(), COMMON.creativeRadius.get()};
        localTierCooldowns = new int[]{COMMON.copperCooldown.get(), COMMON.gildedCooldown.get(), COMMON.diamondCooldown.get(), COMMON.netheriteCooldown.get(), COMMON.creativeCooldown.get()};
        localRewindHistory = COMMON.rewindHistorySeconds.get();
    }

    /** Client: the remote server is gone; this player's own settings apply again. */
    public static synchronized void endRemoteSync() {
        com.timestop.item.WatchTier.clearClientOverrides();
        if (localSyncedSpeeds == null) return;
        COMMON.fastForwardRate.set(localSyncedSpeeds[0]);
        COMMON.predictionRate.set(localSyncedSpeeds[1]);
        COMMON.slowMotionRate.set(localSyncedSpeeds[2]);
        COMMON.matrixRate.set(localSyncedSpeeds[3]);
        COMMON.superhotIdleRate.set(localSyncedSpeeds[4]);
        COMMON.decelerationDrag.set(localSyncedSpeeds[5]);
        COMMON.rewindSpeed.set(localSyncedSpeeds[6]);
        COMMON.enableWaterWalkingInStasis.set(localWaterWalking);
        COMMON.copperDuration.set(localTierDurations[0]); COMMON.gildedDuration.set(localTierDurations[1]); COMMON.diamondDuration.set(localTierDurations[2]); COMMON.netheriteDuration.set(localTierDurations[3]); COMMON.creativeDuration.set(localTierDurations[4]);
        COMMON.copperRadius.set(localTierRadii[0]); COMMON.gildedRadius.set(localTierRadii[1]); COMMON.diamondRadius.set(localTierRadii[2]); COMMON.netheriteRadius.set(localTierRadii[3]); COMMON.creativeRadius.set(localTierRadii[4]);
        COMMON.copperCooldown.set(localTierCooldowns[0]); COMMON.gildedCooldown.set(localTierCooldowns[1]); COMMON.diamondCooldown.set(localTierCooldowns[2]); COMMON.netheriteCooldown.set(localTierCooldowns[3]); COMMON.creativeCooldown.set(localTierCooldowns[4]);
        COMMON.rewindHistorySeconds.set(localRewindHistory);
        localSyncedSpeeds = null;
        localTierDurations = null;
        localTierRadii = null;
        localTierCooldowns = null;
    }

    /** The value to write to the config file: never a remote server's synced value. */
    private static double ownSpeed(int index, double current) {
        double[] local = localSyncedSpeeds;
        return local != null ? local[index] : current;
    }
    private static int ownTierDuration(int index, int current) { int[] local = localTierDurations; return local != null ? local[index] : current; }
    private static double ownTierRadius(int index, double current) { double[] local = localTierRadii; return local != null ? local[index] : current; }
    private static int ownTierCooldown(int index, int current) { int[] local = localTierCooldowns; return local != null ? local[index] : current; }
    private static int ownRewindHistory(int current) { return localSyncedSpeeds != null ? localRewindHistory : current; }

    public static void load() {
        if (configFile == null || !configFile.exists()) {
            save();
            return;
        }
        try (FileReader reader = new FileReader(configFile)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json != null) {
                if (json.has("visuals")) {
                    JsonObject v = json.getAsJsonObject("visuals");
                    if (v.has("enableBubbleRender")) CLIENT.enableBubbleRender.set(v.get("enableBubbleRender").getAsBoolean());
                    if (v.has("enableBubbleGrid")) CLIENT.enableBubbleGrid.set(v.get("enableBubbleGrid").getAsBoolean());
                    if (v.has("bubbleOpacity")) CLIENT.bubbleOpacity.set(v.get("bubbleOpacity").getAsDouble());
                    if (v.has("enableSpecularSheen")) CLIENT.enableSpecularSheen.set(v.get("enableSpecularSheen").getAsBoolean());
                    if (v.has("enableEquatorRing")) CLIENT.enableEquatorRing.set(v.get("enableEquatorRing").getAsBoolean());
                    if (v.has("enableShaders")) CLIENT.enableShaders.set(v.get("enableShaders").getAsBoolean());
                    if (v.has("enableTimerHud")) CLIENT.enableTimerHud.set(v.get("enableTimerHud").getAsBoolean());
                    if (v.has("casualAcceleration")) CLIENT.casualAcceleration.set(v.get("casualAcceleration").getAsBoolean());
                    if (v.has("disableProjectileCatching")) CLIENT.disableProjectileCatching.set(v.get("disableProjectileCatching").getAsBoolean());
                    if (v.has("enableRewindMessages")) CLIENT.enableRewindMessages.set(v.get("enableRewindMessages").getAsBoolean());
                    if (v.has("superhotMobTarget")) CLIENT.superhotMobTarget.set(v.get("superhotMobTarget").getAsString());
                }
                if (json.has("audio")) {
                    JsonObject a = json.getAsJsonObject("audio");
                    if (a.has("enableSounds")) CLIENT.enableSounds.set(a.get("enableSounds").getAsBoolean());
                }
                if (json.has("mechanics")) {
                    JsonObject m = json.getAsJsonObject("mechanics");
                    if (m.has("enableWaterWalkingInStasis")) COMMON.enableWaterWalkingInStasis.set(m.get("enableWaterWalkingInStasis").getAsBoolean());
                    if (m.has("friendRequestExpirySeconds")) COMMON.friendRequestExpirySeconds.set(m.get("friendRequestExpirySeconds").getAsInt());
                    if (m.has("allowPlayerProjectilesInStasis")) COMMON.allowPlayerProjectilesInStasis.set(m.get("allowPlayerProjectilesInStasis").getAsBoolean());
                }
                if (json.has("watch_radii")) {
                    JsonObject r = json.getAsJsonObject("watch_radii");
                    if (r.has("copperRadius")) COMMON.copperRadius.set(r.get("copperRadius").getAsDouble());
                    if (r.has("gildedRadius")) COMMON.gildedRadius.set(r.get("gildedRadius").getAsDouble());
                    if (r.has("diamondRadius")) COMMON.diamondRadius.set(r.get("diamondRadius").getAsDouble());
                    if (r.has("netheriteRadius")) COMMON.netheriteRadius.set(r.get("netheriteRadius").getAsDouble());
                    if (r.has("creativeRadius")) COMMON.creativeRadius.set(r.get("creativeRadius").getAsDouble());
                }
                if (json.has("watch_durations_seconds")) {
                    JsonObject d = json.getAsJsonObject("watch_durations_seconds");
                    if (d.has("copperDuration")) COMMON.copperDuration.set(d.get("copperDuration").getAsInt());
                    if (d.has("gildedDuration")) COMMON.gildedDuration.set(d.get("gildedDuration").getAsInt());
                    if (d.has("diamondDuration")) COMMON.diamondDuration.set(d.get("diamondDuration").getAsInt());
                    if (d.has("netheriteDuration")) COMMON.netheriteDuration.set(d.get("netheriteDuration").getAsInt());
                    if (d.has("creativeDuration")) COMMON.creativeDuration.set(d.get("creativeDuration").getAsInt());
                }
                if (json.has("watch_cooldowns_seconds")) {
                    JsonObject c = json.getAsJsonObject("watch_cooldowns_seconds");
                    if (c.has("copperCooldown")) COMMON.copperCooldown.set(c.get("copperCooldown").getAsInt());
                    if (c.has("gildedCooldown")) COMMON.gildedCooldown.set(c.get("gildedCooldown").getAsInt());
                    if (c.has("diamondCooldown")) COMMON.diamondCooldown.set(c.get("diamondCooldown").getAsInt());
                    if (c.has("netheriteCooldown")) COMMON.netheriteCooldown.set(c.get("netheriteCooldown").getAsInt());
                    if (c.has("creativeCooldown")) COMMON.creativeCooldown.set(c.get("creativeCooldown").getAsInt());
                }
                if (json.has("speed_multipliers")) {
                    JsonObject s = json.getAsJsonObject("speed_multipliers");
                    if (s.has("fastForwardRate")) COMMON.fastForwardRate.set(clampFastForward(s.get("fastForwardRate").getAsDouble()));
                    if (s.has("predictionRate")) COMMON.predictionRate.set(clampPrediction(s.get("predictionRate").getAsDouble()));
                    if (s.has("slowMotionRate")) COMMON.slowMotionRate.set(clampSlowMotion(s.get("slowMotionRate").getAsDouble()));
                    if (s.has("matrixRate")) COMMON.matrixRate.set(clampMatrix(s.get("matrixRate").getAsDouble()));
                    if (s.has("superhotIdleRate")) COMMON.superhotIdleRate.set(clampSuperhotIdle(s.get("superhotIdleRate").getAsDouble()));
                    if (s.has("decelerationDrag")) COMMON.decelerationDrag.set(clampDecelerationDrag(s.get("decelerationDrag").getAsDouble()));
                    if (s.has("rewindSpeed")) COMMON.rewindSpeed.set(clampRewindSpeed(s.get("rewindSpeed").getAsDouble()));
                }
                if (json.has("rewind")) {
                    JsonObject rw = json.getAsJsonObject("rewind");
                    if (rw.has("rewindHistorySeconds")) COMMON.rewindHistorySeconds.set(Math.max(1, Math.min(60, rw.get("rewindHistorySeconds").getAsInt())));
                    if (rw.has("rewindBurstSeconds")) COMMON.rewindBurstSeconds.set(rw.get("rewindBurstSeconds").getAsInt());
                    if (rw.has("rewindMemoryCapMB")) COMMON.rewindMemoryCapMB.set(rw.get("rewindMemoryCapMB").getAsInt());
                    if (rw.has("rollbackPlayerInventory")) COMMON.rollbackPlayerInventory.set(rw.get("rollbackPlayerInventory").getAsBoolean());
                    if (rw.has("rewindMode")) COMMON.rewindMode.set(rw.get("rewindMode").getAsString());
                    if (rw.has("rewindSpeed")) COMMON.rewindSpeed.set(clampRewindSpeed(rw.get("rewindSpeed").getAsDouble()));
                }
            }
        } catch (Exception e) {
            TimeStopMod.LOGGER.error("Failed to load timestop configuration", e);
        }
    }

    /** Shared default for watch, command and death-triggered playback. */
    public static int rewindDurationSeconds() {
        return Math.max(1, Math.min(60, COMMON.rewindHistorySeconds.get()));
    }

    public static void save() {
        if (configFile == null) return;
        try {
            if (configFile.getParentFile() != null) configFile.getParentFile().mkdirs();
            JsonObject root = new JsonObject();

            JsonObject visuals = new JsonObject();
            visuals.addProperty("enableBubbleRender", CLIENT.enableBubbleRender.get());
            visuals.addProperty("enableBubbleGrid", CLIENT.enableBubbleGrid.get());
            visuals.addProperty("bubbleOpacity", CLIENT.bubbleOpacity.get());
            visuals.addProperty("enableSpecularSheen", CLIENT.enableSpecularSheen.get());
            visuals.addProperty("enableEquatorRing", CLIENT.enableEquatorRing.get());
            visuals.addProperty("enableShaders", CLIENT.enableShaders.get());
            visuals.addProperty("enableTimerHud", CLIENT.enableTimerHud.get());
            visuals.addProperty("casualAcceleration", CLIENT.casualAcceleration.get());
            visuals.addProperty("disableProjectileCatching", CLIENT.disableProjectileCatching.get());
            visuals.addProperty("enableRewindMessages", CLIENT.enableRewindMessages.get());
            visuals.addProperty("superhotMobTarget", CLIENT.superhotMobTarget.get());
            root.add("visuals", visuals);

            JsonObject audio = new JsonObject();
            audio.addProperty("enableSounds", CLIENT.enableSounds.get());
            root.add("audio", audio);

            JsonObject mechanics = new JsonObject();
            mechanics.addProperty("enableWaterWalkingInStasis", localSyncedSpeeds != null ? localWaterWalking : COMMON.enableWaterWalkingInStasis.get());
            mechanics.addProperty("friendRequestExpirySeconds", COMMON.friendRequestExpirySeconds.get());
            mechanics.addProperty("allowPlayerProjectilesInStasis", COMMON.allowPlayerProjectilesInStasis.get());
            root.add("mechanics", mechanics);

            JsonObject speeds = new JsonObject();
            speeds.addProperty("fastForwardRate", ownSpeed(0, COMMON.fastForwardRate.get()));
            speeds.addProperty("predictionRate", ownSpeed(1, COMMON.predictionRate.get()));
            speeds.addProperty("slowMotionRate", ownSpeed(2, COMMON.slowMotionRate.get()));
            speeds.addProperty("matrixRate", ownSpeed(3, COMMON.matrixRate.get()));
            speeds.addProperty("superhotIdleRate", ownSpeed(4, COMMON.superhotIdleRate.get()));
            speeds.addProperty("decelerationDrag", ownSpeed(5, COMMON.decelerationDrag.get()));
            speeds.addProperty("rewindSpeed", ownSpeed(6, COMMON.rewindSpeed.get()));
            root.add("speed_multipliers", speeds);

            JsonObject rewind = new JsonObject();
            rewind.addProperty("rewindHistorySeconds", ownRewindHistory(COMMON.rewindHistorySeconds.get()));
            rewind.addProperty("rewindBurstSeconds", COMMON.rewindBurstSeconds.get());
            rewind.addProperty("rewindMemoryCapMB", COMMON.rewindMemoryCapMB.get());
            rewind.addProperty("rollbackPlayerInventory", COMMON.rollbackPlayerInventory.get());
            rewind.addProperty("rewindMode", COMMON.rewindMode.get());
            rewind.addProperty("rewindSpeed", ownSpeed(6, COMMON.rewindSpeed.get()));
            root.add("rewind", rewind);

            JsonObject radii = new JsonObject();
            radii.addProperty("copperRadius", ownTierRadius(0, COMMON.copperRadius.get()));
            radii.addProperty("gildedRadius", ownTierRadius(1, COMMON.gildedRadius.get()));
            radii.addProperty("diamondRadius", ownTierRadius(2, COMMON.diamondRadius.get()));
            radii.addProperty("netheriteRadius", ownTierRadius(3, COMMON.netheriteRadius.get()));
            radii.addProperty("creativeRadius", ownTierRadius(4, COMMON.creativeRadius.get()));
            root.add("watch_radii", radii);

            JsonObject durations = new JsonObject();
            durations.addProperty("copperDuration", ownTierDuration(0, COMMON.copperDuration.get()));
            durations.addProperty("gildedDuration", ownTierDuration(1, COMMON.gildedDuration.get()));
            durations.addProperty("diamondDuration", ownTierDuration(2, COMMON.diamondDuration.get()));
            durations.addProperty("netheriteDuration", ownTierDuration(3, COMMON.netheriteDuration.get()));
            durations.addProperty("creativeDuration", ownTierDuration(4, COMMON.creativeDuration.get()));
            root.add("watch_durations_seconds", durations);

            JsonObject cooldowns = new JsonObject();
            cooldowns.addProperty("copperCooldown", ownTierCooldown(0, COMMON.copperCooldown.get()));
            cooldowns.addProperty("gildedCooldown", ownTierCooldown(1, COMMON.gildedCooldown.get()));
            cooldowns.addProperty("diamondCooldown", ownTierCooldown(2, COMMON.diamondCooldown.get()));
            cooldowns.addProperty("netheriteCooldown", ownTierCooldown(3, COMMON.netheriteCooldown.get()));
            cooldowns.addProperty("creativeCooldown", ownTierCooldown(4, COMMON.creativeCooldown.get()));
            root.add("watch_cooldowns_seconds", cooldowns);

            try (FileWriter writer = new FileWriter(configFile)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            TimeStopMod.LOGGER.error("Failed to save timestop configuration", e);
        }
    }
}