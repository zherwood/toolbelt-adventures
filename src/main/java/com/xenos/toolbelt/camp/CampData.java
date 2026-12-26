package com.xenos.toolbelt.camp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The camps and tents of one dimension, saved with the world. */
public final class CampData extends SavedData {
    private static final String NAME = "xenostoolbelt_camps";

    private final Map<BlockPos, Camp> camps = new LinkedHashMap<>();
    /** In the order they were placed, so "the first N tents" is stable. */
    private final Map<BlockPos, TentRecord> tents = new LinkedHashMap<>();
    /** Who placed each stake, so they can spare the placer's party. */
    private final Map<BlockPos, TentRecord> stakes = new LinkedHashMap<>();

    public static CampData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(CampData::new, CampData::load), NAME);
    }

    public List<Camp> camps() { return new ArrayList<>(camps.values()); }

    public Camp camp(BlockPos fire) { return camps.get(fire); }

    public void addCamp(Camp camp) {
        camps.put(camp.fire(), camp);
        setDirty();
    }

    public void removeCamp(BlockPos fire) {
        if (camps.remove(fire) != null) setDirty();
    }

    public Map<BlockPos, TentRecord> tents() { return java.util.Collections.unmodifiableMap(tents); }

    public void addTent(BlockPos pos, UUID owner, String ownerName) {
        tents.put(pos.immutable(), new TentRecord(owner, ownerName));
        setDirty();
    }

    public void removeTent(BlockPos pos) {
        if (tents.remove(pos) != null) setDirty();
    }

    public TentRecord stake(BlockPos pos) { return stakes.get(pos); }

    public void addStake(BlockPos pos, UUID owner, String ownerName) {
        stakes.put(pos.immutable(), new TentRecord(owner, ownerName));
        setDirty();
    }

    public void removeStake(BlockPos pos) {
        if (stakes.remove(pos) != null) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag campList = new ListTag();
        for (Camp c : camps.values()) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", c.fire().asLong());
            t.putUUID("owner", c.owner());
            t.putString("name", c.ownerName());
            t.putLong("created", c.created());
            campList.add(t);
        }
        tag.put("camps", campList);
        ListTag tentList = new ListTag();
        for (Map.Entry<BlockPos, TentRecord> e : tents.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", e.getKey().asLong());
            t.putUUID("owner", e.getValue().owner());
            t.putString("name", e.getValue().ownerName());
            tentList.add(t);
        }
        tag.put("tents", tentList);
        ListTag stakeList = new ListTag();
        for (Map.Entry<BlockPos, TentRecord> e : stakes.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", e.getKey().asLong());
            t.putUUID("owner", e.getValue().owner());
            t.putString("name", e.getValue().ownerName());
            stakeList.add(t);
        }
        tag.put("stakes", stakeList);
        return tag;
    }

    private static CampData load(CompoundTag tag, HolderLookup.Provider registries) {
        CampData data = new CampData();
        for (Tag raw : tag.getList("camps", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            BlockPos pos = BlockPos.of(t.getLong("pos"));
            data.camps.put(pos, new Camp(pos, t.getUUID("owner"), t.getString("name"), t.getLong("created")));
        }
        for (Tag raw : tag.getList("tents", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            data.tents.put(BlockPos.of(t.getLong("pos")), new TentRecord(t.getUUID("owner"), t.getString("name")));
        }
        for (Tag raw : tag.getList("stakes", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            data.stakes.put(BlockPos.of(t.getLong("pos")), new TentRecord(t.getUUID("owner"), t.getString("name")));
        }
        return data;
    }
}
