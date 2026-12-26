package com.xenos.toolbelt.net;

import com.xenos.toolbelt.atlas.Terrain;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** What the client was last told about its atlas. Plain data, so it is safe to load anywhere; only the HUD (client-only) reads it. */
public final class ClientAtlas {
    private static volatile boolean enabled;
    private static volatile ResourceLocation dimension;
    private static volatile List<AtlasPayload.Mark> marks = List.of();
    /** chunk key to its water bits, built from the last payload. Replaced as a whole, never edited. */
    private static volatile Long2IntOpenHashMap terrain = new Long2IntOpenHashMap();
    /** Bumped whenever the data is replaced, so the HUD knows to redraw its cached terrain. */
    private static volatile int version;

    private ClientAtlas() {}

    public static void set(AtlasPayload payload) {
        enabled = payload.enabled();
        dimension = payload.dimension();
        marks = List.copyOf(payload.marks());
        Long2IntOpenHashMap fresh = new Long2IntOpenHashMap(payload.terrain().size());
        for (long packed : payload.terrain()) fresh.put(Terrain.keyOf(packed), Terrain.waterOf(packed));
        terrain = fresh;
        version++;
    }

    public static void clear() {
        enabled = false;
        dimension = null;
        marks = List.of();
        terrain = new Long2IntOpenHashMap();
        version++;
    }

    public static int version() { return version; }

    public static boolean enabled() { return enabled; }

    public static ResourceLocation dimension() { return dimension; }

    public static List<AtlasPayload.Mark> marks() { return marks; }

    /** 0 = not explored, 1 = land, 2 = water, for the 4-block cell containing this block. */
    public static int terrainAt(int blockX, int blockZ) {
        Long2IntOpenHashMap t = terrain;
        long key = Terrain.key(blockX >> 4, blockZ >> 4);
        if (!t.containsKey(key)) return 0;
        return (t.get(key) & Terrain.bit(blockX, blockZ)) != 0 ? 2 : 1;
    }
}
