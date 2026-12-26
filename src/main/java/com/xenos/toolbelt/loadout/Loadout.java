package com.xenos.toolbelt.loadout;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.gear.Gear;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A player's gear. Lives on the player as a data attachment (not an item), so it can't be swapped around
 * by carrying several belts. "Owned" and "equipped" are separate: owning is permanent, equipping is
 * limited by slots.
 */
public final class Loadout {
    public static final Codec<Loadout> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.listOf().optionalFieldOf("owned", List.of()).forGetter(l -> List.copyOf(l.owned)),
            ResourceLocation.CODEC.listOf().optionalFieldOf("passives", List.of()).forGetter(l -> l.passives),
            ResourceLocation.CODEC.listOf().optionalFieldOf("abilities", List.of()).forGetter(l -> l.abilities),
            ResourceLocation.CODEC.listOf().optionalFieldOf("starters_given", List.of()).forGetter(l -> List.copyOf(l.startersGiven)),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("charges", Map.of()).forGetter(l -> l.charges),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG).optionalFieldOf("ready_at", Map.of()).forGetter(l -> l.readyAt),
            Codec.LONG.optionalFieldOf("camp_lock_until", 0L).forGetter(l -> l.campLockUntil),
            Codec.BOOL.optionalFieldOf("guide_given", false).forGetter(l -> l.guideGiven)
    ).apply(i, Loadout::new));

    public enum EquipResult { OK, NOT_OWNED, ALREADY, SLOTS_FULL }

    private final Set<ResourceLocation> owned = new LinkedHashSet<>();
    private final List<ResourceLocation> passives = new ArrayList<>();
    private final List<ResourceLocation> abilities = new ArrayList<>();
    private final Set<ResourceLocation> startersGiven = new LinkedHashSet<>();
    /** Charges left for gear that has been used since the last refill. A missing entry means full. */
    private final Map<ResourceLocation, Integer> charges = new HashMap<>();
    /** Game time at which gear can be used again. */
    private final Map<ResourceLocation, Long> readyAt = new HashMap<>();
    /** Game time until which the camp respawn is unavailable (set after returning to a camp). */
    private long campLockUntil;
    /** Whether the guide book has been handed out once. */
    private boolean guideGiven;

    public Loadout() {}

    private Loadout(List<ResourceLocation> owned, List<ResourceLocation> passives, List<ResourceLocation> abilities,
                    List<ResourceLocation> startersGiven, Map<ResourceLocation, Integer> charges,
                    Map<ResourceLocation, Long> readyAt, long campLockUntil, boolean guideGiven) {
        this.campLockUntil = campLockUntil;
        this.guideGiven = guideGiven;
        this.owned.addAll(owned);
        this.passives.addAll(passives);
        this.abilities.addAll(abilities);
        this.startersGiven.addAll(startersGiven);
        this.charges.putAll(charges);
        this.readyAt.putAll(readyAt);
    }

    // ---- owning ----

    public boolean owns(ResourceLocation id) { return owned.contains(id); }

    public Set<ResourceLocation> owned() { return java.util.Collections.unmodifiableSet(owned); }

    /** @return true if it was not owned before */
    public boolean grant(ResourceLocation id) { return owned.add(id); }

    /** Takes gear away (and unequips it). @return true if it was owned */
    public boolean revoke(ResourceLocation id) {
        unequip(id);
        return owned.remove(id);
    }

    /** Gives every starter piece the player has not been given before. Returns how many were new. */
    public int grantStarters(Iterable<Gear> catalog) {
        int n = 0;
        for (Gear g : catalog) {
            if (g.starter() && startersGiven.add(g.id())) {
                grant(g.id());
                equip(g); // starter gear starts equipped if there is room; changing it later is done at a camp
                n++;
            }
        }
        return n;
    }

    // ---- equipping ----

    public List<ResourceLocation> passives() { return java.util.Collections.unmodifiableList(passives); }

    public List<ResourceLocation> abilities() { return java.util.Collections.unmodifiableList(abilities); }

    public boolean isEquipped(ResourceLocation id) { return passives.contains(id) || abilities.contains(id); }

    public int slots(Gear g) { return g.isAbility() ? Config.ABILITY_SLOTS.get() : Config.PASSIVE_SLOTS.get(); }

    private List<ResourceLocation> list(Gear g) { return g.isAbility() ? abilities : passives; }

    public EquipResult equip(Gear g) {
        if (!owns(g.id())) return EquipResult.NOT_OWNED;
        List<ResourceLocation> list = list(g);
        if (list.contains(g.id())) return EquipResult.ALREADY;
        if (list.size() >= slots(g)) return EquipResult.SLOTS_FULL;
        list.add(g.id());
        return EquipResult.OK;
    }

    public boolean unequip(ResourceLocation id) {
        return passives.remove(id) | abilities.remove(id);
    }

    /** The ability the ability key fires: the first equipped one that still exists. */
    public ResourceLocation activeAbility() { return abilities.isEmpty() ? null : abilities.get(0); }

    // ---- charges and cooldowns ----

    public int chargesLeft(Gear g) { return charges.getOrDefault(g.id(), g.charges()); }

    public void spendCharge(Gear g) { charges.put(g.id(), Math.max(0, chargesLeft(g) - 1)); }

    public long readyAt(Gear g) { return readyAt.getOrDefault(g.id(), 0L); }

    public void startCooldown(Gear g, long gameTime) { readyAt.put(g.id(), gameTime + g.cooldownSeconds() * 20L); }

    /** Refills every charge. Called when resting at a camp. */
    public void refillCharges() { charges.clear(); }

    public void resetCooldowns() { readyAt.clear(); }

    public boolean guideGiven() { return guideGiven; }

    public void markGuideGiven() { guideGiven = true; }

    // ---- camp respawn lock-out ----

    public long campLockUntil() { return campLockUntil; }

    public void lockCamp(long untilGameTime) { campLockUntil = untilGameTime; }
}
