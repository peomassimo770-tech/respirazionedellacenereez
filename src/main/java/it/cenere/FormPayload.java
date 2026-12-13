package it.cenere;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FormPayload(int form) implements CustomPacketPayload {
    public static final Type<FormPayload> TYPE = new Type<>(CenereMod.id("form"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FormPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, FormPayload::form, FormPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
