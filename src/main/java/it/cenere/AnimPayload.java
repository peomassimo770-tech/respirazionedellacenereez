package it.cenere;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AnimPayload(int entity, int combo) implements CustomPacketPayload {
    public static final Type<AnimPayload> TYPE = new Type<>(CenereMod.id("anim"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AnimPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AnimPayload::entity, ByteBufCodecs.VAR_INT, AnimPayload::combo, AnimPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
