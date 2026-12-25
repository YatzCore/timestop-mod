package com.timestop.client.gui;

import com.timestop.config.TimeStopConfig;
import com.timestop.core.ClientTimeStopManager;
import com.timestop.core.TimeStopManager;
import com.timestop.item.WatchTier;
import com.timestop.network.ModMessages;
import com.timestop.network.ToggleProjectileFlowPacket;
import com.timestop.network.UpdateSpeedConfigPacket;
import com.timestop.network.UpdateWatchConfigPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.Locale;

public class TimeStopSettingsScreen extends Screen {

    private static final int MODAL_WIDTH = 320;
    private static final int MODAL_HEIGHT = 294;
    private static final int VISUALS_START_Y = 44;
    private static final int VISUALS_ROW_H = 16;

    @Nullable
    private final Screen parentScreen;
    @Nullable
    private final InteractionHand hand;

    // Tab state: 0 = Visuals & FX, 1 = Speeds, 2 = Watch Tiers
    private int activeTab = 0;

    private boolean draggingOpacity = false;
    private int draggingSpeedIndex = -1;
    private int focusedSpeedIndex = -1;
    private String inputBuffer = "";

    private int selectedTierIndex = 0;
    private int draggingWatchIndex = -1;
    private int focusedWatchIndex = -1;
    private String watchInputBuffer = "";

    @Nullable
    private Component activeTooltip = null;

    private static final String[] TAB_LABELS = { "Visuals & FX", "Speeds", "Watch Tiers" };
    private static final String[] TIER_PILLS = { "Copper", "Gold", "Diamond", "Netherite", "Creative" };

    private static final String[] SPEED_LABELS = {
            "Fast / Self Speed", "Slow / Combat", "Matrix Dilation", "Superhot Idle", "Decel Speed"
    };
    private static final String[] SPEED_SUBS = {
            "1.1x - 50.0x (def 5.0x)",
            "0.01x - 0.99x (def 0.25x)",
            "0.01x - 0.99x (def 0.25x)",
            "0.005x - 0.80x (def 0.05x)",
            "0.001x - 0.95x (def 0.10x)"
    };
    private static final double[] SPEED_MINS = { 1.1, 0.01, 0.01, 0.005, 0.001 };
    private static final double[] SPEED_MAXS = { 50.0, 0.99, 0.99, 0.80, 0.95 };
    private static final double[] SPEED_DEFS = { 5.0, 0.25, 0.25, 0.05, 0.10 };

    private static final String[] WATCH_LABELS = { "Duration (s)", "Radius (m)", "Cooldown (s)" };
    private static final String[] WATCH_SUBS = {
            "0 = Unlimited",
            "1 - 512 blocks",
            "0 = No cooldown"
    };
    private static final double[] WATCH_MINS = { 0.0, 1.0, 0.0 };
    private static final double[] WATCH_MAXS = { 3600.0, 512.0, 3600.0 };

    public TimeStopSettingsScreen(@Nullable Screen parentScreen, @Nullable InteractionHand hand) {
        super(Component.literal("Temporal Engine Settings"));
        this.parentScreen = parentScreen;
        this.hand = hand;
    }

