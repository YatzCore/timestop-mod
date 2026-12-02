package com.timestop.combat;

import com.timestop.core.TimeStopManager;
import com.timestop.item.AbstractWatchItem;
import com.timestop.item.rune.RuneType;
import com.timestop.item.rune.TemporalRuneItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles automated tactical defenses provided by socketed Temporal Runes:
 * - DEFLECTION (Auto-Parry)
 * - SNATCHING (Auto-Collector)
 * - PHASING (Auto-Ender Dodge with absolute projectile intangibility)
 */
public class RuneManager {

    private static final Map<UUID, Long> PHASE_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> INTANGIBILITY_UNTIL = new ConcurrentHashMap<>();

    /**
     * Intercepts any incoming projectile damage for players protected by the Phasing Rune.
     * Guarantees that volleys of arrows can never pierce the player's evasion.
     */
    public static boolean onLivingAttack(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            if (source.is(DamageTypeTags.IS_PROJECTILE)) {
                Entity direct = source.getDirectEntity();
                Projectile proj = direct instanceof Projectile p ? p : null;

                // 1. Kinetic Barrier Guard Check (Manual Guard)
                if (KineticPalmManager.isGuarding(player) && hasRune(player, RuneType.KINETIC_BARRIER)) {
                    if (proj != null) {
                        KineticPalmManager.captureOnImpact(player, proj);
                    }
                    return true;
                }

                // 2. Snatching (Priority when sneaking/crouching)
                if ((player.isShiftKeyDown() || player.isCrouching()) && hasRune(player, RuneType.SNATCHING) && proj != null) {
                    TemporalInteractionEvents.snatchProjectile(proj, player);
                    player.displayClientMessage(Component.literal("[Rune of Snatching] Captured!").withStyle(ChatFormatting.GOLD), true);
                    return true;
                }

                // 3. Deflection (Parry & Redirection - parries fireballs, arrows, etc.)
                if (hasRune(player, RuneType.DEFLECTION) && proj != null) {
                    if (!com.timestop.platform.EntityDataHelper.getPersistentData(proj).getBoolean("AutoParried")) {
                        com.timestop.platform.EntityDataHelper.getPersistentData(proj).putBoolean("AutoParried", true);
                        TimeStopManager.deflectDynamicProjectile(proj, player);
                        player.displayClientMessage(Component.literal("[Rune of Redirection] Parried!").withStyle(ChatFormatting.AQUA), true);
                        return true;
                    }
                }

                // 4. Orbital Rune Check
                if (hasRune(player, RuneType.ORBITAL) && proj != null && player.level() instanceof ServerLevel sl) {
                    if (OrbitalProjectileManager.canAutoCapture(player, proj)) {
                        OrbitalProjectileManager.captureProjectile(player, proj, sl);
                        return true;
                    }
                }

                // 5. Snatching (Normal when not sneaking)
                if (hasRune(player, RuneType.SNATCHING) && proj != null) {
                    TemporalInteractionEvents.snatchProjectile(proj, player);
                    player.displayClientMessage(Component.literal("[Rune of Snatching] Captured!").withStyle(ChatFormatting.GOLD), true);
                    return true;
                }

                // 6. Phasing Rune Check (Emergency Evasion - triggers when Deflection is off or couldn't parry)
                if (hasRune(player, RuneType.PHASING)) {
                    long now = player.level().getGameTime();
                    long intangibleUntil = INTANGIBILITY_UNTIL.getOrDefault(player.getUUID(), 0L);
                    long nextReady = PHASE_COOLDOWNS.getOrDefault(player.getUUID(), 0L);

                    if (now < intangibleUntil) {
                        if (proj != null) {
                            proj.discard();
                        }
                        return true;
                    }

                    if (now >= nextReady) {
                        if (proj != null) {
                            proj.discard();
                        }
                        triggerPhasingEvasion(proj, player);
                        return true;
                    }
                    // If on cooldown: damage is NOT canceled, normal damage applies!
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * Resolves the active socketed RuneType protecting this player.
     * Evaluates off-hand, main-hand, equipped accessory watches, then inventory watches.
     */
    @Nullable
    public static RuneType getSocketedRuneType(@Nullable Player player) {
        if (player == null || !player.isAlive()) return null;

        // 1. Off-hand Watch or Rune check
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof AbstractWatchItem watch && watch.getTier() != com.timestop.item.WatchTier.CREATIVE) {
            RuneType rune = AbstractWatchItem.getSocketedRuneType(offhand);
            if (rune != null && rune != RuneType.BLANK && rune != RuneType.VECTOR) {
                return rune;
            }
        }
        if (offhand.getItem() instanceof TemporalRuneItem runeItem) {
            if (runeItem.getType() != RuneType.BLANK && runeItem.getType() != RuneType.VECTOR) {
                return runeItem.getType();
            }
        }

        // 2. Main-hand Watch or Rune check
        ItemStack mainhand = player.getMainHandItem();
        if (mainhand.getItem() instanceof AbstractWatchItem watch && watch.getTier() != com.timestop.item.WatchTier.CREATIVE) {
            RuneType rune = AbstractWatchItem.getSocketedRuneType(mainhand);
            if (rune != null && rune != RuneType.BLANK && rune != RuneType.VECTOR) {
                return rune;
            }
        }
        if (mainhand.getItem() instanceof TemporalRuneItem runeItem) {
            if (runeItem.getType() != RuneType.BLANK && runeItem.getType() != RuneType.VECTOR) {
                return runeItem.getType();
            }
        }

        for (ItemStack stack : com.timestop.platform.Services.PLATFORM.getEquippedWatches(player)) {
            if (stack.getItem() instanceof AbstractWatchItem watch && watch.getTier() != com.timestop.item.WatchTier.CREATIVE) {
                RuneType rune = AbstractWatchItem.getSocketedRuneType(stack);
                if (rune != null && rune != RuneType.BLANK && rune != RuneType.VECTOR) return rune;
            }
        }

        // 3. Check inventory for socketed watch
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof AbstractWatchItem watch && watch.getTier() != com.timestop.item.WatchTier.CREATIVE) {
                RuneType rune = AbstractWatchItem.getSocketedRuneType(stack);
                if (rune != null && rune != RuneType.BLANK && rune != RuneType.VECTOR) {
                    return rune;
                }
            }
        }

        return null;
    }

