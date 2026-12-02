package com.timestop.network;

import com.timestop.TimeStopMod;
import com.timestop.core.CatchingPreference;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** A player's own "disable projectile catching" preference (client config), sent on change, join and respawn. */
public class SetCatchingDisabledPacket implements IServerboundPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TimeStopMod.MOD_ID, "set_catching_disabled");
    private final boolean disabled;
    public SetCatchingDisabledPacket(boolean disabled) { this.disabled = disabled; }
    public SetCatchingDisabledPacket(FriendlyByteBuf buf) { this(buf.readBoolean()); }
    @Override public ResourceLocation getId() { return ID; }
    @Override public void toBytes(FriendlyByteBuf buf) { buf.writeBoolean(disabled); }
    @Override public void handle(ServerPlayer player) {
        if (player != null) CatchingPreference.setDisabled(player.getUUID(), disabled);
    }
}
