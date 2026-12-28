package com.fusionmatrix.network;

import com.fusionmatrix.block.entity.MatrixControllerBlockEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetworking {
    private ModNetworking() {}

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(ControllerSyncPayload.TYPE, ControllerSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ControllerActionPayload.TYPE, ControllerActionPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ControllerActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                if (!(player.level() instanceof ServerLevel serverLevel)) return;
                if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 100.0) return;
                if (serverLevel.getBlockEntity(payload.pos()) instanceof MatrixControllerBlockEntity controller) {
                    controller.handleClientAction(serverLevel, player, payload.action());
                }
            });
        });
    }

    public static void sendSync(ServerPlayer player, MatrixControllerBlockEntity controller, boolean openScreen) {
        ServerPlayNetworking.send(player, controller.createSyncPayload(openScreen));
    }
}
