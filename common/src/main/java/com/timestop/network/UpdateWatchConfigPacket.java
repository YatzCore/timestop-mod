package com.timestop.network;

import com.timestop.TimeStopMod;
import com.timestop.config.TimeStopConfig;
import com.timestop.core.TimeStopSavedData;
import com.timestop.item.WatchTier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** OP / singleplayer packet to update watch tier durations, radii, cooldowns, and unlock-all-modes flag. */
public class UpdateWatchConfigPacket implements IServerboundPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TimeStopMod.MOD_ID, "update_watch_config");
    private final int[] durations;
    private final double[] radii;
    private final int[] cooldowns;
    private final boolean unlockAllModes;

    public UpdateWatchConfigPacket(int[] durations, double[] radii, int[] cooldowns, boolean unlockAllModes) {
        this.durations = durations;
        this.radii = radii;
        this.cooldowns = cooldowns;
        this.unlockAllModes = unlockAllModes;
    }

    public UpdateWatchConfigPacket(FriendlyByteBuf buf) {
        int count = Math.min(WatchTier.values().length, Math.max(0, buf.readVarInt()));
        this.durations = new int[WatchTier.values().length];
        this.radii = new double[WatchTier.values().length];
        this.cooldowns = new int[WatchTier.values().length];
        for (int i = 0; i < count; i++) {
            this.durations[i] = TimeStopConfig.clampTierDuration(buf.readVarInt());
            this.radii[i] = TimeStopConfig.clampTierRadius(buf.readDouble());
            this.cooldowns[i] = TimeStopConfig.clampTierCooldown(buf.readVarInt());
        }
        this.unlockAllModes = buf.readBoolean();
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
        buf.writeBoolean(this.unlockAllModes);
    }

    @Override
    public void handle(ServerPlayer player) {
        if (player == null) return;
        boolean authorized = player.hasPermissions(2) || (player.server != null && player.server.isSingleplayerOwner(player.getGameProfile()));
        if (!authorized) {
            ModMessages.sendToPlayer(SyncWatchConfigPacket.current(), player);
            return;
        }
        WatchTier[] tiers = WatchTier.values();
        for (int i = 0; i < tiers.length; i++) {
            TimeStopConfig.setTierDuration(tiers[i], this.durations[i]);
            TimeStopConfig.setTierRadius(tiers[i], this.radii[i]);
            TimeStopConfig.setTierCooldown(tiers[i], this.cooldowns[i]);
        }
        TimeStopConfig.save();
        TimeStopSavedData.get().setUnlockAllModes(this.unlockAllModes);
        ModMessages.sendToClients(SyncWatchConfigPacket.current());
    }
}
