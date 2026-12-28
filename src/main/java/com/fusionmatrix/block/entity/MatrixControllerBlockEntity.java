package com.fusionmatrix.block.entity;

import com.fusionmatrix.network.ControllerActionPayload;
import com.fusionmatrix.network.ControllerSyncPayload;
import com.fusionmatrix.network.ModNetworking;
import com.fusionmatrix.registry.ModBlockEntities;
import com.fusionmatrix.structure.MatrixStructureBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.base.SimpleEnergyStorage;

public class MatrixControllerBlockEntity extends BlockEntity {

    // 100 GE (100,000,000,000 E) monumental quantum buffer capacity
    public static final long MAX_CAPACITY = 100_000_000_000L;
    public static final long MAX_IO_PER_TICK = 1_000_000_000L;
    public static final int MAX_CORE_TIER = 8;

    private boolean structureBuilt = false;
    private boolean hologramActive = false;
    private boolean includePlatform = true;
    private int lastCoreTier = -1;
    private int lastTowerFillRows = -1;
    private int tickCounter = 0;

    private final SimpleEnergyStorage energyStorage = new SimpleEnergyStorage(MAX_CAPACITY, MAX_IO_PER_TICK, MAX_IO_PER_TICK) {
        @Override
        protected void onFinalCommit() {
            setChanged();
        }

        @Override
        public boolean supportsInsertion() {
            return structureBuilt;
        }

        @Override
        public boolean supportsExtraction() {
            return structureBuilt;
        }
    };