    public TimeStopSettingsScreen() {
        this(null, null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void onSpeedConfigSynced() {
        // Automatically reflected by TimeStopConfig.COMMON reads
    }

    public void onWatchConfigSynced() {
        // Automatically reflected by TimeStopConfig.COMMON and WatchTier reads
    }

    private boolean canEditSpeeds() {
        if (this.minecraft == null || this.minecraft.player == null) return false;
        if (this.minecraft.isSingleplayer()) return true;
        return this.minecraft.player.hasPermissions(2);
    }

    private WatchTier getSelectedTier() {
        WatchTier[] tiers = WatchTier.values();
        return tiers[Math.max(0, Math.min(tiers.length - 1, this.selectedTierIndex))];
    }

    private double getSpeedValue(int index) {
        return switch (index) {
            case 0 -> TimeStopConfig.COMMON.fastForwardRate.get();
            case 1 -> TimeStopConfig.COMMON.slowMotionRate.get();
            case 2 -> TimeStopConfig.COMMON.matrixRate.get();
            case 3 -> TimeStopConfig.COMMON.superhotIdleRate.get();
            case 4 -> TimeStopConfig.COMMON.decelerationDrag.get();
            default -> 1.0;
        };
    }

    private void setSpeedValue(int index, double val) {
        switch (index) {
            case 0 -> TimeStopConfig.COMMON.fastForwardRate.set(TimeStopConfig.clampFastForward(val));
            case 1 -> TimeStopConfig.COMMON.slowMotionRate.set(TimeStopConfig.clampSlowMotion(val));
            case 2 -> TimeStopConfig.COMMON.matrixRate.set(TimeStopConfig.clampMatrix(val));
            case 3 -> TimeStopConfig.COMMON.superhotIdleRate.set(TimeStopConfig.clampSuperhotIdle(val));
            case 4 -> TimeStopConfig.COMMON.decelerationDrag.set(TimeStopConfig.clampDecelerationDrag(val));
        }
    }

    private void resetSpeedValue(int index) {
        setSpeedValue(index, SPEED_DEFS[index]);
    }

    private String formatSpeed(int index, double val) {
        if (index == 0 || index == 1 || index == 2) return String.format(Locale.ROOT, "%.2fx", val);
        return String.format(Locale.ROOT, "%.3fx", val);
    }

    private String formatSpeedRaw(int index, double val) {
        if (index == 0 || index == 1 || index == 2) return String.format(Locale.ROOT, "%.2f", val);
        return String.format(Locale.ROOT, "%.3f", val);
    }

    private double getWatchValue(WatchTier tier, int index) {
        return switch (index) {
            case 0 -> TimeStopConfig.getTierDuration(tier);
            case 1 -> TimeStopConfig.getTierRadius(tier);
            case 2 -> TimeStopConfig.getTierCooldown(tier);
            default -> 0.0;
        };
    }

    private void setWatchValue(WatchTier tier, int index, double val) {
        switch (index) {
            case 0 -> TimeStopConfig.setTierDuration(tier, (int) Math.round(val));
            case 1 -> TimeStopConfig.setTierRadius(tier, Math.round(val * 2.0) / 2.0);
            case 2 -> TimeStopConfig.setTierCooldown(tier, (int) Math.round(val));
        }
    }

    private double getWatchDefault(WatchTier tier, int index) {
        return switch (index) {
            case 0 -> switch (tier) {
                case COPPER -> TimeStopConfig.COMMON.copperDuration.getDefault();
                case GILDED -> TimeStopConfig.COMMON.gildedDuration.getDefault();
                case DIAMOND -> TimeStopConfig.COMMON.diamondDuration.getDefault();
                case NETHERITE -> TimeStopConfig.COMMON.netheriteDuration.getDefault();
                case CREATIVE -> TimeStopConfig.COMMON.creativeDuration.getDefault();
            };
            case 1 -> switch (tier) {
                case COPPER -> TimeStopConfig.COMMON.copperRadius.getDefault();
                case GILDED -> TimeStopConfig.COMMON.gildedRadius.getDefault();
                case DIAMOND -> TimeStopConfig.COMMON.diamondRadius.getDefault();
                case NETHERITE -> TimeStopConfig.COMMON.netheriteRadius.getDefault();
                case CREATIVE -> TimeStopConfig.COMMON.creativeRadius.getDefault();
            };
            default -> switch (tier) {
                case COPPER -> TimeStopConfig.COMMON.copperCooldown.getDefault();
                case GILDED -> TimeStopConfig.COMMON.gildedCooldown.getDefault();
                case DIAMOND -> TimeStopConfig.COMMON.diamondCooldown.getDefault();
                case NETHERITE -> TimeStopConfig.COMMON.netheriteCooldown.getDefault();
                case CREATIVE -> TimeStopConfig.COMMON.creativeCooldown.getDefault();
            };
        };
    }

    private String formatWatchDisplay(int index, double val) {
        if (index == 0) return ((int) Math.round(val) == 0) ? "∞" : ((int) Math.round(val) + "s");
        if (index == 1) {
            return (val == Math.rint(val)) ? ((int) val + "m") : String.format(Locale.ROOT, "%.1fm", val);
        }
        return (int) Math.round(val) + "s";
    }

    private String formatWatchRaw(int index, double val) {
        if (index == 1 && val != Math.rint(val)) return String.format(Locale.ROOT, "%.1f", val);
        return String.valueOf((int) Math.round(val));
    }

    private void commitSpeedInput() {
        if (this.focusedSpeedIndex >= 0) {
            int idx = this.focusedSpeedIndex;
            try {
                double parsed = Double.parseDouble(this.inputBuffer.trim());
                setSpeedValue(idx, parsed);
                TimeStopConfig.save();
                sendCurrentSpeedsToServer();
            } catch (NumberFormatException ignored) {}
            this.focusedSpeedIndex = -1;
            this.inputBuffer = "";
        }
    }

    private void cancelSpeedInput() {
        this.focusedSpeedIndex = -1;
        this.inputBuffer = "";
    }

    private void commitWatchInput() {
        if (this.focusedWatchIndex >= 0) {
            int idx = this.focusedWatchIndex;
            WatchTier tier = getSelectedTier();
            try {
                double parsed = Double.parseDouble(this.watchInputBuffer.trim());
                setWatchValue(tier, idx, parsed);
                TimeStopConfig.save();
                sendCurrentWatchConfigToServer(WatchTier.isUnlockAllModesActive());
            } catch (NumberFormatException ignored) {}
            this.focusedWatchIndex = -1;
            this.watchInputBuffer = "";
        }
    }

    private void cancelWatchInput() {
        this.focusedWatchIndex = -1;
        this.watchInputBuffer = "";
    }

    private void sendCurrentSpeedsToServer() {
        ModMessages.sendToServer(new UpdateSpeedConfigPacket(
                TimeStopConfig.COMMON.fastForwardRate.get(),
                TimeStopConfig.COMMON.slowMotionRate.get(),
                TimeStopConfig.COMMON.matrixRate.get(),
                TimeStopConfig.COMMON.superhotIdleRate.get(),
                TimeStopConfig.COMMON.decelerationDrag.get()
        ));
    }

    private void sendCurrentWatchConfigToServer(boolean unlockAllModes) {
        WatchTier[] tiers = WatchTier.values();
        int[] d = new int[tiers.length];
        double[] r = new double[tiers.length];
        int[] c = new int[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            d[i] = TimeStopConfig.getTierDuration(tiers[i]);
            r[i] = TimeStopConfig.getTierRadius(tiers[i]);
            c[i] = TimeStopConfig.getTierCooldown(tiers[i]);
        }
        ModMessages.sendToServer(new UpdateWatchConfigPacket(d, r, c, unlockAllModes));
    }

    private static int tabX(int modalX, int tabIndex) {
        return modalX + 16 + tabIndex * 97;
    }

    private static int tabWidth(int tabIndex) {
        return tabIndex == 2 ? 94 : 93;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.activeTooltip = null;

        int modalX = (this.width - MODAL_WIDTH) / 2;
        int modalY = (this.height - MODAL_HEIGHT) / 2;

        // Background dark-glass panel
        guiGraphics.fill(modalX, modalY, modalX + MODAL_WIDTH, modalY + MODAL_HEIGHT, 0xEE0B0F19);
        guiGraphics.renderOutline(modalX, modalY, MODAL_WIDTH, MODAL_HEIGHT, 0xFF38BDF8);

        // Header Title
        guiGraphics.drawString(this.font, "TEMPORAL ENGINE CONFIGURATION", modalX + 16, modalY + 9, 0xFF38BDF8, false);

        // Tab Selector Buttons (3 Tabs)
        int tabH = 15;
        int tabY = modalY + 22;
        for (int i = 0; i < TAB_LABELS.length; i++) {
            int tx = tabX(modalX, i);
            int tw = tabWidth(i);
            boolean hover = isInside(mouseX, mouseY, tx, tabY, tw, tabH);
            int bg = (activeTab == i) ? 0xFF0284C7 : (hover ? 0xFF1E293B : 0xFF0F172A);
            int border = (activeTab == i) ? 0xFF38BDF8 : 0xFF334155;
            int text = (activeTab == i) ? 0xFFFFFFFF : (hover ? 0xFFE2E8F0 : 0xFF94A3B8);
            guiGraphics.fill(tx, tabY, tx + tw, tabY + tabH, bg);
            guiGraphics.renderOutline(tx, tabY, tw, tabH, border);
            int labelX = tx + (tw - this.font.width(TAB_LABELS[i])) / 2;
            guiGraphics.drawString(this.font, TAB_LABELS[i], labelX, tabY + 4, text, false);
        }

        // Horizontal divider under tabs
        guiGraphics.fill(modalX + 12, modalY + 40, modalX + MODAL_WIDTH - 12, modalY + 41, 0x33FFFFFF);

        if (activeTab == 0) {
            renderVisualsTab(guiGraphics, modalX, modalY, MODAL_WIDTH, MODAL_HEIGHT, mouseX, mouseY);
        } else if (activeTab == 1) {
            renderSpeedsTab(guiGraphics, modalX, modalY, MODAL_WIDTH, MODAL_HEIGHT, mouseX, mouseY);
        } else {
            renderWatchTiersTab(guiGraphics, modalX, modalY, MODAL_WIDTH, MODAL_HEIGHT, mouseX, mouseY);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (this.activeTooltip != null) {
            guiGraphics.renderTooltip(this.font, this.activeTooltip, mouseX, mouseY);
        }
    }

    private void renderVisualsTab(GuiGraphics guiGraphics, int modalX, int modalY, int modalWidth, int modalHeight, int mouseX, int mouseY) {
        int startY = modalY + VISUALS_START_Y;
        int rowH = VISUALS_ROW_H;

        renderToggleRow(guiGraphics, modalX, startY, modalWidth, "Render Temporal Spheres",
                TimeStopConfig.CLIENT.enableBubbleRender.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH, modalWidth, "Sci-Fi Energy Grid",
                TimeStopConfig.CLIENT.enableBubbleGrid.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH * 2, modalWidth, "3D Volume Specular Sheen",
                TimeStopConfig.CLIENT.enableSpecularSheen.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH * 3, modalWidth, "Orbit Equator Rings",
                TimeStopConfig.CLIENT.enableEquatorRing.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH * 4, modalWidth, "Post-Processing Shaders",
                TimeStopConfig.CLIENT.enableShaders.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH * 5, modalWidth, "Temporal Sound FX",
                TimeStopConfig.CLIENT.enableSounds.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH * 6, modalWidth, "Floating Timer HUD",
                TimeStopConfig.CLIENT.enableTimerHud.get(), mouseX, mouseY);
        renderToggleRow(guiGraphics, modalX, startY + rowH * 7, modalWidth, "Projectiles Flow in Stasis",
                ClientTimeStopManager.getProjectileMode() == TimeStopManager.ProjectileStasisMode.FLOWING, mouseX, mouseY);
        renderCycleRow(guiGraphics, modalX, startY + rowH * 8, modalWidth, "Superhot Mob Tint",
                TimeStopConfig.CLIENT.superhotMobTarget.get(), mouseX, mouseY);

        int sliderY = startY + rowH * 9 + 1;
        renderOpacitySlider(guiGraphics, modalX, sliderY, modalWidth, mouseX, mouseY);

        renderToggleRow(guiGraphics, modalX, startY + rowH * 10, modalWidth, "Swim in stopped time",
                !TimeStopConfig.COMMON.enableWaterWalkingInStasis.get(), mouseX, mouseY);
        if (isInside(mouseX, mouseY, modalX + 16, startY + rowH * 10, modalWidth - 32, 14)) {
            this.activeTooltip = Component.literal(canEditSpeeds()
                    ? "ON: swim through stopped liquids. OFF: walk on their surface. Server-wide setting."
                    : "Controlled by the server operator: swimming versus walking on stopped liquids.");
        }

        renderToggleRow(guiGraphics, modalX, startY + rowH * 11, modalWidth, "Casual acceleration",
                TimeStopConfig.CLIENT.casualAcceleration.get(), mouseX, mouseY);
        if (isInside(mouseX, mouseY, modalX + 16, startY + rowH * 11, modalWidth - 32, 14)) {
            this.activeTooltip = Component.literal("ON: while Self Acceleration or your Fast Forward speeds you up, harmful things "
                    + "(drowning, burning, freezing, harmful effects, starvation, hit immunity) keep normal speed. Helpful things still speed up. Your own setting.");
        }

        renderToggleRow(guiGraphics, modalX, startY + rowH * 12, modalWidth, "Catch projectiles",
                !TimeStopConfig.CLIENT.disableProjectileCatching.get(), mouseX, mouseY);
        if (isInside(mouseX, mouseY, modalX + 16, startY + rowH * 12, modalWidth - 32, 14)) {
            this.activeTooltip = Component.literal("ON: right-click snatching, the Rune of Snatching and the Orbital rune catch projectiles. "
                    + "OFF: you never catch projectiles. Your own setting; also /timestop catching on|off.");
        }

        renderToggleRow(guiGraphics, modalX, startY + rowH * 13, modalWidth, "Rewind status messages",
                TimeStopConfig.CLIENT.enableRewindMessages.get(), mouseX, mouseY);
        if (isInside(mouseX, mouseY, modalX + 16, startY + rowH * 13, modalWidth - 32, 14)) {
            this.activeTooltip = Component.literal("ON: show rewind start, progress, and completion messages to you. "
                    + "OFF: silence them on your screen (errors still appear).");
        }

        // Bottom Done / Back Button
        int btnW = 100;
        int btnH = 18;
        int btnX = modalX + (modalWidth - btnW) / 2;
        int btnY = modalY + modalHeight - 23;

        boolean isBtnHovered = isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
        int btnBg = isBtnHovered ? 0xFF0284C7 : 0xFF0369A1;
        guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
        guiGraphics.renderOutline(btnX, btnY, btnW, btnH, 0xFF38BDF8);

        String btnText = this.parentScreen != null ? "BACK" : "DONE";
        int textX = btnX + (btnW - this.font.width(btnText)) / 2;
        guiGraphics.drawString(this.font, btnText, textX, btnY + 5, 0xFFFFFFFF, false);
    }

    private void renderSpeedsTab(GuiGraphics guiGraphics, int modalX, int modalY, int modalWidth, int modalHeight, int mouseX, int mouseY) {
        int startY = modalY + 50;
        int rowH = 34;
        boolean canEdit = canEditSpeeds();

        for (int i = 0; i < 5; i++) {
            int rowY = startY + i * rowH;

            guiGraphics.drawString(this.font, SPEED_LABELS[i], modalX + 16, rowY + 2, 0xFFE2E8F0, false);
            guiGraphics.drawString(this.font, SPEED_SUBS[i], modalX + 16, rowY + 13, 0xFF64748B, false);

            int trackW = 80;
            int trackH = 10;
            int trackX = modalX + 140;
            int trackY = rowY + 5;

            guiGraphics.fill(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF1E293B);
            guiGraphics.renderOutline(trackX, trackY, trackW, trackH, 0xFF475569);

            double frac = (getSpeedValue(i) - SPEED_MINS[i]) / (SPEED_MAXS[i] - SPEED_MINS[i]);
            int fillW = (int) Math.round(trackW * Math.max(0.0, Math.min(1.0, frac)));
            int barColor = canEdit ? (i == 0 ? 0xFFF59E0B : 0xFF38BDF8) : 0xFF64748B;
            guiGraphics.fill(trackX, trackY, trackX + fillW, trackY + trackH, barColor);

            int handleX = trackX + fillW - 2;
            guiGraphics.fill(handleX, trackY - 2, handleX + 4, trackY + trackH + 2, canEdit ? 0xFFFFFFFF : 0xFF94A3B8);

            if (isInside(mouseX, mouseY, trackX - 2, trackY - 2, trackW + 4, trackH + 4) && !canEdit) {
                this.activeTooltip = Component.literal("Requires Server Operator (Level 2) permissions");
            }

            int boxW = 46;
            int boxH = 16;
            int boxX = modalX + 228;
            int boxY = rowY + 2;

            boolean isFocused = (this.focusedSpeedIndex == i);
            boolean isBoxHovered = isInside(mouseX, mouseY, boxX, boxY, boxW, boxH);
            int boxBg = isFocused ? 0xFF0F172A : (isBoxHovered && canEdit ? 0xFF1E293B : 0xFF0B132B);
            int boxBorder = isFocused ? 0xFFFACC15 : (isBoxHovered && canEdit ? 0xFF38BDF8 : 0xFF475569);
            guiGraphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, boxBg);
            guiGraphics.renderOutline(boxX, boxY, boxW, boxH, boxBorder);

            String dispStr = isFocused
                    ? (this.inputBuffer + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : ""))
                    : formatSpeed(i, getSpeedValue(i));
            int textColor = isFocused ? 0xFFFACC15 : (canEdit ? 0xFFFFFFFF : 0xFF94A3B8);
            guiGraphics.drawString(this.font, dispStr, boxX + (boxW - this.font.width(dispStr)) / 2, boxY + 4, textColor, false);

            if (isBoxHovered) {
                this.activeTooltip = Component.literal(canEdit
                        ? "Click to type exact multiplier"
                        : "Requires Server Operator (Level 2) permissions");
            }

            int btnW = 16;
            int btnH = 16;
            int btnX = modalX + 282;
            int btnY = rowY + 2;

            boolean isResetHovered = isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
            guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, isResetHovered && canEdit ? 0xFF0284C7 : 0xFF1E293B);
            guiGraphics.renderOutline(btnX, btnY, btnW, btnH, isResetHovered && canEdit ? 0xFF38BDF8 : 0xFF475569);
            guiGraphics.drawString(this.font, "R", btnX + 5, btnY + 4, canEdit ? 0xFFFFFFFF : 0xFF64748B, false);

            if (isResetHovered) {
                this.activeTooltip = Component.literal(canEdit
                        ? "Reset to default (" + SPEED_DEFS[i] + "x)"
                        : "Requires Server Operator (Level 2) permissions");
            }
        }

        if (canEdit) {
            guiGraphics.drawString(this.font, "Tip: Drag sliders or click boxes to type exact digits", modalX + 16, modalY + 228, 0xFF64748B, false);
        } else {
            guiGraphics.drawString(this.font, "Notice: Read-only mode (Server Operator level 2 required)", modalX + 16, modalY + 228, 0xFFEF4444, false);
        }

        renderTwoButtonFooter(guiGraphics, modalX, modalY, modalWidth, modalHeight, mouseX, mouseY,
                "RESET ALL", "Reset all 5 multipliers to default calibration", canEdit);
    }

