package com.fusionmatrix.client.gui;

import com.fusionmatrix.network.ControllerActionPayload;
import com.fusionmatrix.network.ControllerSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Clean TechReborn-style Generator GUI:
 * - Vertical cyan energy bar on the left (classic generator gauge with percentage & hover tooltip)
 * - Schematic Hologram toggle button ("Показать схему" / "Скрыть схему")
 * - Build instruction hint (RMB controller with Energy Core Heart)
 * - Base mode toggle (With Platform vs Overlay on existing TechReborn reactor)
 * - Creative-only quick energy +/- buttons to test real-time Energy Core sphere growth
 */
public class MatrixControllerScreen extends Screen {
    private static final int GUI_WIDTH = 204;
    private static final int GUI_HEIGHT = 136;

    // Vertical energy bar coordinates relative to panel top-left
    private static final int BAR_X = 16;
    private static final int BAR_Y = 24;
    private static final int BAR_W = 20;
    private static final int BAR_H = 86;

    private final BlockPos pos;
    private long energy;
    private long capacity;
    private int coreTier;
    private boolean structureBuilt;
    private boolean hologramActive;
    private boolean includePlatform;

    private int leftPos;
    private int topPos;
    private int syncTicker = 0;

    private Button hologramButton;
    private Button platformButton;
    private Button addEnergyButton;
    private Button subEnergyButton;
    private Button clearButton;

    public MatrixControllerScreen(ControllerSyncPayload initial) {
        super(Component.translatable("gui.fusionmatrix.title"));
        this.pos = initial.pos();
        applyStateFields(initial);
    }

    public boolean isForPos(BlockPos other) {
        return this.pos.equals(other);
    }

    private void applyStateFields(ControllerSyncPayload payload) {
        this.energy = payload.energy();
        this.capacity = Math.max(1L, payload.capacity());
        this.coreTier = payload.coreTier();
        this.structureBuilt = payload.structureBuilt();
        this.hologramActive = payload.hologramActive();
        this.includePlatform = payload.includePlatform();
    }

    public void applySync(ControllerSyncPayload payload) {
        applyStateFields(payload);
        refreshButtons();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        this.leftPos = (this.width - GUI_WIDTH) / 2;
        this.topPos = (this.height - GUI_HEIGHT) / 2;

        int rightColX = this.leftPos + 48;
        int rightColW = 142;

        // 1. Main Schematic Hologram button
        this.hologramButton = addRenderableWidget(
            Button.builder(getHologramLabel(), btn -> sendAction(ControllerActionPayload.ACTION_TOGGLE_HOLOGRAM))
                .bounds(rightColX, this.topPos + 58, rightColW, 20)
                .build()
        );

        // 2. Base mode button (with dark platform vs overlay on TechReborn reactor)
        this.platformButton = addRenderableWidget(
            Button.builder(getPlatformLabel(), btn -> sendAction(ControllerActionPayload.ACTION_TOGGLE_PLATFORM))
                .bounds(rightColX, this.topPos + 82, rightColW, 18)
                .build()
        );

        // 3. Creative-only test strip to preview dynamic core sphere growth
        boolean isCreative = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative();
        if (isCreative) {
            int testY = this.topPos + 106;
            this.subEnergyButton = addRenderableWidget(
                Button.builder(Component.literal("-12%"), btn -> sendAction(ControllerActionPayload.ACTION_CREATIVE_SUB_ENERGY))
                    .bounds(rightColX, testY, 44, 18)
                    .build()
            );
            this.addEnergyButton = addRenderableWidget(
                Button.builder(Component.literal("+12%"), btn -> sendAction(ControllerActionPayload.ACTION_CREATIVE_ADD_ENERGY))
                    .bounds(rightColX + 48, testY, 44, 18)
                    .build()
            );
            this.clearButton = addRenderableWidget(
                Button.builder(Component.literal("Снос"), btn -> sendAction(ControllerActionPayload.ACTION_CREATIVE_CLEAR))
                    .bounds(rightColX + 96, testY, 46, 18)
                    .build()
            );
        }

        refreshButtons();
    }

    private Component getHologramLabel() {
        return Component.translatable(this.hologramActive
            ? "gui.fusionmatrix.hide_schematic"
            : "gui.fusionmatrix.show_schematic");
    }

    private Component getPlatformLabel() {
        return Component.translatable(this.includePlatform
            ? "gui.fusionmatrix.platform_on"
            : "gui.fusionmatrix.platform_off");
    }

    private void refreshButtons() {
        if (this.hologramButton != null) {
            this.hologramButton.setMessage(getHologramLabel());
        }
        if (this.platformButton != null) {
            this.platformButton.setMessage(getPlatformLabel());
            this.platformButton.active = !this.structureBuilt;
        }
        if (this.addEnergyButton != null) {
            this.addEnergyButton.active = this.structureBuilt;
        }
        if (this.subEnergyButton != null) {
            this.subEnergyButton.active = this.structureBuilt;
        }
    }

    private void sendAction(byte action) {
        ClientPlayNetworking.send(new ControllerActionPayload(this.pos, action));
    }

