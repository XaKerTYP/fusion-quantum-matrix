package com.fusionmatrix.network;

import com.fusionmatrix.FusionMatrixMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ControllerActionPayload(BlockPos pos, byte action) implements CustomPacketPayload {
    public static final byte ACTION_SYNC = 0;
    public static final byte ACTION_TOGGLE_HOLOGRAM = 1;
    public static final byte ACTION_TOGGLE_PLATFORM = 2;
    public static final byte ACTION_CREATIVE_ADD_ENERGY = 3;
    public static final byte ACTION_CREATIVE_SUB_ENERGY = 4;
    public static final byte ACTION_CREATIVE_CLEAR = 5;

    public static final Type<ControllerActionPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(FusionMatrixMod.MOD_ID, "controller_action")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ControllerActionPayload> STREAM_CODEC =
        StreamCodec.of(ControllerActionPayload::encode, ControllerActionPayload::decode);

    private static void encode(RegistryFriendlyByteBuf buf, ControllerActionPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeByte(payload.action);
    }

    private static ControllerActionPayload decode(RegistryFriendlyByteBuf buf) {
        return new ControllerActionPayload(buf.readBlockPos(), buf.readByte());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
