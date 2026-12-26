package com.xenos.toolbelt;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Blocks that count as camp pieces when inside the campfire's light. Packs can add to it. */
    public static final TagKey<Block> CAMP_PIECES = block("camp_pieces");
    public static final TagKey<Block> TENTS = block("tents");
    /** Crops the seed pouch replants when you break them fully grown. Packs can add modded crops. */
    public static final TagKey<Block> REPLANTABLE = block("replantable_crops");
    /** Mobs the safe zone leaves alone: they can enter and hurt as usual. Bosses (c:bosses) are exempt too. */
    public static final TagKey<EntityType<?>> CAMP_EXEMPT =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, "camp_exempt"));

    private ModTags() {}

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, name));
    }
}
