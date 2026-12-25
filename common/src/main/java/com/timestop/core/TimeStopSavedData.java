package com.timestop.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import com.timestop.platform.Services;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class TimeStopSavedData extends SavedData {
    private static final String DATA_NAME = "timestop_server_config";
    public enum WatchScope { WATCH, GLOBAL, SPHERE }
    private WatchScope watchScope = WatchScope.WATCH;
    private boolean redirectToLook;
    private boolean autoDeathRewind;
    private boolean rewindModeAllowed = true;
    private boolean rewindExemptInitiatorAllowed = true;
    public boolean isRewindExemptInitiatorAllowed() { return rewindExemptInitiatorAllowed; }
    public void setRewindExemptInitiatorAllowed(boolean allowed) { rewindExemptInitiatorAllowed = allowed; setDirty(); }
    public boolean isRewindModeAllowed() { return rewindModeAllowed; }
    public void setRewindModeAllowed(boolean allowed) { this.rewindModeAllowed = allowed; setDirty(); }
    private boolean pedestalsAffectPlayers = true;
    public boolean pedestalsAffectPlayers() { return pedestalsAffectPlayers; }
    public void setPedestalsAffectPlayers(boolean value) { pedestalsAffectPlayers = value; setDirty(); }
    private boolean unlockAllModes = false;
    public boolean isUnlockAllModes() { return unlockAllModes; }
    public void setUnlockAllModes(boolean value) { unlockAllModes = value; setDirty(); }
    private final Set<UUID> allowedUsers = new LinkedHashSet<>();
    public Set<UUID> getAllowedUsers() { return Collections.unmodifiableSet(allowedUsers); }
    public boolean isOwnerLocked() { return !allowedUsers.isEmpty(); }
    public boolean canPlayerUse(UUID playerId) { return allowedUsers.isEmpty() || (playerId != null && allowedUsers.contains(playerId)); }
    public void setOwner(UUID playerId) { allowedUsers.clear(); if (playerId != null) allowedUsers.add(playerId); setDirty(); }
    public boolean addAllowedUser(UUID playerId) { boolean added = playerId != null && allowedUsers.add(playerId); if (added) setDirty(); return added; }
    public boolean removeAllowedUser(UUID playerId) { boolean removed = playerId != null && allowedUsers.remove(playerId); if (removed) setDirty(); return removed; }
    public void clearAllowedUsers() { if (!allowedUsers.isEmpty()) { allowedUsers.clear(); setDirty(); } }
    private TimeStopManager.ProjectileStasisMode projectileStasisMode = TimeStopManager.ProjectileStasisMode.FLOWING;

    public TimeStopSavedData() {
    }

    public static TimeStopSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        TimeStopSavedData data = new TimeStopSavedData();
        if (tag.contains("PedestalsAffectPlayers")) data.pedestalsAffectPlayers = tag.getBoolean("PedestalsAffectPlayers");
        if (tag.contains("UnlockAllModes")) data.unlockAllModes = tag.getBoolean("UnlockAllModes");
        if (tag.contains("AllowedUsers", Tag.TAG_LIST)) {
            ListTag list = tag.getList("AllowedUsers", Tag.TAG_INT_ARRAY);
            for (Tag entry : list) {
                try { data.allowedUsers.add(NbtUtils.loadUUID(entry)); } catch (IllegalArgumentException ignored) {}
            }
        }
        if (tag.contains("ServerForceGlobalMode")) {
            data.watchScope = tag.getBoolean("ServerForceGlobalMode") ? WatchScope.GLOBAL : WatchScope.WATCH;
        }
        if (tag.contains("WatchScope")) {
            try { data.watchScope = WatchScope.valueOf(tag.getString("WatchScope")); }
            catch (IllegalArgumentException ignored) { data.watchScope = WatchScope.WATCH; }
        }
        data.redirectToLook = tag.getBoolean("RedirectToLook");
        data.autoDeathRewind = tag.getBoolean("AutoDeathRewind");
        data.rewindModeAllowed = !tag.contains("RewindModeAllowed") || tag.getBoolean("RewindModeAllowed");
        data.rewindExemptInitiatorAllowed = !tag.contains("RewindExemptInitiatorAllowed") || tag.getBoolean("RewindExemptInitiatorAllowed");
        if (tag.contains("ProjectileStasisMode")) {
            try { data.projectileStasisMode = TimeStopManager.ProjectileStasisMode.valueOf(tag.getString("ProjectileStasisMode")); }
            catch (IllegalArgumentException ignored) { data.projectileStasisMode = TimeStopManager.ProjectileStasisMode.FLOWING; }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("PedestalsAffectPlayers", pedestalsAffectPlayers);
        tag.putBoolean("UnlockAllModes", unlockAllModes);
        ListTag allowedList = new ListTag();
        for (UUID id : allowedUsers) allowedList.add(NbtUtils.createUUID(id));
        tag.put("AllowedUsers", allowedList);
        tag.putBoolean("ServerForceGlobalMode", isServerForceGlobalMode());
        tag.putString("WatchScope", watchScope.name());
        tag.putBoolean("RedirectToLook", redirectToLook);
        tag.putBoolean("AutoDeathRewind", autoDeathRewind);
        tag.putBoolean("RewindModeAllowed", rewindModeAllowed);
        tag.putBoolean("RewindExemptInitiatorAllowed", rewindExemptInitiatorAllowed);
        tag.putString("ProjectileStasisMode", projectileStasisMode.name());
        return tag;
    }

    public boolean isServerForceGlobalMode() {
        return watchScope == WatchScope.GLOBAL;
    }

    public void setServerForceGlobalMode(boolean global) {
        setWatchScope(global ? WatchScope.GLOBAL : WatchScope.SPHERE);
    }

    public WatchScope getWatchScope() { return watchScope; }
    public void setWatchScope(WatchScope scope) { watchScope = scope; setDirty(); }
    public boolean isAutoDeathRewind() { return autoDeathRewind; }
    public void setAutoDeathRewind(boolean enabled) { autoDeathRewind = enabled; setDirty(); }
    public boolean isRedirectToLook() { return redirectToLook; }
    public void setRedirectToLook(boolean look) { redirectToLook = look; setDirty(); }
    public TimeStopManager.ProjectileStasisMode getProjectileStasisMode() { return projectileStasisMode; }
    public void setProjectileStasisMode(TimeStopManager.ProjectileStasisMode mode) { this.projectileStasisMode = mode; setDirty(); }

    public static final SavedData.Factory<TimeStopSavedData> FACTORY = new SavedData.Factory<>(
            TimeStopSavedData::new,
            TimeStopSavedData::load,
            null
    );

    public static TimeStopSavedData get() {
        MinecraftServer server = Services.PLATFORM.getCurrentServer();
        if (server == null) return new TimeStopSavedData();
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }
}