    @Override
    public void tick() {
        super.tick();
        this.syncTicker++;
        if (this.syncTicker >= 10) {
            this.syncTicker = 0;
            sendAction(ControllerActionPayload.ACTION_SYNC);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);

        int x = this.leftPos;
        int y = this.topPos;

        // Classic TechReborn / Vanilla industrial 3D beveled gray panel
        graphics.fill(x - 1, y - 1, x + GUI_WIDTH + 1, y + GUI_HEIGHT + 1, 0xFF1A1E24);
        graphics.fill(x, y, x + GUI_WIDTH, y + GUI_HEIGHT, 0xFFC6C6C6);
        // Top & left light bevel
        graphics.fill(x, y, x + GUI_WIDTH - 1, y + 2, 0xFFFFFFFF);
        graphics.fill(x, y, x + 2, y + GUI_HEIGHT - 1, 0xFFFFFFFF);
        // Bottom & right dark bevel
        graphics.fill(x + 1, y + GUI_HEIGHT - 2, x + GUI_WIDTH, y + GUI_HEIGHT, 0xFF555555);
        graphics.fill(x + GUI_WIDTH - 2, y + 1, x + GUI_WIDTH, y + GUI_HEIGHT, 0xFF555555);

        // Title bar
        graphics.centeredText(this.font, this.title, x + GUI_WIDTH / 2, y + 7, 0xFF28303B);

        // Recessed dark energy bar frame (left)
        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 2, by - 2, bx + BAR_W + 2, by + BAR_H + 2, 0xFF373737);
        graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF141922);
        graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF0E141E);

        // Cyan energy fill from bottom to top
        double ratio = Math.max(0.0, Math.min(1.0, (double) this.energy / (double) this.capacity));
        int fillH = (int) Math.round(ratio * BAR_H);
        if (fillH > 0) {
            int fyTop = by + BAR_H - fillH;
            graphics.fill(bx, fyTop, bx + BAR_W, by + BAR_H, 0xFF00B8E6);
            // Inner bright core sheen
            graphics.fill(bx + 3, fyTop, bx + BAR_W - 6, by + BAR_H, 0xFF5CEEFF);
            graphics.fill(bx + 5, fyTop, bx + 8, by + BAR_H, 0xFFC8FDFF);
        }

        // Scale tick lines (25%, 50%, 75%)
        for (int i = 1; i <= 3; i++) {
            int ty = by + (BAR_H * i) / 4;
            graphics.fill(bx, ty, bx + 5, ty + 1, 0xAAFFFFFF);
            graphics.fill(bx + BAR_W - 5, ty, bx + BAR_W, ty + 1, 0xAAFFFFFF);
        }

        // Percentage label directly under energy bar
        int pct = (int) Math.round(ratio * 100.0);
        graphics.centeredText(this.font, Component.literal(pct + "%"), bx + BAR_W / 2, by + BAR_H + 5, 0xFF28303B);

        // Right-side generator telemetry info box
        int infoX = x + 48;
        int infoY = y + 22;
        int infoW = 142;
        int infoH = 32;
        graphics.fill(infoX, infoY, infoX + infoW, infoY + infoH, 0xFF1E242E);
        graphics.fill(infoX, infoY, infoX + infoW, infoY + 1, 0xFF3E4A5C);

        Component statusLine = this.structureBuilt
            ? Component.literal("§a● Комплекс активен")
            : Component.literal("§6● ПКМ: Сердечник ядра");
        graphics.text(this.font, statusLine, infoX + 5, infoY + 4, 0xFFFFFFFF, false);

        String energyText = formatEnergy(this.energy) + " / " + formatEnergy(this.capacity);
        graphics.text(this.font, Component.literal("§b" + energyText), infoX + 5, infoY + 14, 0xFFFFFFFF, false);

        int diam = this.coreTier == 0 ? 0 : (this.coreTier * 2 + 1);
        String coreLine = this.structureBuilt
            ? ("Ядро: Ур." + this.coreTier + "/8 (Ø " + diam + " бл.)")
            : "Нажми «Показать схему»";
        graphics.text(this.font, Component.literal(coreLine), infoX + 5, infoY + 23, 0xFFB8C8DC, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        // Hover tooltip over the vertical energy bar
        int bx = this.leftPos + BAR_X;
        int by = this.topPos + BAR_Y;
        if (mouseX >= bx - 2 && mouseX <= bx + BAR_W + 2 && mouseY >= by - 2 && mouseY <= by + BAR_H + 2) {
            String l1 = "Энергия: " + formatEnergy(this.energy) + " / " + formatEnergy(this.capacity);
            String l2 = "Размер сферы: Уровень " + this.coreTier + " / 8";
            int tipW = Math.max(this.font.width(l1), this.font.width(l2)) + 10;
            int tx = mouseX + 8;
            int ty = mouseY - 14;
            graphics.fill(tx - 1, ty - 1, tx + tipW + 1, ty + 24, 0xEE00B8E6);
            graphics.fill(tx, ty, tx + tipW, ty + 23, 0xF0101620);
            graphics.text(this.font, Component.literal(l1), tx + 5, ty + 4, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal(l2), tx + 5, ty + 13, 0xFF7CEEFF, false);
        }
    }

    private static String formatEnergy(long amount) {
        if (amount >= 1_000_000_000L) {
            return String.format("%.2f GE", amount / 1_000_000_000.0);
        }
        if (amount >= 1_000_000L) {
            return String.format("%.2f ME", amount / 1_000_000.0);
        }
        if (amount >= 1_000L) {
            return String.format("%.1f kE", amount / 1_000.0);
        }
        return amount + " E";
    }
}
