package com.fusionmatrix;

import com.fusionmatrix.network.ModNetworking;
import com.fusionmatrix.registry.ModBlockEntities;
import com.fusionmatrix.registry.ModBlocks;
import com.fusionmatrix.registry.ModCreativeTabs;
import com.fusionmatrix.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FusionMatrixMod implements ModInitializer {
    public static final String MOD_ID = "fusionmatrix";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.registerAll();
        ModBlockEntities.registerAll();
        ModItems.registerAll();
        ModCreativeTabs.registerAll();
        ModNetworking.registerCommon();
        LOGGER.info("Fusion Quantum Matrix v3 initialized (Minecraft 26.3 / Java 25 / TeamReborn Energy 5.0).");
    }
}
