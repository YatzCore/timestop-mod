package com.timestop.core.rewind;

import com.timestop.config.TimeStopConfig;
import com.timestop.core.TemporalBubble;
import com.timestop.core.TemporalBubbleManager;
import com.timestop.core.TimeStopManager;
import com.timestop.core.rewind.data.PlayerDelta;
import com.timestop.core.rewind.data.TickFrame;
import com.timestop.network.ModMessages;
import com.timestop.network.RewindFeedbackPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Recalls only the initiating player back in time without modifying blocks, entities,
 * other players, or consuming frames from the shared TimelineBuffer.
 * Supports both BURST (instant jump) and CONTINUOUS (frame-by-frame playback) rewind modes.
 */
public final class SelfRewind {
    private record Job(UUID owner, Deque<PlayerDelta> deltas, int totalTicks, boolean rollbackInventory,
                       Runnable completed, double[] accumulator) {}

    private static final Map<UUID, Job> jobs = new LinkedHashMap<>();

    private SelfRewind() {}

    public static boolean isActive(UUID playerUuid) {
        return playerUuid != null && jobs.containsKey(playerUuid);
    }

    public static boolean hasActive() {
        return !jobs.isEmpty();
    }

    public static boolean cancel(UUID playerUuid) {
        Job job = jobs.remove(playerUuid);
        if (job == null) return false;
        if (job.completed != null) job.completed.run();
        return true;
    }

    public static void clear() {
        for (Job job : new ArrayList<>(jobs.values())) {
            jobs.remove(job.owner);
        }
    }

    public static RewindExecutor.RewindResult execute(ServerPlayer player, int seconds, boolean rollbackInventory) {
        if (!TimeStopManager.isRewindAllowed()) {
            return new RewindExecutor.RewindResult(false, 0, 0, 0, 0, 0, 0,
                    List.of("Rewind mode has been disabled by the server administrator."));
        }
        TickRecorder recorder = TickRecorder.getInstance();
        recorder.finishFrame(player.server);
        int ticks = Math.max(1, seconds) * 20;
        List<TickFrame> frames = recorder.getTimelineBuffer().getFramesForRewind(ticks);
        if (frames.isEmpty()) {
            return new RewindExecutor.RewindResult(false, 0, 0, 0, 0, 0, 0,
                    List.of("No personal history recorded yet."));
        }
        PlayerDelta oldest = null;
        for (int i = frames.size() - 1; i >= 0; i--) {
            PlayerDelta pd = frames.get(i).getPlayerDeltas().get(player.getUUID());
            if (pd != null) {
                oldest = pd;
                break;
            }
        }
        if (oldest == null) {
            return new RewindExecutor.RewindResult(false, 0, 0, 0, 0, 0, 0,
                    List.of("No personal history recorded yet."));
        }
        applyDelta(player, oldest, rollbackInventory);
        return new RewindExecutor.RewindResult(true, frames.size(), 0, 0, 0, 0, 1, List.of());
    }

    public static boolean startContinuous(ServerPlayer player, int seconds, boolean rollbackInventory, Runnable completed) {
        if (!TimeStopManager.isRewindAllowed()) {
            player.displayClientMessage(Component.literal("§c[TimeStop] Rewind mode has been disabled by the server administrator!"), true);
            return false;
        }
        TemporalBubble oldBubble = TemporalBubbleManager.getPlayerBubble(player.getUUID());
        if (oldBubble != null) {
            TemporalBubbleManager.stopBubble(player.serverLevel(), oldBubble);
        }
        TickRecorder recorder = TickRecorder.getInstance();
        recorder.finishFrame(player.server);
        int ticks = Math.max(1, seconds) * 20;
        List<TickFrame> frames = recorder.getTimelineBuffer().getFramesForRewind(ticks);
        Deque<PlayerDelta> deltas = new ArrayDeque<>();
        for (TickFrame frame : frames) {
            PlayerDelta pd = frame.getPlayerDeltas().get(player.getUUID());
            if (pd != null) {
                deltas.addLast(pd);
            }
        }
        if (deltas.isEmpty()) {
            player.displayClientMessage(Component.literal("§c[TimeStop] No personal history recorded yet."), true);
            return false;
        }
        jobs.remove(player.getUUID());
        Job job = new Job(player.getUUID(), deltas, deltas.size(), rollbackInventory, completed, new double[]{0.0});
        jobs.put(player.getUUID(), job);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.5F, 0.85F);
        ModMessages.sendToPlayer(new RewindFeedbackPacket(
                String.format(Locale.ROOT, "§d[TimeStop] Self rewind started! §7(%.1fs)", deltas.size() / 20.0), true), player);
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (jobs.isEmpty()) return;
        for (Job job : new ArrayList<>(jobs.values())) {
            ServerPlayer owner = server.getPlayerList().getPlayer(job.owner);
            if (owner == null || !owner.isAlive()) {
                jobs.remove(job.owner);
                if (job.completed != null) job.completed.run();
                continue;
            }
            double speed = TimeStopConfig.COMMON.rewindSpeed.get();
            job.accumulator[0] += speed;
            int framesToConsume = (int) job.accumulator[0];
            if (framesToConsume <= 0) continue;
            job.accumulator[0] -= framesToConsume;
            int count = Math.min(framesToConsume, job.deltas.size());
            if (count <= 0) continue;
            PlayerDelta target = null;
            for (int i = 0; i < count; i++) {
                target = job.deltas.removeFirst();
            }
            if (target != null) {
                applyDelta(owner, target, job.rollbackInventory);
            }
            if (job.deltas.isEmpty()) {
                jobs.remove(job.owner);
                owner.serverLevel().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.5F, 1.0F);
                ModMessages.sendToPlayer(new RewindFeedbackPacket("§d[TimeStop] Self rewind complete!", true), owner);
                if (job.completed != null) job.completed.run();
            } else if (job.deltas.size() % 20 == 0) {
                ModMessages.sendToPlayer(new RewindFeedbackPacket(String.format(Locale.ROOT,
                        "Self Rewind: %.1fs remaining", job.deltas.size() / 20.0), true), owner);
            }
        }
    }

    private static void applyDelta(ServerPlayer player, PlayerDelta delta, boolean rollbackInventory) {
        if (player.isPassenger()) {
            player.stopRiding();
        }
        if (player.isDeadOrDying()) {
            player.deathTime = 0;
        }
        delta.restoreTo(player, rollbackInventory);
    }
}
