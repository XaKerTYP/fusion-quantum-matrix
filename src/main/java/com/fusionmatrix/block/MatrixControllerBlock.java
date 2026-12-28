package com.fusionmatrix.block;

import com.fusionmatrix.block.entity.MatrixControllerBlockEntity;
import com.fusionmatrix.network.ModNetworking;
import com.fusionmatrix.registry.ModBlockEntities;
import com.fusionmatrix.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class MatrixControllerBlock extends Block implements EntityBlock {

    public MatrixControllerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MatrixControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return type == ModBlockEntities.MATRIX_CONTROLLER
            ? (lvl, p, st, be) -> MatrixControllerBlockEntity.serverTick(lvl, p, st, (MatrixControllerBlockEntity) be)
            : null;
    }

    @Override
    protected InteractionResult useItemOn(
        ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
    ) {
        // Right-click with Energy Core Heart triggers automatic construction of the complex
        if (stack.is(ModBlocks.ENERGY_CORE_HEART.asItem())) {
            if (level.getBlockEntity(pos) instanceof MatrixControllerBlockEntity controller && !controller.isStructureBuilt()) {
                if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                    if (controller.buildComplexFromClick(serverLevel, serverPlayer) && !player.isCreative()) {
                        stack.shrink(1);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof MatrixControllerBlockEntity controller) {
                ModNetworking.sendSync(serverPlayer, controller, true);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
