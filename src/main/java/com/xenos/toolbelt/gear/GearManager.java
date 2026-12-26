package com.xenos.toolbelt.gear;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.xenos.toolbelt.XenosToolbelt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/** Loads every gear definition from data packs (data/&lt;ns&gt;/xenos_gear/*.json) on world load and /reload. */
public final class GearManager extends SimpleJsonResourceReloadListener {
    // GSON must come before INSTANCE: static fields are set in order, and the constructor below needs it.
    private static final Gson GSON = new GsonBuilder().create();
    public static final GearManager INSTANCE = new GearManager();

    private volatile Map<ResourceLocation, Gear> gear = Map.of();

    private GearManager() {
        super(GSON, "xenos_gear");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Gear> loaded = new TreeMap<>();
        files.forEach((id, json) -> Gear.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(err -> XenosToolbelt.LOG.error("Bad gear definition {}: {}", id, err))
                .ifPresent(g -> loaded.put(id, g.withId(id))));
        gear = loaded;
        XenosToolbelt.LOG.info("Loaded {} gear definitions", loaded.size());
    }

    public Gear get(ResourceLocation id) { return id == null ? null : gear.get(id); }

    public Collection<Gear> all() { return gear.values(); }

    public Collection<ResourceLocation> ids() { return gear.keySet(); }

    /**
     * Finds gear by an id typed by a person. A bare "grappling_hook" arrives from the command parser as
     * minecraft:grappling_hook, so that namespace falls back to this mod's.
     */
    public Gear find(ResourceLocation typed) {
        Gear g = gear.get(typed);
        if (g == null && typed.getNamespace().equals("minecraft")) g = gear.get(ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, typed.getPath()));
        return g;
    }
}
