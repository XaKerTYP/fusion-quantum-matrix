package com.fusionmatrix.registry;

import com.fusionmatrix.FusionMatrixMod;
import com.fusionmatrix.block.entity.MatrixControllerBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import team.reborn.energy.api.EnergyStorage;

public final class ModBlockEntities {
    public static final BlockEntityType<MatrixControllerBlockEntity> MATRIX_CONTROLLER = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Identifier.fromNamespaceAndPath(FusionMatrixMod.MOD_ID, "matrix_controller"),
        FabricBlockEntityTypeBuilder.create(MatrixControllerBlockEntity::new, ModBlocks.MATRIX_CONTROLLER).build()
    );

    private ModBlockEntities() {}

    public static void registerAll() {
        EnergyStorage.SIDED.registerForBlockEntity((be, side) -> be.getEnergyStorage(), MATRIX_CONTROLLER);
    }
}
