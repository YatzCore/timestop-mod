package com.timestop.network;

import com.timestop.TimeStopMod;
import com.timestop.config.TimeStopConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Clientbound rewind status message that respects the player's local enableRewindMessages setting. */
public class RewindFeedbackPacket implements IClientboundPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TimeStopMod.MOD_ID, "rewind_feedback");
    private final String text;
    private final boolean actionBar;

    public RewindFeedbackPacket(Component message, boolean actionBar) {
        this.text = message.getString();
        this.actionBar = actionBar;
    }

    public RewindFeedbackPacket(String text, boolean actionBar) {
        this.text = text;
        this.actionBar = actionBar;
    }

    public RewindFeedbackPacket(FriendlyByteBuf buf) {
        this.text = buf.readUtf(2048);
        this.actionBar = buf.readBoolean();
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.text, 2048);
        buf.writeBoolean(this.actionBar);
    }

    @Override
    public void handleClient() {
        if (!TimeStopConfig.CLIENT.enableRewindMessages.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(this.text), this.actionBar);
        }
    }
}
