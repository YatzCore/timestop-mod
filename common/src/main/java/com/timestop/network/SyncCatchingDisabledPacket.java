package com.timestop.network;

import com.timestop.TimeStopMod;
import com.timestop.config.TimeStopConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the player's catching preference was changed by a command; store it in the client config. */
public class SyncCatchingDisabledPacket implements IClientboundPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TimeStopMod.MOD_ID, "sync_catching_disabled");
    private final boolean disabled;
    public SyncCatchingDisabledPacket(boolean disabled) { this.disabled = disabled; }
    public SyncCatchingDisabledPacket(FriendlyByteBuf buf) { this(buf.readBoolean()); }
    @Override public ResourceLocation getId() { return ID; }
    @Override public void toBytes(FriendlyByteBuf buf) { buf.writeBoolean(disabled); }
    @Override public void handleClient() {
        TimeStopConfig.CLIENT.disableProjectileCatching.set(disabled);
        TimeStopConfig.save();
    }
}
