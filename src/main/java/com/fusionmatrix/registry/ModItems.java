package com.fusionmatrix.registry;

import com.fusionmatrix.FusionMatrixMod;
import com.fusionmatrix.item.MatrixArchitectItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class ModItems {
    public static final Item MATRIX_ARCHITECT = register("matrix_architect",
        props -> new MatrixArchitectItem(props.stacksTo(1)));

    private ModItems() {}

    private static Item register(String name, java.util.function.Function<Item.Properties, Item> factory) {
        Identifier id = Identifier.fromNamespaceAndPath(FusionMatrixMod.MOD_ID, name);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = factory.apply(new Item.Properties().setId(itemKey));
        return Registry.register(BuiltInRegistries.ITEM, itemKey, item);
    }

    public static void registerAll() {}
}
