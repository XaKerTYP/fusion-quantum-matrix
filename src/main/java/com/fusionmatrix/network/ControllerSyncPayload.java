package com.fusionmatrix.network;

import com.fusionmatrix.FusionMatrixMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ControllerSyncPayload(
    BlockPos pos,
    long energy,
    long capacity,
    int coreTier,
    boolean structureBuilt,
    boolean hologramActive,
    boolean includePlatform,
    boolean openScreen
) implements CustomPacketPayload {

    public static final Type<ControllerSyncPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(FusionMatrixMod.MOD_ID, "controller_sync")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ControllerSyncPayload> STREAM_CODEC =
        StreamCodec.of(ControllerSyncPayload::encode, ControllerSyncPayload::decode);

    private static void encode(RegistryFriendlyByteBuf buf, ControllerSyncPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeLong(payload.energy);
        buf.writeLong(payload.capacity);
        buf.writeVarInt(payload.coreTier);
        buf.writeBoolean(payload.structureBuilt);
        buf.writeBoolean(payload.hologramActive);
        buf.writeBoolean(payload.includePlatform);
        buf.writeBoolean(payload.openScreen);
    }

    private static ControllerSyncPayload decode(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        long energy = buf.readLong();
        long capacity = buf.readLong();
        int coreTier = buf.readVarInt();
        boolean structureBuilt = buf.readBoolean();
        boolean hologramActive = buf.readBoolean();
        boolean includePlatform = buf.readBoolean();
        boolean openScreen = buf.readBoolean();
        return new ControllerSyncPayload(pos, energy, capacity, coreTier, structureBuilt, hologramActive, includePlatform, openScreen);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
