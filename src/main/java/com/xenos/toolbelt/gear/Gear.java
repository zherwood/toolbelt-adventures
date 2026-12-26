package com.xenos.toolbelt.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;

/**
 * One piece of gear, read from data/&lt;namespace&gt;/xenos_gear/&lt;name&gt;.json.
 *
 * @param id              the file's resource location (set when loaded)
 * @param kind            passive or ability
 * @param effect          the id of the code that implements it; defaults to the file name
 * @param icon            the item shown for it in menus
 * @param charges         uses before it must be refilled at a camp (abilities)
 * @param cooldownSeconds wait between uses (abilities)
 * @param range           effect distance or radius in blocks, as the effect defines it
 * @param unlock          what it costs to unlock; free for starter gear
 * @param starter         granted to every player automatically
 */
public record Gear(ResourceLocation id, GearKind kind, String effect, Item icon, int charges,
                   int cooldownSeconds, int range, Unlock unlock, boolean starter) {

    public static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
            GearKind.CODEC.fieldOf("kind").forGetter(Gear::kind),
            Codec.STRING.optionalFieldOf("effect", "").forGetter(Gear::effect),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("icon").forGetter(Gear::icon),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("charges", 0).forGetter(Gear::charges),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("cooldown_seconds", 0).forGetter(Gear::cooldownSeconds),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("range", 0).forGetter(Gear::range),
            Unlock.CODEC.optionalFieldOf("unlock", Unlock.FREE).forGetter(Gear::unlock),
            Codec.BOOL.optionalFieldOf("starter", false).forGetter(Gear::starter)
    ).apply(i, (kind, effect, icon, charges, cd, range, unlock, starter) ->
            new Gear(null, kind, effect, icon, charges, cd, range, unlock, starter)));

    /** Fills in the id, and the effect id if the file left it out. */
    Gear withId(ResourceLocation id) {
        return new Gear(id, kind, effect.isEmpty() ? id.getPath() : effect, icon, charges, cooldownSeconds, range, unlock, starter);
    }

    public boolean isAbility() { return kind == GearKind.ABILITY; }

    public Component name() { return Component.translatable("gear." + id.getNamespace() + "." + id.getPath()); }

    public Component description() { return Component.translatable("gear." + id.getNamespace() + "." + id.getPath() + ".desc"); }
}
