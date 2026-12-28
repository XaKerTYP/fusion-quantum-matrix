package com.fusionmatrix.item;

import com.fusionmatrix.structure.MatrixStructureBuilder;
import com.fusionmatrix.structure.MatrixStructureBuilder.BuildMode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MatrixArchitectItem extends Item {
    private static final Map<UUID, BuildMode> PLAYER_MODES = new ConcurrentHashMap<>();

    public MatrixArchitectItem(Properties properties) {
        super(properties);
    }

    private static BuildMode getMode(Player player) {
        return PLAYER_MODES.getOrDefault(player.getUUID(), BuildMode.FULL_COMPLEX);
    }

    private static BuildMode cycleMode(Player player) {
        BuildMode next = getMode(player).next();
        PLAYER_MODES.put(player.getUUID(), next);
        return next;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                BuildMode next = cycleMode(player);
                serverPlayer.sendSystemMessage(Component.literal("§b[Архитектор Матрицы] §fРежим: §e" + next.label));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                BuildMode next = cycleMode(player);
                serverPlayer.sendSystemMessage(Component.literal("§b[Архитектор Матрицы] §fРежим: §e" + next.label));
            }
            return InteractionResult.SUCCESS;
        }

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BuildMode mode = getMode(player);
            BlockPos origin = context.getClickedPos().above();
            int affected = MatrixStructureBuilder.buildFullWithMaxCore(serverLevel, origin, mode);
            if (mode == BuildMode.CLEAR_MOD_BLOCKS) {
                serverPlayer.sendSystemMessage(Component.literal("§b[Архитектор Матрицы] §eДемонтировано блоков: §f" + affected));
            } else {
                serverPlayer.sendSystemMessage(Component.literal("§b[Архитектор Матрицы] §aМакет возведён! §7(Блоков: " + affected + ")"));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
