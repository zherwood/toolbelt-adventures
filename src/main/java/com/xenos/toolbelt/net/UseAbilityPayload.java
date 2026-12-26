package com.xenos.toolbelt.net;

import com.xenos.toolbelt.XenosToolbelt;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent by the client when the ability key is pressed. It carries nothing: the server knows what is equipped. */
public record UseAbilityPayload() implements CustomPacketPayload {
    public static final Type<UseAbilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, "use_ability"));
    public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, UseAbilityPayload> CODEC =
            StreamCodec.unit(new UseAbilityPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