    private void renderWatchTiersTab(GuiGraphics guiGraphics, int modalX, int modalY, int modalWidth, int modalHeight, int mouseX, int mouseY) {
        boolean canEdit = canEditSpeeds();
        WatchTier tier = getSelectedTier();

        // Tier selector pills
        int pillY = modalY + 52;
        int pillH = 18;
        int pillW = 55;
        int pillGap = 3;
        for (int i = 0; i < TIER_PILLS.length; i++) {
            int px = modalX + 16 + i * (pillW + pillGap);
            boolean selected = (i == this.selectedTierIndex);
            boolean hover = isInside(mouseX, mouseY, px, pillY, pillW, pillH);
            int bg = selected ? 0xFF0C4A6E : (hover ? 0xFF1E293B : 0xFF0F172A);
            int border = selected ? 0xFF38BDF8 : (hover ? 0xFF64748B : 0xFF334155);
            guiGraphics.fill(px, pillY, px + pillW, pillY + pillH, bg);
            guiGraphics.renderOutline(px, pillY, pillW, pillH, border);
            int textColor = selected ? 0xFFFFFFFF : 0xFF94A3B8;
            String label = TIER_PILLS[i];
            guiGraphics.drawString(this.font, label, px + (pillW - this.font.width(label)) / 2, pillY + 5, textColor, false);
        }

        guiGraphics.fill(modalX + 16, modalY + 75, modalX + modalWidth - 16, modalY + 76, 0x22FFFFFF);

        // 3 tier property rows: Duration, Radius, Cooldown
        int startY = modalY + 84;
        int rowH = 38;
        for (int i = 0; i < 3; i++) {
            int rowY = startY + i * rowH;
            double value = getWatchValue(tier, i);
            double min = WATCH_MINS[i];
            double max = WATCH_MAXS[i];

            guiGraphics.drawString(this.font, WATCH_LABELS[i], modalX + 16, rowY + 2, 0xFFE2E8F0, false);
            guiGraphics.drawString(this.font, WATCH_SUBS[i], modalX + 16, rowY + 13, 0xFF64748B, false);

            int trackW = 80;
            int trackH = 10;
            int trackX = modalX + 140;
            int trackY = rowY + 5;

            guiGraphics.fill(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF1E293B);
            guiGraphics.renderOutline(trackX, trackY, trackW, trackH, 0xFF475569);

            double frac = valueToQuadFrac(value, min, max);
            int fillW = (int) Math.round(trackW * Math.max(0.0, Math.min(1.0, frac)));
            int barColor = canEdit ? 0xFF38BDF8 : 0xFF64748B;
            guiGraphics.fill(trackX, trackY, trackX + fillW, trackY + trackH, barColor);
            guiGraphics.fill(trackX + fillW - 2, trackY - 2, trackX + fillW + 2, trackY + trackH + 2, canEdit ? 0xFFFFFFFF : 0xFF94A3B8);

            if (isInside(mouseX, mouseY, trackX - 2, trackY - 2, trackW + 4, trackH + 4) && !canEdit) {
                this.activeTooltip = Component.literal("Requires Server Operator (Level 2) permissions");
            }

            int boxW = 46;
            int boxH = 16;
            int boxX = modalX + 228;
            int boxY = rowY + 2;

            boolean isFocused = (this.focusedWatchIndex == i);
            boolean isBoxHovered = isInside(mouseX, mouseY, boxX, boxY, boxW, boxH);
            guiGraphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, isFocused ? 0xFF0F172A : (isBoxHovered && canEdit ? 0xFF1E293B : 0xFF0B132B));
            guiGraphics.renderOutline(boxX, boxY, boxW, boxH, isFocused ? 0xFFFACC15 : (isBoxHovered && canEdit ? 0xFF38BDF8 : 0xFF475569));

            String dispStr = isFocused
                    ? (this.watchInputBuffer + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : ""))
                    : formatWatchDisplay(i, value);
            guiGraphics.drawString(this.font, dispStr, boxX + (boxW - this.font.width(dispStr)) / 2, boxY + 4,
                    isFocused ? 0xFFFACC15 : (canEdit ? 0xFFFFFFFF : 0xFF94A3B8), false);

