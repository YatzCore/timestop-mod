package com.timestop.network;

import com.timestop.TimeStopMod;
import com.timestop.config.TimeStopConfig;
import com.timestop.core.TimeStopSavedData;
import com.timestop.item.AbstractWatchItem;
import com.timestop.item.WatchTarget;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Updates per-watch rewind duration and self-rewind inventory rollback preference. */
public class SetRewindSettingsPacket implements IServerboundPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TimeStopMod.MOD_ID, "set_rewind_settings");
    private final WatchTarget target;
    private final int rewindSeconds;
    private final boolean selfRewindInventory;

    public SetRewindSettingsPacket(WatchTarget target, int rewindSeconds, boolean selfRewindInventory) {
        this.target = target;
        this.rewindSeconds = rewindSeconds;
        this.selfRewindInventory = selfRewindInventory;
    }

    public SetRewindSettingsPacket(FriendlyByteBuf buf) {
        this.target = WatchTarget.read(buf);
        this.rewindSeconds = buf.readVarInt();
        this.selfRewindInventory = buf.readBoolean();
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        this.target.write(buf);
        buf.writeVarInt(this.rewindSeconds);
        buf.writeBoolean(this.selfRewindInventory);
    }

    @Override
    public void handle(ServerPlayer player) {
        if (player == null) return;
        if (!TimeStopSavedData.get().canPlayerUse(player.getUUID())) {
            player.displayClientMessage(Component.literal("Only the authorized player(s) can use chronos watches.").withStyle(ChatFormatting.RED), true);
            return;
        }
        ItemStack stack = this.target.resolve(player);
        if (stack.getItem() instanceof AbstractWatchItem) {
            int maxSec = TimeStopConfig.rewindDurationSeconds();
            int clamped = Math.max(1, Math.min(maxSec, this.rewindSeconds));
            AbstractWatchItem.setRewindSeconds(stack, clamped);
            AbstractWatchItem.setSelfRewindInventory(stack, this.selfRewindInventory);
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
        }
    }
}
