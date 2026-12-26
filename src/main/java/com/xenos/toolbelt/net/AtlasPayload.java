package com.xenos.toolbelt.net;

import com.xenos.toolbelt.XenosToolbelt;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Sent to a player: whether their atlas is equipped, and the places to draw in the dimension they are in.
 * Also the remembered terrain around them, as packed chunks (see Terrain). Only places and land, never mobs or players.
 */
public record AtlasPayload(boolean enabled, ResourceLocation dimension, List<Mark> marks, List<Long> terrain) implements CustomPacketPayload {
    public record Mark(int category, int x, int z) {
        public static final StreamCodec<io.netty.buffer.ByteBuf, Mark> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Mark::category,
                ByteBufCodecs.VAR_INT, Mark::x,
                ByteBufCodecs.VAR_INT, Mark::z,
                Mark::new);
    }

    public static final Type<AtlasPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, "atlas"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AtlasPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, AtlasPayload::enabled,
            ResourceLocation.STREAM_CODEC, AtlasPayload::dimension,
            Mark.CODEC.apply(ByteBufCodecs.list()), AtlasPayload::marks,
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), AtlasPayload::terrain,
            AtlasPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
