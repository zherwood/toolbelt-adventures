package com.xenos.toolbelt.passive;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.ModTags;
import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.camp.Tasks;
import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.gear.GearManager;
import com.xenos.toolbelt.loadout.Loadouts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The passives that work entirely on the server. A passive does something only while it is equipped.
 * (Pack frame and scales and ledger are not done yet; see {@link #IMPLEMENTED}. The atlas lives in the atlas package.)
 */
@EventBusSubscriber(modid = XenosToolbelt.MODID)
public final class PassiveEvents {
    /** Effect ids that do something. The loadout menu says so for the rest. */
    public static final Set<String> IMPLEMENTED = Set.of(
            "seed_pouch", "lantern_hitch", "quiver", "coin_purse", "waterskin", "weather_cloak", "muffled_boots",
            "atlas_and_compass");

    /** Seeds dropped by the broken crop need a moment to be picked up before they can be replanted. */
    private static final int REPLANT_DELAY = 12;

    private static final Map<UUID, Float> LAST_EXHAUSTION = new HashMap<>();

    private PassiveEvents() {}

    public static void clear() { LAST_EXHAUSTION.clear(); }

    public static void forget(UUID player) { LAST_EXHAUSTION.remove(player); }

    // ---- seed pouch ----

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        if (!state.is(ModTags.REPLANTABLE) || !isMature(state) || !Loadouts.hasPassive(player, "seed_pouch")) return;

        BlockPos pos = event.getPos().immutable();
        Item seed = state.getBlock().getCloneItemStack(level, pos, state).getItem();
        BlockState fresh = state.getBlock().defaultBlockState();
        Tasks.later(REPLANT_DELAY, () -> {
            if (player.hasDisconnected() || !level.getBlockState(pos).isAir() || !fresh.canSurvive(level, pos)) return;
            if (!player.isCreative() && takeOne(player, seed) == 0) return;
            level.setBlock(pos, fresh, 3);
        });
    }

    private static boolean isMature(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        for (Property<?> p : state.getProperties()) {
            if (p instanceof IntegerProperty ip && ip.getName().equals("age")) {
                return state.getValue(ip) == Collections.max(ip.getPossibleValues());
            }
        }
        return false;
    }

    private static int takeOne(ServerPlayer player, Item item) {
        return player.getInventory().clearOrCountMatchingItems(s -> s.is(item), 1, new SimpleContainer(0));
    }

    // ---- lantern hitch: hostile mobs can't spawn near you ----

    @SubscribeEvent
    public static void onSpawnCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || !(event.getEntity() instanceof Enemy)) return;
        ServerLevel level = event.getLevel().getLevel();
        for (ServerPlayer player : level.players()) {
            if (!Loadouts.hasPassive(player, "lantern_hitch")) continue;
            double range = hitchRange();
            if (player.distanceToSqr(event.getX(), event.getY(), event.getZ()) < range * range) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
                return;
            }
        }
    }

    private static double hitchRange() {
        for (Gear g : GearManager.INSTANCE.all()) if (g.effect().equals("lantern_hitch")) return Math.max(1, g.range());
        return 8;
    }

    // ---- quiver: some arrows come straight back ----

    @SubscribeEvent
    public static void onArrow(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk() || !(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof ServerPlayer player) || arrow.pickup != AbstractArrow.Pickup.ALLOWED) return;
        if (!Loadouts.hasPassive(player, "quiver") || player.getRandom().nextDouble() >= Config.QUIVER_REFUND_CHANCE.get()) return;
        ItemStack back = arrow.getPickupItemStackOrigin().copy();
        if (back.isEmpty()) return;
        back.setCount(1);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED; // it is already in the pack: the one in the world is just for show
        player.addItem(back);
    }

    // ---- coin purse: trades that pay you in currency pay a bit more ----

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Loadouts.hasPassive(player, "coin_purse")) return;
        ItemStack paid = event.getMerchantOffer().getResult();
        if (!paid.is(Config.currencyItem())) return;
        double extra = paid.getCount() * Config.COIN_PURSE_BONUS.get();
        int whole = (int) extra;
        if (player.getRandom().nextDouble() < extra - whole) whole++;
        if (whole > 0) player.addItem(new ItemStack(Config.currencyItem(), whole));
    }

    // ---- waterskin and weather cloak ----

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (player.getTicksFrozen() > 0 && Loadouts.hasPassive(player, "weather_cloak")) player.setTicksFrozen(0);

        var food = player.getFoodData();
        float now = food.getExhaustionLevel();
        Float before = LAST_EXHAUSTION.get(player.getUUID());
        if (before != null && now > before && Loadouts.hasPassive(player, "waterskin")) {
            now -= (now - before) * Config.WATERSKIN_SAVING.get().floatValue();
            food.setExhaustion(now);
        }
        LAST_EXHAUSTION.put(player.getUUID(), now);
    }

    // ---- muffled boots: no step vibrations, and mobs notice you a little later ----

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if (event.getCause() instanceof ServerPlayer player && event.getVanillaEvent().is(GameEvent.STEP.key())
                && Loadouts.hasPassive(player, "muffled_boots")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Loadouts.hasPassive(player, "muffled_boots")) {
            event.modifyVisibility(0.8);
        }
    }
}
