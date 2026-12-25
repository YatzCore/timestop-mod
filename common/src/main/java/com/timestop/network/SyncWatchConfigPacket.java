package com.timestop.network;

import com.timestop.TimeStopMod;
import com.timestop.config.TimeStopConfig;
import com.timestop.core.TimeStopManager;
import com.timestop.core.TimeStopSavedData;
import com.timestop.item.WatchTier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Syncs watch tier durations, radii, cooldowns, rewind buffer cap, and mode-unlock flags to clients. */
public class SyncWatchConfigPacket implements IClientboundPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TimeStopMod.MOD_ID, "sync_watch_config");
    private final int[] durations;
    private final double[] radii;
    private final int[] cooldowns;
    private final int rewindHistorySeconds;
    private final boolean unlockAllModes;
    private final boolean rewindAllowed;

    public SyncWatchConfigPacket(int[] durations, double[] radii, int[] cooldowns, int rewindHistorySeconds, boolean unlockAllModes, boolean rewindAllowed) {
        this.durations = durations;
        this.radii = radii;
        this.cooldowns = cooldowns;
        this.rewindHistorySeconds = rewindHistorySeconds;
        this.unlockAllModes = unlockAllModes;
        this.rewindAllowed = rewindAllowed;
    }

    public static SyncWatchConfigPacket current() {
        WatchTier[] tiers = WatchTier.values();
        int[] d = new int[tiers.length];
        double[] r = new double[tiers.length];
        int[] c = new int[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            d[i] = TimeStopConfig.getTierDuration(tiers[i]);
            r[i] = TimeStopConfig.getTierRadius(tiers[i]);
            c[i] = TimeStopConfig.getTierCooldown(tiers[i]);
        }
        return new SyncWatchConfigPacket(d, r, c, TimeStopConfig.rewindDurationSeconds(),
                TimeStopSavedData.get().isUnlockAllModes(), TimeStopManager.isRewindAllowed());
    }

    public SyncWatchConfigPacket(FriendlyByteBuf buf) {
        int count = Math.min(WatchTier.values().length, Math.max(0, buf.readVarInt()));
        this.durations = new int[WatchTier.values().length];
        this.radii = new double[WatchTier.values().length];
        this.cooldowns = new int[WatchTier.values().length];
        for (int i = 0; i < count; i++) {
            this.durations[i] = TimeStopConfig.clampTierDuration(buf.readVarInt());
            this.radii[i] = TimeStopConfig.clampTierRadius(buf.readDouble());
            this.cooldowns[i] = TimeStopConfig.clampTierCooldown(buf.readVarInt());
        }
        this.rewindHistorySeconds = TimeStopConfig.clampRewindHistory(buf.readVarInt());
        this.unlockAllModes = buf.readBoolean();
        this.rewindAllowed = buf.readBoolean();
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        WatchTier[] tiers = WatchTier.values();
        buf.writeVarInt(tiers.length);
        for (int i = 0; i < tiers.length; i++) {
            buf.writeVarInt(this.durations[i]);
            buf.writeDouble(this.radii[i]);
            buf.writeVarInt(this.cooldowns[i]);
        }
        buf.writeVarInt(this.rewindHistorySeconds);
        buf.writeBoolean(this.unlockAllModes);
        buf.writeBoolean(this.rewindAllowed);
    }

    @Override
    public void handleClient() {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.hasSingleplayerServer()) TimeStopConfig.beginRemoteSync();
        WatchTier[] tiers = WatchTier.values();
        for (int i = 0; i < tiers.length; i++) {
            TimeStopConfig.setTierDuration(tiers[i], this.durations[i]);
            TimeStopConfig.setTierRadius(tiers[i], this.radii[i]);
            TimeStopConfig.setTierCooldown(tiers[i], this.cooldowns[i]);
        }
        TimeStopConfig.COMMON.rewindHistorySeconds.set(this.rewindHistorySeconds);
        WatchTier.setClientUnlockAllModes(this.unlockAllModes);
        com.timestop.core.TimeStopManager.setClientRewindAllowed(this.rewindAllowed);
        if (mc.screen instanceof com.timestop.client.gui.TimeStopSettingsScreen settings) {
            settings.onWatchConfigSynced();
        }
        if (mc.screen instanceof com.timestop.client.gui.TimeModeSelectionScreen selection) {
            selection.refreshState();
        }
    }
}