            if (isBoxHovered) {
                this.activeTooltip = Component.literal(canEdit
                        ? "Click to type exact value"
                        : "Requires Server Operator (Level 2) permissions");
            }

            int btnW = 16;
            int btnH = 16;
            int btnX = modalX + 282;
            int btnY = rowY + 2;
            boolean isResetHovered = isInside(mouseX, mouseY, btnX, btnY, btnW, btnH);
            guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, isResetHovered && canEdit ? 0xFF0284C7 : 0xFF1E293B);
            guiGraphics.renderOutline(btnX, btnY, btnW, btnH, isResetHovered && canEdit ? 0xFF38BDF8 : 0xFF475569);
            guiGraphics.drawString(this.font, "R", btnX + 5, btnY + 4, canEdit ? 0xFFFFFFFF : 0xFF64748B, false);

            if (isResetHovered) {
                this.activeTooltip = Component.literal(canEdit
                        ? "Reset to default (" + formatWatchDisplay(i, getWatchDefault(tier, i)) + ")"
                        : "Requires Server Operator (Level 2) permissions");
            }
        }

        // Divider + Unlock All Modes toggle
        int toggleDivY = modalY + 200;
        guiGraphics.fill(modalX + 16, toggleDivY, modalX + modalWidth - 16, toggleDivY + 1, 0x22FFFFFF);

        int unlockY = modalY + 210;
        boolean unlockAll = WatchTier.isUnlockAllModesActive();
        renderToggleRow(guiGraphics, modalX, unlockY, modalWidth, "Unlock all modes on all watches", unlockAll, mouseX, mouseY);
        if (isInside(mouseX, mouseY, modalX + 16, unlockY, modalWidth - 32, 14)) {
            this.activeTooltip = Component.literal(canEdit
                    ? "ON: every watch tier can use all modes (including Time Stop on Copper/Gold). Server rewind allow-policy still applies."
                    : "Controlled by the server operator: unlock all modes on all watch tiers.");
        }

        guiGraphics.drawString(this.font, "Rewind max buffer: " + TimeStopConfig.rewindDurationSeconds() + "s (/timestop rewind buffer)",
                modalX + 16, modalY + 236, 0xFF64748B, false);

        if (canEdit) {
            guiGraphics.drawString(this.font, "Tip: Changes sync to all players on this server", modalX + 16, modalY + 252, 0xFF64748B, false);
        } else {
            guiGraphics.drawString(this.font, "Notice: Read-only mode (Server Operator level 2 required)", modalX + 16, modalY + 252, 0xFFEF4444, false);
        }

        renderTwoButtonFooter(guiGraphics, modalX, modalY, modalWidth, modalHeight, mouseX, mouseY,
                "RESET TIER", "Reset " + tier.getDisplayName() + " to default duration, radius, and cooldown", canEdit);
    }

    private void renderTwoButtonFooter(GuiGraphics guiGraphics, int modalX, int modalY, int modalWidth, int modalHeight,
                                       int mouseX, int mouseY, String resetLabel, String resetTip, boolean canEdit) {
        int rAllW = 90;
        int rAllH = 18;
        int rAllX = modalX + 16;
        int rAllY = modalY + modalHeight - 23;

        boolean hoverRAll = isInside(mouseX, mouseY, rAllX, rAllY, rAllW, rAllH);
        int rAllBg = canEdit ? (hoverRAll ? 0xFFB91C1C : 0xFF991B1B) : 0xFF334155;
        int rAllBorder = canEdit ? 0xFFF87171 : 0xFF475569;
        guiGraphics.fill(rAllX, rAllY, rAllX + rAllW, rAllY + rAllH, rAllBg);
        guiGraphics.renderOutline(rAllX, rAllY, rAllW, rAllH, rAllBorder);
        guiGraphics.drawString(this.font, resetLabel, rAllX + (rAllW - this.font.width(resetLabel)) / 2, rAllY + 5,
                canEdit ? 0xFFFFFFFF : 0xFF94A3B8, false);

        if (hoverRAll) {
            this.activeTooltip = Component.literal(canEdit ? resetTip : "Requires Server Operator (Level 2) permissions");
        }

        int doneW = 90;
        int doneH = 18;
        int doneX = modalX + modalWidth - 16 - doneW;
        int doneY = modalY + modalHeight - 23;

        boolean isDoneHovered = isInside(mouseX, mouseY, doneX, doneY, doneW, doneH);
        guiGraphics.fill(doneX, doneY, doneX + doneW, doneY + doneH, isDoneHovered ? 0xFF0284C7 : 0xFF0369A1);
        guiGraphics.renderOutline(doneX, doneY, doneW, doneH, 0xFF38BDF8);

        String btnText = this.parentScreen != null ? "BACK" : "DONE";
        guiGraphics.drawString(this.font, btnText, doneX + (doneW - this.font.width(btnText)) / 2, doneY + 5, 0xFFFFFFFF, false);
    }

    private void renderToggleRow(GuiGraphics guiGraphics, int modalX, int y, int modalWidth, String label, boolean enabled, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, label, modalX + 16, y + 4, 0xFFE2E8F0, false);

        int btnW = 60;
        int btnH = 14;
        int btnX = modalX + modalWidth - 16 - btnW;

        boolean isHovered = isInside(mouseX, mouseY, btnX, y, btnW, btnH);
        int bg = enabled ? (isHovered ? 0xFF15803D : 0xFF16A34A) : (isHovered ? 0xFF991B1B : 0xFFDC2626);
        int border = isHovered ? 0xFFFFFFFF : (enabled ? 0xFF4ADE80 : 0xFFF87171);

        guiGraphics.fill(btnX, y, btnX + btnW, y + btnH, bg);
        guiGraphics.renderOutline(btnX, y, btnW, btnH, border);

        String text = enabled ? "ON" : "OFF";
        guiGraphics.drawString(this.font, text, btnX + (btnW - this.font.width(text)) / 2, y + 3, 0xFFFFFFFF, false);
    }

    private void renderCycleRow(GuiGraphics guiGraphics, int modalX, int y, int modalWidth, String label, String value, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, label, modalX + 16, y + 4, 0xFFE2E8F0, false);

        int btnW = 60;
        int btnH = 14;
        int btnX = modalX + modalWidth - 16 - btnW;

        boolean isHovered = isInside(mouseX, mouseY, btnX, y, btnW, btnH);
        int bg;
        int border;
        if ("HOSTILE".equalsIgnoreCase(value)) {
            bg = isHovered ? 0xFFB91C1C : 0xFF991B1B;
            border = isHovered ? 0xFFFFFFFF : 0xFFF87171;
        } else if ("PASSIVE".equalsIgnoreCase(value)) {
            bg = isHovered ? 0xFF15803D : 0xFF16A34A;
            border = isHovered ? 0xFFFFFFFF : 0xFF4ADE80;
        } else {
            bg = isHovered ? 0xFFD97706 : 0xFFB45309;
            border = isHovered ? 0xFFFFFFFF : 0xFFFBBF24;
        }

        guiGraphics.fill(btnX, y, btnX + btnW, y + btnH, bg);
        guiGraphics.renderOutline(btnX, y, btnW, btnH, border);
        guiGraphics.drawString(this.font, value, btnX + (btnW - this.font.width(value)) / 2, y + 3, 0xFFFFFFFF, false);

        if (isHovered) {
            this.activeTooltip = Component.literal("Crystal red mobs in Superhot: " + value + " (click to cycle)");
        }
    }

    private void renderOpacitySlider(GuiGraphics guiGraphics, int modalX, int y, int modalWidth, int mouseX, int mouseY) {
        double opacity = TimeStopConfig.CLIENT.bubbleOpacity.get();
        int percent = (int) Math.round(opacity * 100);

        guiGraphics.drawString(this.font, "Sphere Opacity: " + percent + "%", modalX + 16, y + 4, 0xFFE2E8F0, false);

        int trackW = 100;
        int trackH = 10;
        int trackX = modalX + modalWidth - 16 - trackW;
        int trackY = y + 2;

        guiGraphics.fill(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF1E293B);
        guiGraphics.renderOutline(trackX, trackY, trackW, trackH, 0xFF475569);

        int fillW = Math.max(0, Math.min(trackW, (int) Math.round(trackW * (opacity - 0.05) / 0.95)));
        guiGraphics.fill(trackX, trackY, trackX + fillW, trackY + trackH, 0xFF38BDF8);
        guiGraphics.fill(trackX + fillW - 2, trackY - 2, trackX + fillW + 2, trackY + trackH + 2, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int modalX = (this.width - MODAL_WIDTH) / 2;
            int modalY = (this.height - MODAL_HEIGHT) / 2;

            // Tab headers
            int tabH = 15;
            int tabY = modalY + 22;
            for (int i = 0; i < TAB_LABELS.length; i++) {
                if (isInside(mouseX, mouseY, tabX(modalX, i), tabY, tabWidth(i), tabH)) {
                    if (this.activeTab != i) {
                        commitSpeedInput();
                        commitWatchInput();
                        this.activeTab = i;
                        playClickSound();
                    }
                    return true;
                }
            }

            if (this.activeTab == 0) {
                return handleVisualsClick(mouseX, mouseY, modalX, modalY);
            } else if (this.activeTab == 1) {
                return handleSpeedsClick(mouseX, mouseY, modalX, modalY);
            } else {
                return handleWatchTiersClick(mouseX, mouseY, modalX, modalY);
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleVisualsClick(double mouseX, double mouseY, int modalX, int modalY) {
        int startY = modalY + VISUALS_START_Y;
        int rowH = VISUALS_ROW_H;
        int btnW = 60;
        int btnH = 14;
        int btnX = modalX + MODAL_WIDTH - 16 - btnW;

        if (isInside(mouseX, mouseY, btnX, startY, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableBubbleRender.set(!TimeStopConfig.CLIENT.enableBubbleRender.get());
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableBubbleGrid.set(!TimeStopConfig.CLIENT.enableBubbleGrid.get());
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 2, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableSpecularSheen.set(!TimeStopConfig.CLIENT.enableSpecularSheen.get());
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 3, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableEquatorRing.set(!TimeStopConfig.CLIENT.enableEquatorRing.get());
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 4, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableShaders.set(!TimeStopConfig.CLIENT.enableShaders.get());
            if (!TimeStopConfig.CLIENT.enableShaders.get()) {
                ClientTimeStopManager.removeShader();
            }
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 5, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableSounds.set(!TimeStopConfig.CLIENT.enableSounds.get());
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 6, btnW, btnH)) {
            TimeStopConfig.CLIENT.enableTimerHud.set(!TimeStopConfig.CLIENT.enableTimerHud.get());
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 7, btnW, btnH)) {
            TimeStopManager.ProjectileStasisMode current = ClientTimeStopManager.getProjectileMode();
            TimeStopManager.ProjectileStasisMode next = (current == TimeStopManager.ProjectileStasisMode.FLOWING)
                    ? TimeStopManager.ProjectileStasisMode.SUSPENDED
                    : TimeStopManager.ProjectileStasisMode.FLOWING;
            ClientTimeStopManager.setProjectileFlow(next, TimeStopConfig.COMMON.allowPlayerProjectilesInStasis.get());
            ModMessages.sendToServer(new ToggleProjectileFlowPacket(next));
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 8, btnW, btnH)) {
            String cur = TimeStopConfig.CLIENT.superhotMobTarget.get().toUpperCase(Locale.ROOT);
            String next = switch (cur) {
                case "HOSTILE" -> "PASSIVE";
                case "PASSIVE" -> "ALL";
                default -> "HOSTILE";
            };
            TimeStopConfig.CLIENT.superhotMobTarget.set(next);
            saveAndPlaySound();
            return true;
        }

        int sliderY = startY + rowH * 9 + 1;
        int trackW = 100;
        int trackH = 14;
        int trackX = modalX + MODAL_WIDTH - 16 - trackW;
        if (isInside(mouseX, mouseY, trackX - 4, sliderY, trackW + 8, trackH)) {
            this.draggingOpacity = true;
            updateOpacityFromMouse(mouseX, trackX, trackW);
            return true;
        }

        if (isInside(mouseX, mouseY, btnX, startY + rowH * 10, btnW, btnH)) {
            if (canEditSpeeds()) {
                ModMessages.sendToServer(new com.timestop.network.UpdateSwimmingConfigPacket(
                        TimeStopConfig.COMMON.enableWaterWalkingInStasis.get()));
            }
            playClickSound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 11, btnW, btnH)) {
            boolean casual = !TimeStopConfig.CLIENT.casualAcceleration.get();
            TimeStopConfig.CLIENT.casualAcceleration.set(casual);
            ModMessages.sendToServer(new com.timestop.network.SetCasualAccelerationPacket(casual));
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 12, btnW, btnH)) {
            boolean disabled = !TimeStopConfig.CLIENT.disableProjectileCatching.get();
            TimeStopConfig.CLIENT.disableProjectileCatching.set(disabled);
            ModMessages.sendToServer(new com.timestop.network.SetCatchingDisabledPacket(disabled));
            saveAndPlaySound();
            return true;
        }
        if (isInside(mouseX, mouseY, btnX, startY + rowH * 13, btnW, btnH)) {
            boolean show = !TimeStopConfig.CLIENT.enableRewindMessages.get();
            TimeStopConfig.CLIENT.enableRewindMessages.set(show);
            saveAndPlaySound();
            return true;
        }

        int doneBtnW = 100;
        int doneBtnH = 18;
        int doneBtnX = modalX + (MODAL_WIDTH - doneBtnW) / 2;
        int doneBtnY = modalY + MODAL_HEIGHT - 23;
        if (isInside(mouseX, mouseY, doneBtnX, doneBtnY, doneBtnW, doneBtnH)) {
            closeScreen();
            return true;
        }
        return false;
    }

    private boolean handleSpeedsClick(double mouseX, double mouseY, int modalX, int modalY) {
        int startY = modalY + 50;
        int rowH = 34;
        boolean canEdit = canEditSpeeds();

        for (int i = 0; i < 5; i++) {
            int rowY = startY + i * rowH;
            int trackX = modalX + 140;
            int trackY = rowY + 5;
            int trackW = 80;
            int trackH = 10;
            int boxX = modalX + 228;
            int boxY = rowY + 2;
            int boxW = 46;
            int boxH = 16;
            int btnX = modalX + 282;
            int btnY = rowY + 2;
            int btnW = 16;
            int btnH = 16;

            if (isInside(mouseX, mouseY, trackX - 4, trackY - 2, trackW + 8, trackH + 4)) {
                if (canEdit) {
                    commitSpeedInput();
                    this.draggingSpeedIndex = i;
                    updateSpeedFromSlider(i, mouseX, trackX, trackW);
                }
                return true;
            }
            if (isInside(mouseX, mouseY, boxX, boxY, boxW, boxH)) {
                if (canEdit && this.focusedSpeedIndex != i) {
                    commitSpeedInput();
                    this.focusedSpeedIndex = i;
                    this.inputBuffer = formatSpeedRaw(i, getSpeedValue(i));
                }
                return true;
            }
            if (isInside(mouseX, mouseY, btnX, btnY, btnW, btnH)) {
                if (canEdit) {
                    commitSpeedInput();
                    resetSpeedValue(i);
                    TimeStopConfig.save();
                    sendCurrentSpeedsToServer();
                    saveAndPlaySound();
                }
                return true;
            }
        }

        commitSpeedInput();

        int rAllX = modalX + 16;
        int rAllY = modalY + MODAL_HEIGHT - 26;
        if (isInside(mouseX, mouseY, rAllX, rAllY, 90, 20)) {
            if (canEdit) {
                TimeStopConfig.resetSpeedsToDefaults();
                TimeStopConfig.save();
                ModMessages.sendToServer(UpdateSpeedConfigPacket.reset());
                saveAndPlaySound();
            }
            return true;
        }

        int doneX = modalX + MODAL_WIDTH - 16 - 90;
        int doneY = modalY + MODAL_HEIGHT - 26;
        if (isInside(mouseX, mouseY, doneX, doneY, 90, 20)) {
            closeScreen();
            return true;
        }
        return false;
    }

    private boolean handleWatchTiersClick(double mouseX, double mouseY, int modalX, int modalY) {
        boolean canEdit = canEditSpeeds();

        // Tier pills
        int pillY = modalY + 52;
        int pillH = 18;
        int pillW = 55;
        int pillGap = 3;
        for (int i = 0; i < TIER_PILLS.length; i++) {
            int px = modalX + 16 + i * (pillW + pillGap);
            if (isInside(mouseX, mouseY, px, pillY, pillW, pillH)) {
                if (this.selectedTierIndex != i) {
                    commitWatchInput();
                    this.selectedTierIndex = i;
                    playClickSound();
                }
                return true;
            }
        }

        WatchTier tier = getSelectedTier();
        int startY = modalY + 84;
        int rowH = 38;
        for (int i = 0; i < 3; i++) {
            int rowY = startY + i * rowH;
            int trackX = modalX + 140;
            int trackY = rowY + 5;
            int trackW = 80;
            int trackH = 10;
            int boxX = modalX + 228;
            int boxY = rowY + 2;
            int boxW = 46;
            int boxH = 16;
            int btnX = modalX + 282;
            int btnY = rowY + 2;
            int btnW = 16;
            int btnH = 16;

            if (isInside(mouseX, mouseY, trackX - 4, trackY - 2, trackW + 8, trackH + 4)) {
                if (canEdit) {
                    commitWatchInput();
                    this.draggingWatchIndex = i;
                    updateWatchFromSlider(tier, i, mouseX, trackX, trackW);
                }
                return true;
            }
            if (isInside(mouseX, mouseY, boxX, boxY, boxW, boxH)) {
                if (canEdit && this.focusedWatchIndex != i) {
                    commitWatchInput();
                    this.focusedWatchIndex = i;
                    this.watchInputBuffer = formatWatchRaw(i, getWatchValue(tier, i));
                }
                return true;
            }
            if (isInside(mouseX, mouseY, btnX, btnY, btnW, btnH)) {
                if (canEdit) {
                    commitWatchInput();
                    setWatchValue(tier, i, getWatchDefault(tier, i));
                    TimeStopConfig.save();
                    sendCurrentWatchConfigToServer(WatchTier.isUnlockAllModesActive());
                    playClickSound();
                }
                return true;
            }
        }

        commitWatchInput();

        // Unlock all modes toggle
        int unlockY = modalY + 210;
        int btnW = 60;
        int btnH = 14;
        int btnX = modalX + MODAL_WIDTH - 16 - btnW;
        if (isInside(mouseX, mouseY, btnX, unlockY, btnW, btnH)) {
            if (canEdit) {
                boolean next = !WatchTier.isUnlockAllModesActive();
                WatchTier.setClientUnlockAllModes(next);
                sendCurrentWatchConfigToServer(next);
                playClickSound();
            }
            return true;
        }

        // Reset Tier button
        int rAllX = modalX + 16;
        int rAllY = modalY + MODAL_HEIGHT - 26;
        if (isInside(mouseX, mouseY, rAllX, rAllY, 90, 20)) {
            if (canEdit) {
                TimeStopConfig.resetTierDefaults(tier);
                TimeStopConfig.save();
                sendCurrentWatchConfigToServer(WatchTier.isUnlockAllModesActive());
                playClickSound();
            }
            return true;
        }

        // Done / Back button
        int doneX = modalX + MODAL_WIDTH - 16 - 90;
        int doneY = modalY + MODAL_HEIGHT - 26;
        if (isInside(mouseX, mouseY, doneX, doneY, 90, 20)) {
            closeScreen();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.draggingOpacity) {
                this.draggingOpacity = false;
                saveConfig();
            }
            if (this.draggingSpeedIndex >= 0) {
                this.draggingSpeedIndex = -1;
                TimeStopConfig.save();
                sendCurrentSpeedsToServer();
            }
            if (this.draggingWatchIndex >= 0) {
                this.draggingWatchIndex = -1;
                TimeStopConfig.save();
                sendCurrentWatchConfigToServer(WatchTier.isUnlockAllModesActive());
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int modalX = (this.width - MODAL_WIDTH) / 2;
        if (this.draggingOpacity) {
            int trackW = 100;
            int trackX = modalX + MODAL_WIDTH - 16 - trackW;
            updateOpacityFromMouse(mouseX, trackX, trackW);
            return true;
        }
        if (this.draggingSpeedIndex >= 0) {
            updateSpeedFromSlider(this.draggingSpeedIndex, mouseX, modalX + 140, 80);
            return true;
        }
        if (this.draggingWatchIndex >= 0) {
            updateWatchFromSlider(getSelectedTier(), this.draggingWatchIndex, mouseX, modalX + 140, 80);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private void updateOpacityFromMouse(double mouseX, int trackX, int trackW) {
        double frac = Math.max(0.0, Math.min(1.0, (mouseX - trackX) / (double) trackW));
        double val = 0.05 + frac * 0.95;
        TimeStopConfig.CLIENT.bubbleOpacity.set(Math.round(val * 100.0) / 100.0);
    }

    private void updateSpeedFromSlider(int index, double mouseX, int trackX, int trackW) {
        double frac = Math.max(0.0, Math.min(1.0, (mouseX - trackX) / (double) trackW));
        double val = SPEED_MINS[index] + frac * (SPEED_MAXS[index] - SPEED_MINS[index]);
        if (index == 0) val = Math.round(val * 10.0) / 10.0;
        else if (index == 1 || index == 2) val = Math.round(val * 100.0) / 100.0;
        else val = Math.round(val * 1000.0) / 1000.0;
        setSpeedValue(index, val);
    }

    private void updateWatchFromSlider(WatchTier tier, int index, double mouseX, int trackX, int trackW) {
        double frac = Math.max(0.0, Math.min(1.0, (mouseX - trackX) / (double) trackW));
        double val = WATCH_MINS[index] + (frac * frac) * (WATCH_MAXS[index] - WATCH_MINS[index]);
        setWatchValue(tier, index, Math.round(val));
    }

    private static double valueToQuadFrac(double val, double min, double max) {
        if (max <= min) return 0.0;
        double norm = Math.max(0.0, Math.min(1.0, (val - min) / (max - min)));
        return Math.sqrt(norm);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.focusedSpeedIndex >= 0) {
            if (((codePoint >= '0' && codePoint <= '9') || codePoint == '.') && this.inputBuffer.length() < 7) {
                this.inputBuffer += codePoint;
                return true;
            }
        }
        if (this.focusedWatchIndex >= 0) {
            boolean allowDot = (this.focusedWatchIndex == 1);
            if (((codePoint >= '0' && codePoint <= '9') || (allowDot && codePoint == '.')) && this.watchInputBuffer.length() < 6) {
                this.watchInputBuffer += codePoint;
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.focusedSpeedIndex >= 0) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                commitSpeedInput();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                cancelSpeedInput();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!this.inputBuffer.isEmpty()) {
                    this.inputBuffer = this.inputBuffer.substring(0, this.inputBuffer.length() - 1);
                }
                return true;
            }
        }
        if (this.focusedWatchIndex >= 0) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                commitWatchInput();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                cancelWatchInput();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!this.watchInputBuffer.isEmpty()) {
                    this.watchInputBuffer = this.watchInputBuffer.substring(0, this.watchInputBuffer.length() - 1);
                }
                return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || (this.focusedSpeedIndex < 0 && this.focusedWatchIndex < 0 && keyCode == GLFW.GLFW_KEY_E)) {
            closeScreen();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void playClickSound() {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 1.0F);
        }
    }

    private void saveAndPlaySound() {
        saveConfig();
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 1.2F);
        }
    }

    private void saveConfig() {
        TimeStopConfig.CLIENT_SPEC.save();
    }

    private void closeScreen() {
        commitSpeedInput();
        commitWatchInput();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parentScreen);
            playClickSound();
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Untinted transparent background: settings panel renders its own bordered dark-glass box
    }
}
