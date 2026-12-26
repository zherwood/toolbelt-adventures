package com.xenos.toolbelt.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;

import java.util.List;

/** What it costs to unlock a piece of gear: some currency, some materials, or both. */
public record Unlock(int currency, List<Cost> items) {
    public static final Unlock FREE = new Unlock(0, List.of());

    public record Cost(Item item, int count) {
        public static final Codec<Cost> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Cost::item),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Cost::count)
        ).apply(i, Cost::new));
    }

    public static final Codec<Unlock> CODEC = RecordCodecBuilder.create(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("currency", 0).forGetter(Unlock::currency),
            Cost.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(Unlock::items)
    ).apply(i, Unlock::new));

    public boolean isFree() { return currency <= 0 && items.isEmpty(); }
}
