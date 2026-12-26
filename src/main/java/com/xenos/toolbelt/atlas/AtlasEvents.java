package com.xenos.toolbelt.atlas;

import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.loadout.Loadouts;
import com.xenos.toolbelt.net.AtlasPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The atlas on the server. Once a second, a player with the atlas equipped notes any structure they are
 * standing in or near, and the client is told what to draw whenever that changes.
 */
@EventBusSubscriber(modid = XenosToolbelt.MODID)
public final class AtlasEvents {
    /** Structures the atlas does not record (very common or tiny ones). Packs can edit the tag. */
    private static final TagKey<Structure> IGNORE = TagKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, "atlas_ignore"));
    /** Points around the player that are checked, so a structure is noticed a little before you are inside it. */
    private static final int[][] SAMPLES = {{0, 0}, {16, 0}, {-16, 0}, {0, 16}, {0, -16}};

    /** How far around the player (in chunks) land and sea are noted. */
    private static final int SCAN_RADIUS = 8;
    /** Chunks sent to the client: enough to cover the map (256 blocks each way) plus a margin. */
    private static final int SEND_RADIUS = 17;
    /** The client's window is re-sent once the player has moved this many chunks from where it was last centred. */
    private static final int RESEND_DISTANCE = 4;

    private record Sent(boolean enabled, ResourceLocation dimension, int chunkX, int chunkZ) {}

    private static final Map<UUID, Sent> LAST = new HashMap<>();

    private AtlasEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        boolean enabled = Loadouts.hasPassive(player, "atlas_and_compass");
        boolean found = enabled && discover(player);
        boolean seen = enabled && player.level().dimension() == Level.OVERWORLD && scanTerrain(player);

        ResourceLocation dimension = player.level().dimension().location();
        ChunkPos here = player.chunkPosition();
        Sent last = LAST.get(player.getUUID());
        boolean moved = last != null && (Math.abs(here.x - last.chunkX()) >= RESEND_DISTANCE || Math.abs(here.z - last.chunkZ()) >= RESEND_DISTANCE);
        if (found || seen || moved || last == null || last.enabled() != enabled || !last.dimension().equals(dimension)) {
            LAST.put(player.getUUID(), new Sent(enabled, dimension, here.x, here.z));
            send(player, enabled, dimension);
        }
    }

    /**
     * Notes land and sea in the loaded chunks around the player that the atlas has not seen yet. Only the
     * overworld: other dimensions have roofs and lava seas that would make a poor coastline.
     */
    private static boolean scanTerrain(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Atlas atlas = player.getData(XenosToolbelt.ATLAS.get());
        ChunkPos here = player.chunkPosition();
        boolean added = false;
        for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                int cx = here.x + dx;
                int cz = here.z + dz;
                if (atlas.hasTerrain(cx, cz)) continue;
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz); // null if not loaded: never forces world generation
                if (chunk == null) continue;
                atlas.putTerrain(cx, cz, Terrain.sample(chunk));
                added = true;
            }
        }
        return added;
    }

    private static boolean discover(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        StructureManager manager = level.structureManager();
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Atlas atlas = player.getData(XenosToolbelt.ATLAS.get());
        boolean found = false;
        for (int[] offset : SAMPLES) {
            BlockPos sample = player.blockPosition().offset(offset[0], 0, offset[1]);
            if (!level.isLoaded(sample) || !manager.hasAnyStructureAt(sample)) continue;
            for (Structure structure : manager.getAllStructuresAt(sample).keySet()) {
                ResourceLocation key = registry.getKey(structure);
                if (key == null || registry.wrapAsHolder(structure).is(IGNORE)) continue;
                StructureStart start = manager.getStructureAt(sample, structure);
                if (!start.isValid()) continue;
                BlockPos centre = start.getBoundingBox().getCenter();
                AtlasCategory category = AtlasCategory.of(key);
                if (atlas.add(new Atlas.Entry(key, category.ordinal(), centre.getX(), centre.getZ(), level.dimension().location()))) {
                    found = true;
                    player.displayClientMessage(Component.translatable("msg.xenostoolbelt.atlas.marked", Component.translatable(category.langKey())), true);
                }
            }
        }
        return found;
    }

    private static void send(ServerPlayer player, boolean enabled, ResourceLocation dimension) {
        List<AtlasPayload.Mark> marks = new ArrayList<>();
        List<Long> terrain = List.of();
        if (enabled) {
            if (dimension.equals(Level.OVERWORLD.location())) {
                ChunkPos here = player.chunkPosition();
                terrain = player.getData(XenosToolbelt.ATLAS.get()).terrainNear(here.x, here.z, SEND_RADIUS);
            }
            for (Atlas.Entry e : player.getData(XenosToolbelt.ATLAS.get()).entries()) {
                if (e.dimension().equals(dimension)) marks.add(new AtlasPayload.Mark(e.category(), e.x(), e.z()));
            }
        }
        PacketDistributor.sendToPlayer(player, new AtlasPayload(enabled, dimension, marks, terrain));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
    }
}
