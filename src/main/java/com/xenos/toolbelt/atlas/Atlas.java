package com.xenos.toolbelt.atlas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The structures a player has found with the atlas equipped. Kept on the player, across death. */
public final class Atlas {
    /** One place: what it is, where its centre is, and in which dimension. */
    public record Entry(ResourceLocation structure, int category, int x, int z, ResourceLocation dimension) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("structure").forGetter(Entry::structure),
                Codec.INT.fieldOf("category").forGetter(Entry::category),
                Codec.INT.fieldOf("x").forGetter(Entry::x),
                Codec.INT.fieldOf("z").forGetter(Entry::z),
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(Entry::dimension)
        ).apply(i, Entry::new));
    }

    private static final Codec<Atlas> FULL = RecordCodecBuilder.create(i -> i.group(
            Entry.CODEC.listOf().optionalFieldOf("places", List.of()).forGetter(a -> a.entries),
            Codec.LONG.listOf().optionalFieldOf("terrain", List.of()).forGetter(Atlas::packedTerrain)
    ).apply(i, Atlas::new));
    /** 0.6.0 saved just the list of places; those saves still load. */
    private static final Codec<Atlas> PLACES_ONLY = Entry.CODEC.listOf().xmap(list -> new Atlas(list, List.of()), a -> a.entries);
    public static final Codec<Atlas> CODEC = Codec.withAlternative(FULL, PLACES_ONLY);

    private final List<Entry> entries = new ArrayList<>();
    /** chunk key (see {@link Terrain#key}) to its 16 water bits; a chunk that is absent has not been seen. */
    private final Long2IntOpenHashMap terrain = new Long2IntOpenHashMap();

    public Atlas() {}

    private Atlas(List<Entry> entries, List<Long> packed) {
        this.entries.addAll(entries);
        for (long p : packed) terrain.put(Terrain.keyOf(p), Terrain.waterOf(p));
    }

    private List<Long> packedTerrain() {
        List<Long> out = new ArrayList<>(terrain.size());
        terrain.long2IntEntrySet().forEach(e -> out.add(Terrain.pack(e.getLongKey(), e.getIntValue())));
        return out;
    }

    public boolean hasTerrain(int chunkX, int chunkZ) { return terrain.containsKey(Terrain.key(chunkX, chunkZ)); }

    public void putTerrain(int chunkX, int chunkZ, int water) { terrain.put(Terrain.key(chunkX, chunkZ), water); }

    /** The remembered chunks within {@code radius} chunks of a chunk, packed for sending. */
    public List<Long> terrainNear(int chunkX, int chunkZ, int radius) {
        List<Long> out = new ArrayList<>();
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                long key = Terrain.key(chunkX + dx, chunkZ + dz);
                if (terrain.containsKey(key)) out.add(Terrain.pack(key, terrain.get(key)));
            }
        }
        return out;
    }

    public List<Entry> entries() { return Collections.unmodifiableList(entries); }

    /** @return true if it was new */
    public boolean add(Entry entry) {
        if (entries.contains(entry)) return false;
        entries.add(entry);
        return true;
    }
}
