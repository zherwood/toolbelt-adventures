package com.xenos.toolbelt.gear;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum GearKind implements StringRepresentable {
    /** Always on while equipped. */
    PASSIVE("passive"),
    /** Fired with the ability key; has charges and a cooldown. */
    ABILITY("ability");

    public static final Codec<GearKind> CODEC = StringRepresentable.fromEnum(GearKind::values);
    private final String name;

    GearKind(String name) { this.name = name; }

    @Override
    public String getSerializedName() { return name; }
}
