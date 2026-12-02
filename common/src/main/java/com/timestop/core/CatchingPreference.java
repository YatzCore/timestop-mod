package com.timestop.core;

import com.timestop.config.TimeStopConfig;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;

/**
 * A player's own "projectile catching" preference. When catching is disabled the player never grabs
 * projectiles: no right-click snatch, no Rune of Snatching auto-collect and no Orbital auto-catch.
 * Everything else the runes do (deflection, phasing, ...) is unaffected.
 *
 * <p>The client keeps the value in its config file and sends it on join, respawn and change; the server
 * keeps it in memory. A command run on the server changes it and pushes the new value to that client.
 */
public final class CatchingPreference {
    private CatchingPreference() {}

    /** Players (server side) who turned catching off. */
    private static final Set<UUID> DISABLED = ConcurrentHashMap.newKeySet();

    public static boolean isDisabled(Player player) {
        if (player == null) return false;
        if (player.level().isClientSide) return player.isLocalPlayer() && TimeStopConfig.CLIENT.disableProjectileCatching.get();
        return DISABLED.contains(player.getUUID());
    }

    public static void setDisabled(UUID player, boolean disabled) {
        if (disabled) DISABLED.add(player); else DISABLED.remove(player);
    }

    public static void forget(UUID player) {
        DISABLED.remove(player);
    }
}
