package com.fusionmatrix.client;

import com.fusionmatrix.client.gui.MatrixControllerScreen;
import com.fusionmatrix.network.ControllerSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public class FusionMatrixClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ControllerSyncPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.gui.screen() instanceof MatrixControllerScreen existing && existing.isForPos(payload.pos())) {
                    existing.applySync(payload);
                } else if (payload.openScreen()) {
                    mc.gui.setScreen(new MatrixControllerScreen(payload));
                }
            });
        });
    }
}