    public MatrixControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MATRIX_CONTROLLER, pos, state);
    }

    public SimpleEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public long getEnergy() {
        return energyStorage.amount;
    }

    public long getCapacity() {
        return energyStorage.capacity;
    }

    public boolean isStructureBuilt() {
        return structureBuilt;
    }

    public boolean isHologramActive() {
        return hologramActive;
    }

    public boolean isIncludePlatform() {
        return includePlatform;
    }

    public int getCoreTier() {
        if (!structureBuilt || energyStorage.amount <= 0L) {
            return 0;
        }
        double ratio = (double) energyStorage.amount / (double) MAX_CAPACITY;
        int tier = (int) Math.ceil(ratio * MAX_CORE_TIER);
        return Math.max(1, Math.min(MAX_CORE_TIER, tier));
    }

    public int getTowerFillRows() {
        if (!structureBuilt || energyStorage.amount <= 0L) {
            return 0;
        }
        double ratio = (double) energyStorage.amount / (double) MAX_CAPACITY;
        return Math.max(1, Math.min(21, (int) Math.round(ratio * 21.0)));
    }

    public ControllerSyncPayload createSyncPayload(boolean openScreen) {
        return new ControllerSyncPayload(
            this.worldPosition,
            this.energyStorage.amount,
            this.energyStorage.capacity,
            this.getCoreTier(),
            this.structureBuilt,
            this.hologramActive,
            this.includePlatform,
            openScreen
        );
    }

    public boolean buildComplexFromClick(ServerLevel level, ServerPlayer player) {
        if (this.structureBuilt) {
            return false;
        }
        MatrixStructureBuilder.BuildMode mode = this.includePlatform
            ? MatrixStructureBuilder.BuildMode.FULL_COMPLEX
            : MatrixStructureBuilder.BuildMode.OVERLAY_ONLY;

        int placed = MatrixStructureBuilder.buildShellOnly(level, this.worldPosition, mode);
        this.structureBuilt = true;
        this.hologramActive = false;
        this.lastCoreTier = -1;
        this.lastTowerFillRows = -1;
        updateDynamicVisuals(level, true);
        setChanged();

        level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2f, 1.1f);
        player.sendSystemMessage(Component.literal(
            "§b[Квантовая Матрица] §aКомплекс возведён! §7(Блоков: " + placed + ")"
        ));
        player.sendSystemMessage(Component.literal(
            "§7Подавайте энергию проводами TechReborn — ядро в центре будет расти по мере заполнения."
        ));
        return true;
    }

    public void handleClientAction(ServerLevel level, ServerPlayer player, byte action) {
        switch (action) {
            case ControllerActionPayload.ACTION_SYNC -> {
                // Just push updated state below
            }
            case ControllerActionPayload.ACTION_TOGGLE_HOLOGRAM -> {
                this.hologramActive = !this.hologramActive;
                setChanged();
                if (this.hologramActive) {
                    MatrixStructureBuilder.spawnSchematicHologram(level, this.worldPosition, this.includePlatform);
                    player.sendSystemMessage(Component.literal(
                        "§b[Квантовая Матрица] §fСхема включена. Для постройки нажмите §eПКМ по Контроллеру§f блоком §b«Сверхплотный сердечник ядра»§f."
                    ));
                }
            }
            case ControllerActionPayload.ACTION_TOGGLE_PLATFORM -> {
                if (!this.structureBuilt) {
                    this.includePlatform = !this.includePlatform;
                    setChanged();
                }
            }
            case ControllerActionPayload.ACTION_CREATIVE_ADD_ENERGY -> {
                if (player.isCreative() && this.structureBuilt) {
                    long step = MAX_CAPACITY / MAX_CORE_TIER;
                    this.energyStorage.amount = Math.min(MAX_CAPACITY, this.energyStorage.amount + step);
                    updateDynamicVisuals(level, false);
                    setChanged();
                }
            }
            case ControllerActionPayload.ACTION_CREATIVE_SUB_ENERGY -> {
                if (player.isCreative() && this.structureBuilt) {
                    long step = MAX_CAPACITY / MAX_CORE_TIER;
                    this.energyStorage.amount = Math.max(0L, this.energyStorage.amount - step);
                    updateDynamicVisuals(level, false);
                    setChanged();
                }
            }
            case ControllerActionPayload.ACTION_CREATIVE_CLEAR -> {
                if (player.isCreative()) {
                    MatrixStructureBuilder.clearModBlocksKeepController(level, this.worldPosition);
                    this.structureBuilt = false;
                    this.energyStorage.amount = 0L;
                    this.lastCoreTier = -1;
                    this.lastTowerFillRows = -1;
                    setChanged();
                    player.sendSystemMessage(Component.literal("§b[Квантовая Матрица] §eСтруктура демонтирована."));
                }
            }
            default -> {}
        }
        ModNetworking.sendSync(player, this, false);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MatrixControllerBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        be.tickCounter++;

        // 1. Render schematic hologram particles every 10 ticks while active
        if (be.hologramActive && be.tickCounter % 10 == 0) {
            MatrixStructureBuilder.spawnSchematicHologram(serverLevel, pos, be.includePlatform);
        }

        // 2. Dynamically grow/shrink central Energy Core sphere & tower plasma columns every 10 ticks
        if (be.structureBuilt && be.tickCounter % 10 == 0) {
            be.updateDynamicVisuals(serverLevel, false);
        }

        // 3. Ambient energy pulsation particles around the floating core
        if (be.structureBuilt && be.tickCounter % 12 == 0) {
            MatrixStructureBuilder.spawnCorePulseParticles(serverLevel, pos, be.getCoreTier());
        }
    }

    private void updateDynamicVisuals(ServerLevel level, boolean silent) {
        int currentTier = getCoreTier();
        if (currentTier != this.lastCoreTier) {
            MatrixStructureBuilder.updateEnergyCoreSphere(level, this.worldPosition, currentTier);
            if (!silent && this.lastCoreTier >= 0) {
                float pitch = 0.7f + (currentTier * 0.1f);
                level.playSound(null, this.worldPosition.above(MatrixStructureBuilder.CORE_CENTER_Y),
                    SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.9f, pitch);
            }
            this.lastCoreTier = currentTier;
        }

        int towerRows = getTowerFillRows();
        if (towerRows != this.lastTowerFillRows) {
            MatrixStructureBuilder.updateTowerFillLevels(level, this.worldPosition, towerRows);
            this.lastTowerFillRows = towerRows;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("energy", this.energyStorage.amount);
        out.putBoolean("structureBuilt", this.structureBuilt);
        out.putBoolean("hologramActive", this.hologramActive);
        out.putBoolean("includePlatform", this.includePlatform);
        out.putInt("lastCoreTier", this.lastCoreTier);
        out.putInt("lastTowerFillRows", this.lastTowerFillRows);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.energyStorage.amount = Math.max(0L, Math.min(MAX_CAPACITY, in.getLongOr("energy", 0L)));
        this.structureBuilt = in.getBooleanOr("structureBuilt", false);
        this.hologramActive = in.getBooleanOr("hologramActive", false);
        this.includePlatform = in.getBooleanOr("includePlatform", true);
        this.lastCoreTier = in.getIntOr("lastCoreTier", -1);
        this.lastTowerFillRows = in.getIntOr("lastTowerFillRows", -1);
    }
}
