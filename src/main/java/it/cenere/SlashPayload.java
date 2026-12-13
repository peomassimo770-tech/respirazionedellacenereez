package it.cenere;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SlashPayload() implements CustomPacketPayload {
    public static final Type<SlashPayload> TYPE = new Type<>(CenereMod.id("slash"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SlashPayload> CODEC = StreamCodec.unit(new SlashPayload());
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
