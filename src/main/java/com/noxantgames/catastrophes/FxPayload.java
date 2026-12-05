package com.noxantgames.catastrophes;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Serveur -> client : "lance l'effet visuel <kind> ici". kind -1 = tout arrêter. */
public record FxPayload(int kind, int lvl, int x, int y, int z, double dx, double dz, long seed) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FxPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("catastrophes", "fx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FxPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeInt(p.kind); buf.writeInt(p.lvl);
                buf.writeInt(p.x); buf.writeInt(p.y); buf.writeInt(p.z);
                buf.writeDouble(p.dx); buf.writeDouble(p.dz); buf.writeLong(p.seed);
            },
            buf -> new FxPayload(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
                    buf.readDouble(), buf.readDouble(), buf.readLong()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
