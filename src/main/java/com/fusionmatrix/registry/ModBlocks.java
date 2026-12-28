package com.fusionmatrix.registry;

import com.fusionmatrix.FusionMatrixMod;
import com.fusionmatrix.block.AntennaBlock;
import com.fusionmatrix.block.MatrixControllerBlock;
import com.fusionmatrix.block.PlasmaBeamBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class ModBlocks {
    public static final List<Block> ALL_BLOCKS = new ArrayList<>();
    public static final Set<Block> ALL_BLOCKS_SET = new HashSet<>();

    // 1. Центральное парящее ядро-накопитель (The Energy Core)
    public static final Block ENERGY_CORE_HEART = register("energy_core_heart", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.AMETHYST)
            .strength(8.0f, 1200.0f).lightLevel(state -> 15));

    public static final Block ENERGY_CORE_MATRIX = register("energy_core_matrix", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.METAL)
            .strength(6.0f, 600.0f).lightLevel(state -> 12));

    public static final Block ENERGY_CORE_PLASMA = register("energy_core_plasma", TransparentBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.GLASS)
            .strength(3.0f, 100.0f).noOcclusion().lightLevel(state -> 15));

    public static final Block ENERGY_CORE_GLASS = register("energy_core_glass", TransparentBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.GLASS)
            .strength(3.0f, 100.0f).noOcclusion().lightLevel(state -> 11));

    // 2. Пилоны удержания (Containment Pylons)
    public static final Block PYLON_CASING = register("pylon_casing", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL)
            .strength(5.0f, 120.0f));

    public static final Block PYLON_FRAME = register("pylon_frame", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).sound(SoundType.DEEPSLATE)
            .strength(6.0f, 180.0f));

    public static final Block PYLON_CONDUIT = register("pylon_conduit", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.METAL)
            .strength(5.0f, 120.0f).lightLevel(state -> 13));

    public static final Block PYLON_EMITTER = register("pylon_emitter", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.METAL)
            .strength(6.0f, 200.0f).lightLevel(state -> 15));

    public static final Block PLASMA_BEAM = register("plasma_beam", PlasmaBeamBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.AMETHYST)
            .strength(0.5f, 100.0f).noCollision().noOcclusion().lightLevel(state -> 15));

    // 3. Угловые башни-конденсаторы (Capacitor Battery Towers)
    public static final Block TOWER_BASE = register("tower_base", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).sound(SoundType.METAL)
            .strength(7.0f, 250.0f));

    public static final Block TOWER_RING = register("tower_ring", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL)
            .strength(6.0f, 200.0f).lightLevel(state -> 4));

    public static final Block TOWER_GLASS = register("tower_glass", TransparentBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.GLASS)
            .strength(4.0f, 150.0f).noOcclusion());

    public static final Block TOWER_PLASMA_COLUMN = register("tower_plasma_column", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.AMETHYST)
            .strength(4.0f, 120.0f).lightLevel(state -> 15));

    public static final Block TOWER_TERMINAL = register("tower_terminal", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.METAL)
            .strength(6.0f, 250.0f).lightLevel(state -> 14));

    public static final Block TOWER_ANTENNA = register("tower_antenna", AntennaBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL)
            .strength(4.0f, 120.0f).noOcclusion().lightLevel(state -> 14));

    // 4. Наземные энергошины и кабельные каналы (Power Lines & Conduits)
    public static final Block PLATFORM_PLATING = register("platform_plating", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.DEEPSLATE)
            .strength(6.0f, 200.0f));

    public static final Block POWER_BUS = register("power_bus", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.METAL)
            .strength(4.0f, 120.0f).lightLevel(state -> 12));

    public static final Block JUNCTION_TERMINAL = register("junction_terminal", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL)
            .strength(5.0f, 160.0f).lightLevel(state -> 10));

    public static final Block COOLANT_DUCT = register("coolant_duct", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).sound(SoundType.METAL)
            .strength(5.0f, 160.0f));

    // 5. Центральный контроллер-генератор
    public static final Block MATRIX_CONTROLLER = register("matrix_controller", MatrixControllerBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.METAL)
            .strength(8.0f, 1200.0f).lightLevel(state -> 14));

    private ModBlocks() {}

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        Identifier id = Identifier.fromNamespaceAndPath(FusionMatrixMod.MOD_ID, name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

        Block block = factory.apply(props.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        BlockItem blockItem = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
        Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem);

        ALL_BLOCKS.add(block);
        ALL_BLOCKS_SET.add(block);
        return block;
    }

    public static void registerAll() {}
}
