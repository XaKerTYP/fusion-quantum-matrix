package com.fusionmatrix.registry;

import com.fusionmatrix.FusionMatrixMod;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class ModCreativeTabs {
    public static final ResourceKey<CreativeModeTab> MAIN_TAB_KEY = ResourceKey.create(
        Registries.CREATIVE_MODE_TAB,
        Identifier.fromNamespaceAndPath(FusionMatrixMod.MOD_ID, "main")
    );

    public static final CreativeModeTab MAIN_TAB = FabricCreativeModeTab.builder()
        .icon(() -> new ItemStack(ModBlocks.MATRIX_CONTROLLER))
        .title(Component.translatable("itemGroup.fusionmatrix.main"))
        .displayItems((params, output) -> {
            output.accept(ModBlocks.MATRIX_CONTROLLER);
            output.accept(ModBlocks.ENERGY_CORE_HEART);
            output.accept(ModItems.MATRIX_ARCHITECT);
            for (Block block : ModBlocks.ALL_BLOCKS) {
                if (block != ModBlocks.MATRIX_CONTROLLER && block != ModBlocks.ENERGY_CORE_HEART) {
                    output.accept(block);
                }
            }
        })
        .build();

    private ModCreativeTabs() {}

    public static void registerAll() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN_TAB_KEY, MAIN_TAB);
    }
}
