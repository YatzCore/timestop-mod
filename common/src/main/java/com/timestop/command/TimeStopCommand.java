package com.timestop.command;
import net.minecraft.world.item.ItemStack;
import com.timestop.item.WatchTier;
import com.timestop.item.AbstractWatchItem;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.timestop.config.TimeStopConfig;
import com.timestop.core.TimeStopManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class TimeStopCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("timestop")
                // Personal preference: any player may turn their own projectile catching on or off.
                .then(Commands.literal("catching")
                        .executes(ctx -> catching(ctx.getSource(), null))
                        .then(Commands.literal("on").executes(ctx -> catching(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> catching(ctx.getSource(), false))))
                .then(Commands.literal("pedestal").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("affectplayers")
                                .executes(ctx -> pedestalPlayers(ctx.getSource(), null))
                                .then(Commands.argument("enabled", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> pedestalPlayers(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "enabled"))))))
                // Admin controls (Requires permission level 2)
                .then(Commands.literal("start")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.TIME_STOP))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.TIME_STOP)))
                        .then(Commands.literal("timestop")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.TIME_STOP))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.TIME_STOP))))
                        .then(Commands.literal("prediction")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.TIME_PREDICTION))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.TIME_PREDICTION))))
                        .then(Commands.literal("combatslow")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.COMBAT_SLOW))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.COMBAT_SLOW))))
                        .then(Commands.literal("selfacceleration")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.SELF_ACCELERATION))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.SELF_ACCELERATION))))
                        .then(Commands.literal("slowmotion")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.SLOW_MOTION))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.SLOW_MOTION))))
                        .then(Commands.literal("matrix")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.MATRIX))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.MATRIX))))
                        .then(Commands.literal("superhot")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.SUPERHOT))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.SUPERHOT))))
                        .then(Commands.literal("fastforward")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.FAST_FORWARD))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.FAST_FORWARD))))
                        .then(Commands.literal("deceleration")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.DECELERATION_FIELD))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.DECELERATION_FIELD))))
                        .then(Commands.literal("rewind")
                                .executes(ctx -> startTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.REWIND))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 60))
                                        .executes(ctx -> startTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.REWIND)))))
                .then(Commands.literal("rewind")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> executeDirectRewind(ctx.getSource(), TimeStopConfig.rewindDurationSeconds()))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 60))
                                .executes(ctx -> executeDirectRewind(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds"))))
                        .then(Commands.literal("mode")
                                .then(Commands.literal("burst")
                                        .executes(ctx -> setRewindMode(ctx.getSource(), "BURST")))
                                .then(Commands.literal("continuous")
                                        .executes(ctx -> setRewindMode(ctx.getSource(), "CONTINUOUS"))))
                        .then(Commands.literal("speed")
                                .executes(ctx -> showSpeed(ctx.getSource(),"rewind",TimeStopConfig.COMMON.rewindSpeed.get()))
                                .then(Commands.argument("value",DoubleArgumentType.doubleArg(.1,20))
                                        .executes(ctx -> setSpeed(ctx.getSource(),"rewind",DoubleArgumentType.getDouble(ctx,"value")))))
                        .then(Commands.literal("ondeath")
                                .executes(ctx -> showDeathRewind(ctx.getSource()))
                                .then(Commands.argument("enabled", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> {
                                             com.timestop.core.TimeStopSavedData.get().setAutoDeathRewind(
                                                     com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "enabled"));
                                             return showDeathRewind(ctx.getSource());
                                        })))
                        .then(Commands.literal("autodeath")
                                .executes(ctx -> showDeathRewind(ctx.getSource()))
                                .then(Commands.argument("enabled", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> {
                                             com.timestop.core.TimeStopSavedData.get().setAutoDeathRewind(
                                                     com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "enabled"));
                                             return showDeathRewind(ctx.getSource());
                                        })))
                        .then(Commands.literal("buffer")
                                .executes(ctx -> showRewindStatus(ctx.getSource()))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> resetRewindBuffer(ctx.getSource())))
                                .then(Commands.literal("clear")
                                        .executes(ctx -> clearRewindBuffer(ctx.getSource())))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 60))
                                        .executes(ctx -> setRewindBuffer(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> resetRewindBuffer(ctx.getSource())))
                        .then(Commands.literal("clear")
                                .executes(ctx -> clearRewindBuffer(ctx.getSource())))
                        .then(Commands.literal("include")
                                .executes(ctx -> showRewindAllowed(ctx.getSource()))
                                .then(Commands.argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> setRewindAllowed(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "allowed")))))
                        .then(Commands.literal("allow")
                                .executes(ctx -> showRewindAllowed(ctx.getSource()))
                                .then(Commands.argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> setRewindAllowed(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "allowed")))))
                        .then(Commands.literal("allowed")
                                .executes(ctx -> showRewindAllowed(ctx.getSource()))
                                .then(Commands.argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> setRewindAllowed(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "allowed")))))
                        .then(Commands.literal("enable")
                                .executes(ctx -> setRewindAllowed(ctx.getSource(), true)))
                        .then(Commands.literal("disable")
                                .executes(ctx -> setRewindAllowed(ctx.getSource(), false)))
                        .then(Commands.literal("on")
                                .executes(ctx -> setRewindAllowed(ctx.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(ctx -> setRewindAllowed(ctx.getSource(), false)))
                        .then(Commands.literal("allowexempt")
                                .executes(ctx -> showRewindExemptAllowed(ctx.getSource()))
                                .then(Commands.argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> setRewindExemptAllowed(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "allowed")))))
                        .then(Commands.literal("exempt")
                                .executes(ctx -> showPlayerRewindExempt(ctx.getSource()))
                                .then(Commands.argument("exempt", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> setPlayerRewindExempt(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "exempt")))))
                        .then(Commands.literal("status")
                                .executes(ctx -> showRewindStatus(ctx.getSource())))
                        .then(Commands.literal("duration")
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 60))
                                        .executes(ctx -> setWatchRewindDuration(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))))
                        .then(Commands.literal("self")
                                .executes(ctx -> executeSelfRewind(ctx.getSource(), -1, false))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 60))
                                        .executes(ctx -> executeSelfRewind(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds"), false))
                                        .then(Commands.argument("withInventory", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                                .executes(ctx -> executeSelfRewind(ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "seconds"),
                                                        com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "withInventory")))))))
                .then(Commands.literal("owner")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showOwnerStatus(ctx.getSource()))
                        .then(Commands.literal("status").executes(ctx -> showOwnerStatus(ctx.getSource())))
                        .then(Commands.literal("clear").executes(ctx -> clearOwners(ctx.getSource())))
                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> setOwner(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> addOwner(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> removeOwner(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("unlockmodes")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showUnlockModes(ctx.getSource()))
                        .then(Commands.literal("on").executes(ctx -> setUnlockModes(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> setUnlockModes(ctx.getSource(), false)))
                        .then(Commands.argument("enabled", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                .executes(ctx -> setUnlockModes(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "enabled")))))
                .then(buildWatchSubtree())
                .then(Commands.literal("buffer")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showRewindStatus(ctx.getSource()))
                        .then(Commands.literal("reset")
                                .executes(ctx -> resetRewindBuffer(ctx.getSource())))
                        .then(Commands.literal("clear")
                                .executes(ctx -> clearRewindBuffer(ctx.getSource())))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 60))
                                .executes(ctx -> setRewindBuffer(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))))
                .then(Commands.literal("stop")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> stopTimeStop(ctx.getSource())))
                .then(Commands.literal("toggle")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> toggleTimeStop(ctx.getSource(), 0, com.timestop.core.TimeMode.TIME_STOP))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                .executes(ctx -> toggleTimeStop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds") * 20, com.timestop.core.TimeMode.TIME_STOP))))
                .then(Commands.literal("exempt")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("add")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> addExempt(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> removeExempt(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"))))))
                .then(Commands.literal("servermode")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("global")
                                .executes(ctx -> setServerMode(ctx.getSource(), true)))
                        .then(Commands.literal("bubble")
                                .executes(ctx -> setServerMode(ctx.getSource(), false))))
                .then(Commands.literal("scope")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showStatus(ctx.getSource()))
                        .then(Commands.literal("global").executes(ctx -> setServerMode(ctx.getSource(), true)))
                        .then(Commands.literal("sphere").executes(ctx -> setServerMode(ctx.getSource(), false)))
                        .then(Commands.literal("bubble").executes(ctx -> setServerMode(ctx.getSource(), false)))
                        .then(Commands.literal("watch").executes(ctx -> {
                            com.timestop.core.TimeStopSavedData.get().setWatchScope(com.timestop.core.TimeStopSavedData.WatchScope.WATCH);
                            ctx.getSource().sendSuccess(() -> Component.literal("Watch scope follows each watch's own setting on its next activation."), true);
                            return 1;
                        })))
                .then(Commands.literal("redirect")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showStatus(ctx.getSource()))
                        .then(Commands.literal("look").executes(ctx -> setRedirection(ctx.getSource(), true)))
                        .then(Commands.literal("return").executes(ctx -> setRedirection(ctx.getSource(), false))))
                .then(Commands.literal("globalmode")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("enabled", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                .executes(ctx -> setServerMode(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "enabled")))))
                .then(Commands.literal("status")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showStatus(ctx.getSource())))
                .then(Commands.literal("allowrewind")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showRewindAllowed(ctx.getSource()))
                        .then(Commands.argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                .executes(ctx -> setRewindAllowed(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "allowed")))))
                .then(Commands.literal("rewindinclude")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> showRewindAllowed(ctx.getSource()))
                        .then(Commands.argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                .executes(ctx -> setRewindAllowed(ctx.getSource(), com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "allowed")))))
                .then(buildSpeedSubtree())
                // Time Sync & Resonators (Accessible to ALL players without OP)
                .then(buildSyncSubtree("sync"))
                .then(buildSyncSubtree("timesync"))
        );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSyncSubtree(String name) {
        return Commands.literal(name)
                .then(Commands.literal("add")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> SyncCommand.sendRequest(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("accept")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> SyncCommand.acceptRequest(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("decline")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> SyncCommand.declineRequest(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    ServerPlayer p = ctx.getSource().getPlayer();
                                    if (p != null) {
                                        for (java.util.UUID u : com.timestop.sync.SyncManager.getResonators(p.getUUID())) {
                                            builder.suggest(com.timestop.sync.SyncManager.getPlayerName(u));
                                        }
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> SyncCommand.removeSyncByName(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("list")
                        .executes(ctx -> SyncCommand.listSync(ctx.getSource())))
                .then(Commands.literal("clear")
                        .executes(ctx -> SyncCommand.clearSync(ctx.getSource())))
                .then(Commands.literal("help")
                        .executes(ctx -> SyncCommand.showHelp(ctx.getSource())))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> SyncCommand.sendRequest(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                .executes(ctx -> SyncCommand.showHelp(ctx.getSource()));
    }

    private static int startTimeStop(CommandSourceStack source, int durationTicks, com.timestop.core.TimeMode mode) {
        if (mode == com.timestop.core.TimeMode.REWIND) {
            if (!com.timestop.core.TimeStopManager.isRewindAllowed()) {
                source.sendFailure(Component.literal("§c[TimeStop] Rewind mode has been disabled by the server administrator."));
                return 0;
            }
            int ticks = durationTicks > 0 ? durationTicks : com.timestop.config.TimeStopConfig.rewindDurationSeconds() * 20;
            if ("BURST".equalsIgnoreCase(TimeStopConfig.COMMON.rewindMode.get()))
                return executeDirectRewind(source, Math.max(1, ticks / 20));
            var recorder = com.timestop.core.rewind.TickRecorder.getInstance();
            recorder.finishFrame(source.getServer());
            var buffer = recorder.getTimelineBuffer();
            int available = buffer.getFrameCount();
            if (available <= 0) {
                source.sendFailure(Component.literal("§c[TimeStop] Rewind buffer is empty. History records as the world runs."));
                return 0;
            }
            int playableTicks = Math.min(ticks, available);
            TimeStopManager.startContinuousRewind(source.getLevel(), source.getPlayer(), playableTicks);
            source.sendSuccess(() -> Component.literal("Rewinding " + String.format(java.util.Locale.ROOT, "%.1f", playableTicks / 20.0) + "s of available history."), false);
            return 1;
        }
        ServerLevel level = source.getLevel();
        ServerPlayer player = source.getPlayer();

        if (TimeStopManager.isTimeStopped(level) && !com.timestop.core.TemporalBubbleManager.hasActiveBubbles() && !com.timestop.core.rewind.LocalRewind.hasActive()) {
            source.sendFailure(Component.literal("Time distortion is already active!"));
            return 0;
        }

        TimeStopManager.startTimeStop(level, player, durationTicks, mode);
        String durationStr = durationTicks > 0 ? (durationTicks / 20) + " seconds" : "indefinitely";
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Global " + mode.name() + " activated for " + durationStr + " across the server."), true);
        return 1;
    }

    private static int stopTimeStop(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        boolean hadPedestal = com.timestop.core.TemporalBubbleManager.getActiveBubbles().values().stream().anyMatch(com.timestop.core.TemporalBubble::isStationary);
        com.timestop.pedestal.PedestalManager.disarmAll();

        if (!hadPedestal && !TimeStopManager.isTimeStopped(level) && !com.timestop.core.TemporalBubbleManager.hasActiveBubbles() && !com.timestop.core.rewind.LocalRewind.hasActive()) {
            source.sendFailure(Component.literal("Time is not currently stopped!"));
            return 0;
        }

        com.timestop.core.rewind.LocalRewind.clear();
        com.timestop.core.TemporalBubbleManager.stopAllBubbles(level);
        TimeStopManager.resumeTime(level);
        source.sendSuccess(() -> Component.literal("§bAll temporal bubbles collapsed and time resumed."), true);
        return 1;
    }

    private static int toggleTimeStop(CommandSourceStack source, int durationTicks, com.timestop.core.TimeMode mode) {
        ServerLevel level = source.getLevel();
        if (TimeStopManager.isTimeStopped(level) || com.timestop.core.TemporalBubbleManager.hasActiveBubbles() || com.timestop.core.rewind.LocalRewind.hasActive()) {
            return stopTimeStop(source);
        } else {
            return startTimeStop(source, durationTicks, mode);
        }
    }

    /** Your own projectile catching: right-click snatching, the Rune of Snatching and the Orbital rune's auto-catch. */
    private static int catching(CommandSourceStack source, Boolean enabled) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (enabled != null) {
            com.timestop.core.CatchingPreference.setDisabled(player.getUUID(), !enabled);
            com.timestop.network.ModMessages.sendToPlayer(new com.timestop.network.SyncCatchingDisabledPacket(!enabled), player);
        }
        boolean on = !com.timestop.core.CatchingPreference.isDisabled(player);
        source.sendSuccess(() -> Component.literal("Projectile catching (snatching and orbital catch) is " + (on ? "ON" : "OFF")
                + ". Use /timestop catching " + (on ? "off" : "on") + " to switch."), false);
        return on ? 1 : 0;
    }

    private static int pedestalPlayers(CommandSourceStack source, Boolean enabled) {
        var data = com.timestop.core.TimeStopSavedData.get();
        if (enabled != null) {
            data.setPedestalsAffectPlayers(enabled);
            com.timestop.pedestal.PedestalManager.serverTick();
        }
        source.sendSuccess(() -> Component.literal("Pedestals affect non-exempt players: " + data.pedestalsAffectPlayers()), enabled != null);
        return 1;
    }

    private static int addExempt(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            TimeStopManager.addExemptPlayer(player.getUUID());
            source.sendSuccess(() -> Component.literal("Added §e" + player.getName().getString() + "§r to time stop exemption list."), true);
        }
        if (TimeStopManager.isGlobalTimeStopped()) {
            com.timestop.network.ModMessages.sendToClients(new com.timestop.network.TimeStopSyncPacket(
                    true, TimeStopManager.getRemainingTicks(), TimeStopManager.getInitiatorUuid(),
                    TimeStopManager.getCurrentMode(), TimeStopManager.getExemptPlayers()));
        }
        return players.size();
    }

    private static int removeExempt(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            TimeStopManager.removeExemptPlayer(player.getUUID());
            source.sendSuccess(() -> Component.literal("Removed §e" + player.getName().getString() + "§r from time stop exemption list."), true);
        }
        if (TimeStopManager.isGlobalTimeStopped()) {
            com.timestop.network.ModMessages.sendToClients(new com.timestop.network.TimeStopSyncPacket(
                    true, TimeStopManager.getRemainingTicks(), TimeStopManager.getInitiatorUuid(),
                    TimeStopManager.getCurrentMode(), TimeStopManager.getExemptPlayers()));
        }
        return players.size();
    }

    private static int setServerMode(CommandSourceStack source, boolean global) {
        TimeStopManager.setServerForceGlobalMode(global);
        if (global) {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Server-wide mode updated: §aGLOBAL (Full Server)§6. All watches affect the entire server on their next activation!"), true);
        } else {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Server-wide mode updated: §bBUBBLE (Localized)§6. All watches produce localized spheres on their next activation, including watches set to global."), true);
        }
        return 1;
    }

    private static int setRedirection(CommandSourceStack source, boolean look) {
        com.timestop.core.TimeStopSavedData.get().setRedirectToLook(look);
        source.sendSuccess(() -> Component.literal(look
                ? "Projectile redirection: LOOK. New deflections and shield volleys follow your aim."
                : "Projectile redirection: RETURN. Shots return to the sender; Vector Control runes override this."), true);
        return 1;
    }

    private static int showStatus(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("Watch scope: " + com.timestop.core.TimeStopSavedData.get().getWatchScope()
                + "; projectile redirection: " + (com.timestop.core.TimeStopSavedData.get().isRedirectToLook() ? "LOOK" : "RETURN")
                + "; rewind mode: " + (TimeStopManager.isRewindAllowed() ? "ENABLED" : "DISABLED")), false);

        if (com.timestop.core.TemporalBubbleManager.hasActiveBubbles()) {
            int count = com.timestop.core.TemporalBubbleManager.getActiveBubbles().size();
            source.sendSuccess(() -> Component.literal("§6Active Temporal Bubbles: §a" + count), false);
            for (com.timestop.core.TemporalBubble b : com.timestop.core.TemporalBubbleManager.getActiveBubbles().values()) {
                String dur = b.getRemainingTicks() > 0 ? (b.getRemainingTicks() / 20) + "s" : "Indefinite";
                source.sendSuccess(() -> Component.literal(" - §e" + b.getTier().getDisplayName() + " §f(" + (int) b.getRadius() + "m): §a" + b.getMode().name() + " §7[" + dur + "]"), false);
            }
            return 1;
        }

        boolean active = TimeStopManager.isGlobalTimeStopped();
        if (active) {
            int remaining = TimeStopManager.getRemainingTicks();
            String duration = remaining > 0 ? (remaining / 20) + "s remaining" : "Indefinite";
            source.sendSuccess(() -> Component.literal("§6Time Stop Status: §aACTIVE §f(" + duration + ")"), false);
        } else {
            source.sendSuccess(() -> Component.literal("§6Time Stop Status: §cINACTIVE"), false);
        }
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpeedSubtree() {
        return Commands.literal("speed")
                .executes(ctx -> showSpeeds(ctx.getSource()))
                .then(Commands.literal("reset")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> resetSpeeds(ctx.getSource())))
                .then(Commands.literal("fastforward")
                        .executes(ctx -> showSpeed(ctx.getSource(), "fastforward", TimeStopConfig.COMMON.fastForwardRate.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(1.1, 50.0))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "fastforward", DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("slowmotion")
                        .executes(ctx -> showSpeed(ctx.getSource(), "slowmotion", TimeStopConfig.COMMON.slowMotionRate.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.01, 0.99))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "slowmotion", DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("rewind")
                        .executes(ctx -> showSpeed(ctx.getSource(), "rewind", TimeStopConfig.COMMON.rewindSpeed.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(.1, 20))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "rewind", DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("prediction")
                        .executes(ctx -> showSpeed(ctx.getSource(), "prediction", TimeStopConfig.COMMON.predictionRate.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.01, 0.99))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "prediction", DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("matrix")
                        .executes(ctx -> showSpeed(ctx.getSource(), "matrix", TimeStopConfig.COMMON.matrixRate.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.01, 0.99))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "matrix", DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("superhot")
                        .executes(ctx -> showSpeed(ctx.getSource(), "superhot", TimeStopConfig.COMMON.superhotIdleRate.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.005, 0.80))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "superhot", DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("drag")
                        .executes(ctx -> showSpeed(ctx.getSource(), "drag", TimeStopConfig.COMMON.decelerationDrag.get()))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.001, 0.95))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> setSpeed(ctx.getSource(), "drag", DoubleArgumentType.getDouble(ctx, "value")))));
    }

    private static int setSpeed(CommandSourceStack source, String key, double value) {
        switch (key) {
            case "fastforward" -> TimeStopConfig.COMMON.fastForwardRate.set(TimeStopConfig.clampFastForward(value));
            case "slowmotion" -> TimeStopConfig.COMMON.slowMotionRate.set(TimeStopConfig.clampSlowMotion(value));
            case "rewind" -> TimeStopConfig.COMMON.rewindSpeed.set(TimeStopConfig.clampRewindSpeed(value));
            case "prediction" -> TimeStopConfig.COMMON.predictionRate.set(TimeStopConfig.clampPrediction(value));
            case "matrix" -> TimeStopConfig.COMMON.matrixRate.set(TimeStopConfig.clampMatrix(value));
            case "superhot" -> TimeStopConfig.COMMON.superhotIdleRate.set(TimeStopConfig.clampSuperhotIdle(value));
            case "drag" -> TimeStopConfig.COMMON.decelerationDrag.set(TimeStopConfig.clampDecelerationDrag(value));
        }
        TimeStopConfig.save();
        com.timestop.network.ModMessages.sendToClients(com.timestop.network.SyncSpeedConfigPacket.current());
        source.sendSuccess(() -> Component.literal(String.format("§6[TimeStop] %s speed multiplier set to §a%.3fx§6.", key, value)), true);
        return 1;
    }

    private static int resetSpeeds(CommandSourceStack source) {
        TimeStopConfig.resetSpeedsToDefaults();
        TimeStopConfig.save();
        com.timestop.network.ModMessages.sendToClients(com.timestop.network.SyncSpeedConfigPacket.current());
        source.sendSuccess(() -> Component.literal("§6[TimeStop] All speed multipliers reset to default calibration."), true);
        return 1;
    }

    private static int showSpeed(CommandSourceStack source, String key, double value) {
        source.sendSuccess(() -> Component.literal(String.format("§6[TimeStop] %s multiplier: §a%.3fx", key, value)), false);
        return 1;
    }

    private static int showSpeeds(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§6=== TimeStop Speed Multipliers ==="), false);
        source.sendSuccess(() -> Component.literal(String.format(" §eFast Forward: §a%.2fx §7[1.1x - 50.0x]", TimeStopConfig.COMMON.fastForwardRate.get())), false);
        source.sendSuccess(() -> Component.literal(String.format(" §eSlow Motion:  §a%.2fx §7[0.01x - 0.99x]", TimeStopConfig.COMMON.slowMotionRate.get())), false);
        source.sendSuccess(() -> Component.literal(String.format(" §eRewind:       §a%.2fx §7[0.1x - 20.0x]", TimeStopConfig.COMMON.rewindSpeed.get())), false);
        source.sendSuccess(() -> Component.literal(String.format(" §ePrediction:   §a%.2fx §7[0.01x - 0.99x]", TimeStopConfig.COMMON.predictionRate.get())), false);
        source.sendSuccess(() -> Component.literal(String.format(" §eMatrix:       §a%.2fx §7[0.01x - 0.99x]", TimeStopConfig.COMMON.matrixRate.get())), false);
        source.sendSuccess(() -> Component.literal(String.format(" §eSuperhot Idle:§a%.3fx §7[0.005x - 0.80x]", TimeStopConfig.COMMON.superhotIdleRate.get())), false);
        source.sendSuccess(() -> Component.literal(String.format(" §eDecel Drag:   §a%.3fx §7[0.001x - 0.95x]", TimeStopConfig.COMMON.decelerationDrag.get())), false);
        return 1;
    }

    private static int executeDirectRewind(CommandSourceStack source, int seconds) {
        if (!com.timestop.core.TimeStopManager.isRewindAllowed()) {
            source.sendFailure(Component.literal("§c[TimeStop] Rewind mode has been disabled by the server administrator."));
            return 0;
        }
        if ("CONTINUOUS".equalsIgnoreCase(TimeStopConfig.COMMON.rewindMode.get())) {
            var recorder = com.timestop.core.rewind.TickRecorder.getInstance();
            recorder.finishFrame(source.getServer());
            var buffer = recorder.getTimelineBuffer();
            int available = buffer.getFrameCount();
            if (available <= 0) {
                source.sendFailure(Component.literal("§c[TimeStop] Rewind buffer is empty. History records as the world runs."));
                return 0;
            }
            int requestedTicks = seconds * 20;
            int playableTicks = Math.min(requestedTicks, available);
            TimeStopManager.startContinuousRewind(source.getLevel(), source.getPlayer(), playableTicks);
            source.sendSuccess(() -> Component.literal("Rewinding " + String.format(java.util.Locale.ROOT, "%.1f", playableTicks / 20.0) + "s of available history."), false);
            return 1;
        }
        ServerPlayer player = source.getPlayer();
        boolean rollbackInv = TimeStopConfig.COMMON.rollbackPlayerInventory.get();
        var result = com.timestop.core.rewind.RewindExecutor.execute(source.getServer(), seconds, player, rollbackInv, null);
        source.sendSuccess(result::toComponent, false);
        return result.success() ? 1 : 0;
    }

    private static int resetRewindBuffer(CommandSourceStack source) {
        com.timestop.core.rewind.LocalRewind.clear();
        if (TimeStopManager.isTimeStopped(source.getLevel())) {
            TimeStopManager.resumeTime(source.getLevel());
        }
        var recorder = com.timestop.core.rewind.TickRecorder.getInstance();
        recorder.reset();
        var buffer = recorder.getTimelineBuffer();
        buffer.resizeSeconds(30);
        TimeStopConfig.COMMON.rewindHistorySeconds.set(30);
        TimeStopConfig.save();
        com.timestop.network.ModMessages.sendToClients(com.timestop.network.SyncWatchConfigPacket.current());
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind buffer reset to default (30s, 0 recorded frames retained)."), true);
        return 1;
    }

    private static int clearRewindBuffer(CommandSourceStack source) {
        com.timestop.core.rewind.LocalRewind.clear();
        if (TimeStopManager.isTimeStopped(source.getLevel())) {
            TimeStopManager.resumeTime(source.getLevel());
        }
        var recorder = com.timestop.core.rewind.TickRecorder.getInstance();
        recorder.clearTrackingData();
        var buffer = recorder.getTimelineBuffer();
        buffer.clear();
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind buffer cleared (0 recorded frames retained, capacity " + (buffer.getCapacity() / 20) + "s retained)."), true);
        return 1;
    }

    private static int showDeathRewind(CommandSourceStack source) {
        boolean enabled = com.timestop.core.TimeStopSavedData.get().isAutoDeathRewind();
        source.sendSuccess(() -> Component.literal("Automatic death rewind: " + (enabled ? "ON" : "OFF")
                + (enabled ? ". Applies to all players; no rune is required or consumed. Uses the configured rewind mode and scope."
                           : ". Socketed rewind runes still work normally.")), true);
        return 1;
    }

    private static int setRewindBuffer(CommandSourceStack source, int seconds) {
        var buffer = com.timestop.core.rewind.TickRecorder.getInstance().getTimelineBuffer();
        buffer.resizeSeconds(seconds);
        TimeStopConfig.COMMON.rewindHistorySeconds.set(seconds);
        TimeStopConfig.save();
        com.timestop.network.ModMessages.sendToClients(com.timestop.network.SyncWatchConfigPacket.current());
        source.sendSuccess(() -> Component.literal("Rewind buffer set to " + seconds + "s (" + buffer.getFrameCount()
                + " recorded ticks retained); default rewind " + seconds + "s, memory budget " + buffer.getMaxMemoryBytes() / (1024 * 1024) + " MB. Longer history fills as you play."), true);
        return 1;
    }

    private static int setRewindMode(CommandSourceStack source, String mode) {
        TimeStopConfig.COMMON.rewindMode.set(mode.toUpperCase());
        TimeStopConfig.save();
        source.sendSuccess(() -> Component.literal("§a[TimeStop] Rewind mode set to: §e" + mode.toUpperCase()), true);
        return 1;
    }

    private static int setRewindAllowed(CommandSourceStack source, boolean allowed) {
        TimeStopManager.setRewindAllowed(allowed);
        if (allowed) {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind mode has been §aENABLED§6. It is now available on compatible watches and commands."), true);
        } else {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind mode has been §cDISABLED§6. It is now excluded from all watches."), true);
        }
        return 1;
    }

    private static int showRewindAllowed(CommandSourceStack source) {
        boolean allowed = TimeStopManager.isRewindAllowed();
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind mode inclusion on watches: " + (allowed ? "§aENABLED (Included)" : "§cDISABLED (Excluded)")), false);
        return 1;
    }

    private static int setRewindExemptAllowed(CommandSourceStack source, boolean allowed) {
        TimeStopManager.setRewindExemptAllowed(allowed);
        if (allowed) {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind initiator exemption has been §aENABLED§6 on Creative Watches."), true);
        } else {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind initiator exemption has been §cDISABLED§6 globally."), true);
        }
        return 1;
    }

    private static int showRewindExemptAllowed(CommandSourceStack source) {
        boolean allowed = TimeStopManager.isRewindExemptAllowed();
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Rewind initiator exemption server policy: " + (allowed ? "§aENABLED" : "§cDISABLED")), false);
        return 1;
    }

    private static int setPlayerRewindExempt(CommandSourceStack source, boolean exempt) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cOnly players holding a Creative Watch can configure rewind self-exemption."));
            return 0;
        }
        ItemStack watch = AbstractWatchItem.findActivationWatch(player);
        if (watch.isEmpty() || !(watch.getItem() instanceof AbstractWatchItem w && w.getTier() == WatchTier.CREATIVE)) {
            source.sendFailure(Component.literal("§cYou must hold a Creative Watch to configure rewind self-exemption."));
            return 0;
        }
        AbstractWatchItem.setRewindInitiatorExempt(watch, exempt);
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Creative Watch rewind self-exemption set to: " + (exempt ? "§aEXEMPT (World only)" : "§eINCLUDED (Normal)")), true);
        return 1;
    }

    private static int showPlayerRewindExempt(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cOnly players holding a Creative Watch can check rewind self-exemption."));
            return 0;
        }
        ItemStack watch = AbstractWatchItem.findActivationWatch(player);
        if (watch.isEmpty() || !(watch.getItem() instanceof AbstractWatchItem w && w.getTier() == WatchTier.CREATIVE)) {
            source.sendFailure(Component.literal("§cYou must hold a Creative Watch to check rewind self-exemption."));
            return 0;
        }
        boolean exempt = AbstractWatchItem.isRewindInitiatorExempt(watch);
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Creative Watch rewind self-exemption: " + (exempt ? "§aEXEMPT (World only)" : "§eINCLUDED (Normal)")), false);
        return 1;
    }

    private static int showRewindStatus(CommandSourceStack source) {
        var buffer = com.timestop.core.rewind.TickRecorder.getInstance().getTimelineBuffer();
        int frames = buffer.getFrameCount();
        long mb = buffer.getTotalEstimatedBytes() / (1024 * 1024);
        String mode = TimeStopConfig.COMMON.rewindMode.get();
        boolean allowed = TimeStopManager.isRewindAllowed();
        source.sendSuccess(() -> Component.literal(String.format(
                "§d[TimeStop Rewind Status]\n" +
                "§7• Watch Mode Allowed: %s\n" +
                "§7• Frames Recorded: §e%d / %d §7(%.1fs)\n" +
                "§7• Memory Used: §e%d / %d MB\n" +
                "§7• Default rewind: §e%ds §7| Memory-evicted frames: §e%d\n" +
                "§7• Mode: §e%s\n" +
                "§7• Recording: §a%b",
                allowed ? "§aYES (Included on watches)" : "§cNO (Excluded from watches)",
                frames, buffer.getCapacity(), frames / 20.0, mb, buffer.getMaxMemoryBytes() / (1024 * 1024),
                TimeStopConfig.rewindDurationSeconds(), buffer.getMemoryEvictedFrames(), mode, buffer.isRecording()
        )), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildWatchSubtree() {
        var watch = Commands.literal("watch").requires(source -> source.hasPermission(2));
        for (WatchTier tier : WatchTier.values()) {
            String key = tier.name().toLowerCase(java.util.Locale.ROOT);
            watch.then(Commands.literal(key)
                    .then(Commands.literal("duration")
                            .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 3600))
                                    .executes(ctx -> setWatchTierValue(ctx.getSource(), tier, "duration", IntegerArgumentType.getInteger(ctx, "seconds")))))
                    .then(Commands.literal("radius")
                            .then(Commands.argument("blocks", DoubleArgumentType.doubleArg(1.0, 512.0))
                                    .executes(ctx -> setWatchTierValue(ctx.getSource(), tier, "radius", DoubleArgumentType.getDouble(ctx, "blocks")))))
                    .then(Commands.literal("cooldown")
                            .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 3600))
                                    .executes(ctx -> setWatchTierValue(ctx.getSource(), tier, "cooldown", IntegerArgumentType.getInteger(ctx, "seconds"))))));
        }
        return watch;
    }

    private static int setWatchTierValue(CommandSourceStack source, WatchTier tier, String field, double value) {
        switch (field) {
            case "duration" -> TimeStopConfig.setTierDuration(tier, (int) Math.round(value));
            case "radius" -> TimeStopConfig.setTierRadius(tier, value);
            case "cooldown" -> TimeStopConfig.setTierCooldown(tier, (int) Math.round(value));
        }
        TimeStopConfig.save();
        com.timestop.network.ModMessages.sendToClients(com.timestop.network.SyncWatchConfigPacket.current());
        source.sendSuccess(() -> Component.literal(String.format("§6[TimeStop] %s %s set to §a%s§6.",
                tier.getDisplayName(), field,
                field.equals("radius") ? String.format(java.util.Locale.ROOT, "%.1fm", value) : ((int) Math.round(value)) + "s")), true);
        return 1;
    }

    private static int setWatchRewindDuration(CommandSourceStack source, int seconds) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cOnly players holding a watch can set per-watch rewind duration."));
            return 0;
        }
        ItemStack watch = AbstractWatchItem.findActivationWatch(player);
        if (watch.isEmpty()) {
            source.sendFailure(Component.literal("§cYou must hold or wear a Chronos Watch."));
            return 0;
        }
        int maxSec = TimeStopConfig.rewindDurationSeconds();
        int clamped = Math.max(1, Math.min(maxSec, seconds));
        AbstractWatchItem.setRewindSeconds(watch, clamped);
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        source.sendSuccess(() -> Component.literal("§d[TimeStop] Watch rewind duration set to §a" + clamped + "s§d (server buffer max: " + maxSec + "s)."), false);
        return 1;
    }

    private static int executeSelfRewind(CommandSourceStack source, int seconds, boolean withInventory) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cOnly players can run self rewind."));
            return 0;
        }
        ItemStack watch = AbstractWatchItem.findActivationWatch(player);
        int chosen = seconds > 0 ? seconds : (watch.isEmpty() ? TimeStopConfig.rewindDurationSeconds() : AbstractWatchItem.getRewindSeconds(watch));
        chosen = Math.max(1, Math.min(TimeStopConfig.rewindDurationSeconds(), chosen));
        if ("CONTINUOUS".equalsIgnoreCase(TimeStopConfig.COMMON.rewindMode.get())) {
            int finalChosen = chosen;
            if (com.timestop.core.rewind.SelfRewind.startContinuous(player, chosen, withInventory, () -> {})) {
                source.sendSuccess(() -> Component.literal("§d[TimeStop] Self rewind started! §7(" + finalChosen + "s, continuous" + (withInventory ? ", with inventory)" : ", inventory kept)")), false);
                return 1;
            }
            return 0;
        }
        var result = com.timestop.core.rewind.SelfRewind.execute(player, chosen, withInventory);
        if (result.success()) {
            int finalChosen = chosen;
            source.sendSuccess(() -> Component.literal("§d[TimeStop] Self rewind complete! §7(" + finalChosen + "s" + (withInventory ? ", with inventory)" : ", inventory kept)")), false);
            return 1;
        }
        source.sendFailure(result.toComponent());
        return 0;
    }

    private static int setOwner(CommandSourceStack source, ServerPlayer target) {
        com.timestop.core.TimeStopSavedData.get().setOwner(target.getUUID());
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Mod usage locked exclusively to §a" + target.getName().getString() + "§6."), true);
        return 1;
    }

    private static int addOwner(CommandSourceStack source, ServerPlayer target) {
        com.timestop.core.TimeStopSavedData.get().addAllowedUser(target.getUUID());
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Added §a" + target.getName().getString() + "§6 to authorized watch users."), true);
        return 1;
    }

    private static int removeOwner(CommandSourceStack source, ServerPlayer target) {
        com.timestop.core.TimeStopSavedData.get().removeAllowedUser(target.getUUID());
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Removed §e" + target.getName().getString() + "§6 from authorized watch users."), true);
        return 1;
    }

    private static int clearOwners(CommandSourceStack source) {
        com.timestop.core.TimeStopSavedData.get().clearAllowedUsers();
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Owner lock cleared. Anyone can now use chronos watches."), true);
        return 1;
    }

    private static int showOwnerStatus(CommandSourceStack source) {
        var allowed = com.timestop.core.TimeStopSavedData.get().getAllowedUsers();
        if (allowed.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Owner lock: §aOFF §7(all players can use watches)"), false);
        } else {
            StringBuilder names = new StringBuilder();
            for (java.util.UUID id : allowed) {
                if (names.length() > 0) names.append(", ");
                ServerPlayer online = source.getServer().getPlayerList().getPlayer(id);
                names.append(online != null ? online.getName().getString() : id.toString());
            }
            source.sendSuccess(() -> Component.literal("§6[TimeStop] Authorized watch users (" + allowed.size() + "): §a" + names), false);
        }
        return 1;
    }

    private static int setUnlockModes(CommandSourceStack source, boolean enabled) {
        com.timestop.core.TimeStopSavedData.get().setUnlockAllModes(enabled);
        com.timestop.network.ModMessages.sendToClients(com.timestop.network.SyncWatchConfigPacket.current());
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Unlock all modes on all watches: " + (enabled ? "§aON" : "§cOFF")), true);
        return 1;
    }

    private static int showUnlockModes(CommandSourceStack source) {
        boolean enabled = com.timestop.core.TimeStopSavedData.get().isUnlockAllModes();
        source.sendSuccess(() -> Component.literal("§6[TimeStop] Unlock all modes on all watches: " + (enabled ? "§aON" : "§cOFF")), false);
        return 1;
    }
}