    public static boolean hasRune(@Nullable Player player, RuneType type) {
        if (player == null || type == null || !player.isAlive()) return false;
        // Players who turned projectile catching off never get the catching runes' behavior.
        if ((type == RuneType.SNATCHING || type == RuneType.ORBITAL)
                && com.timestop.core.CatchingPreference.isDisabled(player)) return false;

        // 1. Creative Watch Rune Matrix check (offhand, mainhand, inventory)
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof AbstractWatchItem watch && watch.getTier() == com.timestop.item.WatchTier.CREATIVE) {
            if (AbstractWatchItem.isMatrixRuneActive(offhand, type)) return true;
        }
        ItemStack mainhand = player.getMainHandItem();
        if (mainhand.getItem() instanceof AbstractWatchItem watch && watch.getTier() == com.timestop.item.WatchTier.CREATIVE) {
            if (AbstractWatchItem.isMatrixRuneActive(mainhand, type)) return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof AbstractWatchItem watch && watch.getTier() == com.timestop.item.WatchTier.CREATIVE) {
                if (AbstractWatchItem.isMatrixRuneActive(stack, type)) return true;
            }
        }

        for (ItemStack stack : com.timestop.platform.Services.PLATFORM.getEquippedWatches(player)) {
            if (stack.getItem() instanceof AbstractWatchItem watch && watch.getTier() == com.timestop.item.WatchTier.CREATIVE
                    && AbstractWatchItem.isMatrixRuneActive(stack, type)) return true;
        }

        // 2. Standard single socketed rune / held rune
        return getSocketedRuneType(player) == type;
    }

    public static ItemStack getSocketedRuneStack(@Nullable Player player) {
        if (player == null || !player.isAlive()) return ItemStack.EMPTY;

        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof AbstractWatchItem) {
            ItemStack rune = AbstractWatchItem.getSocketedRune(offhand);
            if (isActiveRune(rune)) return rune;
        }
        if (isActiveRune(offhand)) return offhand;

        ItemStack mainhand = player.getMainHandItem();
        if (mainhand.getItem() instanceof AbstractWatchItem) {
            ItemStack rune = AbstractWatchItem.getSocketedRune(mainhand);
            if (isActiveRune(rune)) return rune;
        }
        if (isActiveRune(mainhand)) return mainhand;

        for (ItemStack stack : com.timestop.platform.Services.PLATFORM.getEquippedWatches(player)) {
            if (stack.getItem() instanceof AbstractWatchItem watch && watch.getTier() != com.timestop.item.WatchTier.CREATIVE) {
                ItemStack rune = AbstractWatchItem.getSocketedRune(stack);
                if (isActiveRune(rune)) return rune;
            }
        }

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof AbstractWatchItem) {
                ItemStack rune = AbstractWatchItem.getSocketedRune(stack);
                if (isActiveRune(rune)) return rune;
            }
        }

        return ItemStack.EMPTY;
    }

    public static ChainTargetFilter getActiveChainFilter(@Nullable Player player) {
        ItemStack runeStack = getSocketedRuneStack(player);
        if (!runeStack.isEmpty()) {
            return TemporalRuneItem.getTargetFilter(runeStack);
        }
        return ChainTargetFilter.HOSTILE;
    }

    private static boolean isActiveRune(ItemStack stack) {
        return stack.getItem() instanceof TemporalRuneItem rune && rune.getType() != RuneType.BLANK && rune.getType() != RuneType.VECTOR;
    }

    /**
     * Evaluates and executes rune automated defense against an incoming projectile.
     */
    public static void evaluateRuneDefense(Projectile projectile, Player player) {
        if (player == null || !player.isAlive() || player.isSpectator()) return;
        if (!ProjectileCombatHelper.isActiveInFlight(projectile)) return;
        if (projectile.getOwner() == player) return;

        long now = player.level().getGameTime();

        // 1. If player is currently intangible after a phase shift, any projectile in range vanishes harmlessly!
        if (hasRune(player, RuneType.PHASING) && now < INTANGIBILITY_UNTIL.getOrDefault(player.getUUID(), 0L)) {
            if (projectile.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL, projectile.getX(), projectile.getY(), projectile.getZ(), 8, 0.2, 0.2, 0.2, 0.1);
            }
            projectile.discard();
            return;
        }

        // 1. Kinetic Palm Guard Check (Manual Guard)
        if (player instanceof ServerPlayer serverPlayer && KineticPalmManager.isGuarding(player) && hasRune(player, RuneType.KINETIC_BARRIER)) {
            KineticPalmManager.captureOnImpact(serverPlayer, projectile);
            return;
        }

        // 3D distance to player torso / center of mass
        double targetY = player.getY() + player.getEyeHeight() * 0.5;
        double dx = projectile.getX() - player.getX();
        double dy = projectile.getY() - targetY;
        double dz = projectile.getZ() - player.getZ();
        double distSqr = dx * dx + dy * dy + dz * dz;

        // 2. Snatching (Priority when sneaking/crouching within 3.5 blocks)
        if ((player.isShiftKeyDown() || player.isCrouching()) && hasRune(player, RuneType.SNATCHING) && distSqr <= 12.25) {
            TemporalInteractionEvents.snatchProjectile(projectile, player);
            player.displayClientMessage(Component.literal("[Rune of Snatching] Captured!").withStyle(ChatFormatting.GOLD), true);
            return;
        }

        // 3. Deflection (Auto-parry fireballs, arrows, etc. within 3.5 blocks)
        if (hasRune(player, RuneType.DEFLECTION) && distSqr <= 12.25) { // 3.5^2
            if (!((player.isShiftKeyDown() || player.isCrouching()) && hasRune(player, RuneType.SNATCHING))) {
                if (!com.timestop.platform.EntityDataHelper.getPersistentData(projectile).getBoolean("AutoParried")) {
                    com.timestop.platform.EntityDataHelper.getPersistentData(projectile).putBoolean("AutoParried", true);
                    TimeStopManager.deflectDynamicProjectile(projectile, player);
                    player.displayClientMessage(Component.literal("[Rune of Redirection] Parried!").withStyle(ChatFormatting.AQUA), true);
                    return;
                }
            }
        }

        // 4. Orbital Rune Check (Capture into stasis orbit within 3.8 blocks)
        if (hasRune(player, RuneType.ORBITAL) && distSqr <= 14.44 && projectile.level() instanceof ServerLevel sl) {
            if (OrbitalProjectileManager.canAutoCapture(player, projectile)) {
                OrbitalProjectileManager.captureProjectile(player, projectile, sl);
                return;
            }
        }

        // 5. Snatching (Normal when not sneaking, within 3.0 blocks)
        if (hasRune(player, RuneType.SNATCHING) && distSqr <= 9.0) {
            TemporalInteractionEvents.snatchProjectile(projectile, player);
            player.displayClientMessage(Component.literal("[Rune of Snatching] Captured!").withStyle(ChatFormatting.GOLD), true);
            return;
        }

        // 6. Phasing (Emergency Evasion within 2.5 blocks if not parried)
        if (hasRune(player, RuneType.PHASING) && distSqr <= 6.25) { // 2.5^2
            triggerPhasingEvasion(projectile, player);
        }
    }

    public static void clearPlayerCooldowns(UUID uuid) {
        PHASE_COOLDOWNS.remove(uuid);
        INTANGIBILITY_UNTIL.remove(uuid);
    }

    public static void clearAllCooldowns() {
        PHASE_COOLDOWNS.clear();
        INTANGIBILITY_UNTIL.clear();
    }

    /**
     * Teleports the player 4-7 blocks safely away, dispels incoming projectiles, and grants intangibility.
     */
    public static void triggerPhasingEvasion(@Nullable Projectile projectile, Player player) {
        Level level = player.level();
        long now = level.getGameTime();
        long nextReady = PHASE_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
        if (now < nextReady) return; // Prevent teleport spam within 15 ticks

        PHASE_COOLDOWNS.put(player.getUUID(), now + 15L);
        INTANGIBILITY_UNTIL.put(player.getUUID(), now + 12L); // 12-tick grace window against tight volleys

        // Dispel all hostile in-flight projectiles within 6 blocks of origin
        List<Projectile> volley = level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(6.0),
                p -> p.isAlive() && p.getOwner() != player && !p.onGround());
        for (Projectile p : volley) {
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY(), p.getZ(), 8, 0.2, 0.2, 0.2, 0.1);
            }
            p.discard();
        }

        Vec3 evadeDir;
        if (projectile != null && projectile.getDeltaMovement().lengthSqr() > 1e-4) {
            Vec3 pVel = projectile.getDeltaMovement();
            Vec3 horiz = new Vec3(-pVel.z, 0, pVel.x).normalize();
            evadeDir = (now % 2 == 0) ? horiz : horiz.reverse();
        } else {
            evadeDir = player.getLookAngle().reverse().multiply(1, 0, 1).normalize();
        }

        double distance = 4.5 + (level.random.nextDouble() * 2.0);
        Vec3 dest = player.position().add(evadeDir.scale(distance));

        BlockPos destPos = findSafeLandingPos(level, BlockPos.containing(dest.x, player.getY(), dest.z));
        if (destPos != null) {
            double origX = player.getX();
            double origY = player.getY();
            double origZ = player.getZ();

            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.teleportTo(destPos.getX() + 0.5, destPos.getY(), destPos.getZ() + 0.5);
            } else {
                player.setPos(destPos.getX() + 0.5, destPos.getY(), destPos.getZ() + 0.5);
            }

            // Audio & Visual Ender Juice at origin and destination
            level.playSound(null, origX, origY, origZ, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2F, 1.2F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2F, 1.2F);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL, origX, origY + 1.0, origZ, 25, 0.4, 0.5, 0.4, 0.5);
                serverLevel.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.4, 0.5, 0.4, 0.5);
            }

            player.displayClientMessage(Component.literal("[Rune of Phasing] Evaded strike!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    @Nullable
    private static BlockPos findSafeLandingPos(Level level, BlockPos origin) {
        if (isSafeSpot(level, origin)) return origin;
        for (int dy = 1; dy <= 2; dy++) {
            for (int sign : new int[]{1, -1}) {
                BlockPos check = origin.above(dy * sign);
                if (isSafeSpot(level, check)) {
                    return check;
                }
            }
        }
        return null;
    }

    private static boolean isSafeSpot(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());

        boolean standable = !below.isAir() && (below.isSolidRender(level, pos.below()) || !below.getCollisionShape(level, pos.below()).isEmpty());

        return standable
                && feet.getCollisionShape(level, pos).isEmpty()
                && head.getCollisionShape(level, pos.above()).isEmpty()
                && !feet.liquid()
                && !head.liquid();
    }
}
