package com.xenos.toolbelt.atlas;

import net.minecraft.resources.ResourceLocation;

/** The kinds of place the atlas draws. Each has its own little symbol; the order is sent over the network, so only add at the end. */
public enum AtlasCategory {
    VILLAGE("village"), OUTPOST("outpost"), MANSION("mansion"), SEA("sea"), TEMPLE("temple"),
    FORT("fort"), DEEP("deep"), OTHER("other");

    private final String id;

    AtlasCategory(String id) { this.id = id; }

    public String langKey() { return "atlas.xenostoolbelt.cat." + id; }

    public static AtlasCategory of(ResourceLocation structure) {
        String p = structure.getPath();
        if (p.contains("village")) return VILLAGE;
        if (p.contains("pillager_outpost")) return OUTPOST;
        if (p.contains("mansion")) return MANSION;
        if (p.contains("monument") || p.contains("ocean_ruin") || p.contains("shipwreck")) return SEA;
        if (p.contains("pyramid") || p.contains("jungle_temple") || p.contains("igloo") || p.contains("swamp_hut")) return TEMPLE;
        if (p.contains("stronghold") || p.contains("fortress") || p.contains("bastion") || p.contains("end_city")) return FORT;
        if (p.contains("ancient_city") || p.contains("trial_chambers")) return DEEP;
        return OTHER;
    }

    public static AtlasCategory byIndex(int i) {
        AtlasCategory[] all = values();
        return i >= 0 && i < all.length ? all[i] : OTHER;
    }
}
