package com.noxantgames.catastrophes;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> serveur, envoyé par le menu de la Cataclysm Wand. action: 0 = lancer, 1 = tout arrêter, 2 = destruction (lvl 1/0). */
public record WandPayload(int action, int kind, int lvl) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WandPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("catastrophes", "wand"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WandPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeInt(p.action); buf.writeInt(p.kind); buf.writeInt(p.lvl); },
            buf -> new WandPayload(buf.readInt(), buf.readInt(), buf.readInt()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
