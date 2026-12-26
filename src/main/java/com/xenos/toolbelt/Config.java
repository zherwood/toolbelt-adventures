package com.xenos.toolbelt;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec;

/** config/xenostoolbelt-common.toml */
public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue PASSIVE_SLOTS;
    public static final ModConfigSpec.IntValue ABILITY_SLOTS;
    public static final ModConfigSpec.ConfigValue<String> CURRENCY;
    public static final ModConfigSpec.IntValue CAMP_LIGHT_THRESHOLD;
    public static final ModConfigSpec.IntValue EXTRA_PIECES;
    public static final ModConfigSpec.IntValue MAKE_CAMP_SECONDS;
    public static final ModConfigSpec.IntValue LOCKOUT_SECONDS;
    public static final ModConfigSpec.IntValue CAMP_SPACING;
    public static final ModConfigSpec.IntValue TENTS_PER_CAMP;
    public static final ModConfigSpec.BooleanValue OTHER_DIMENSIONS;
    public static final ModConfigSpec.IntValue PROTECTION_DROP_SECONDS;
    public static final ModConfigSpec.IntValue STAKE_DAMAGE;
    public static final ModConfigSpec.IntValue STAKE_DURABILITY;
    public static final ModConfigSpec.BooleanValue STAKES_HURT_PLAYERS;
    public static final ModConfigSpec.DoubleValue QUIVER_REFUND_CHANCE;
    public static final ModConfigSpec.DoubleValue COIN_PURSE_BONUS;
    public static final ModConfigSpec.DoubleValue WATERSKIN_SAVING;
    public static final ModConfigSpec.BooleanValue GUIDE_BOOK_ON_JOIN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("loadout");
        PASSIVE_SLOTS = b.comment("How many passive gear pieces can be equipped at once.")
                .defineInRange("passiveSlots", 3, 1, 8);
        ABILITY_SLOTS = b.comment("How many ability tools can be equipped at once (they all share the one ability key).")
                .defineInRange("abilitySlots", 1, 1, 4);
        CURRENCY = b.comment("Item spent as currency when unlocking gear.")
                .define("currencyItem", "minecraft:emerald");
        b.pop();

        b.push("guide");
        GUIDE_BOOK_ON_JOIN = b.comment("Give each player the guide book the first time they join. They can always get a copy with /toolbelt guide or at a tent.")
                .define("giveBookOnFirstJoin", true);
        b.pop();

        b.push("camp");
        CAMP_LIGHT_THRESHOLD = b.comment("The camp covers every block the campfire's light reaches at or above this level (15 at the fire, one less per block).",
                        "8 is about a 7-block diamond around a campfire; a soul campfire gives a much smaller camp.")
                .defineInRange("lightThreshold", 8, 1, 14);
        EXTRA_PIECES = b.comment("Camp pieces needed inside the firelight besides the tent (barrel, chest, crafting or cooking station, lantern, banner, bed...).",
                        "Which blocks count is the block tag xenostoolbelt:camp_pieces.")
                .defineInRange("extraPieces", 1, 0, 10);
        MAKE_CAMP_SECONDS = b.comment("How long you must stand still at the fire to make camp.")
                .defineInRange("makeCampSeconds", 10, 1, 120);
        LOCKOUT_SECONDS = b.comment("After returning to a camp, dying again within this many seconds sends you to your normal spawn.")
                .defineInRange("respawnLockoutSeconds", 60, 0, 3600);
        CAMP_SPACING = b.comment("Camps must be at least this many blocks apart.")
                .defineInRange("campSpacing", 32, 0, 512);
        TENTS_PER_CAMP = b.comment("How many tents count toward one camp.")
                .defineInRange("tentsPerCamp", 8, 1, 64);
        OTHER_DIMENSIONS = b.comment("Allow camps in the Nether and End. There, a camp also needs a lodestone inside the firelight.")
                .define("otherDimensions", false);
        PROTECTION_DROP_SECONDS = b.comment("Attacking a mob from inside a camp drops your protection for this many seconds.")
                .defineInRange("protectionDropSeconds", 10, 0, 300);
        STAKE_DAMAGE = b.comment("Damage a stake does to a hostile mob each time it hurts it (2 = one heart).")
                .defineInRange("stakeDamage", 4, 1, 100);
        STAKE_DURABILITY = b.comment("About how many times a stake can hurt something before it breaks.")
                .defineInRange("stakeDurability", 20, 1, 1000);
        STAKES_HURT_PLAYERS = b.comment("If true, stakes also hurt players who are not in the party of the player who placed them.")
                .define("stakesHurtPlayers", false);
        b.pop();

        b.push("gear");
        QUIVER_REFUND_CHANCE = b.comment("Quiver: chance that an arrow you shoot comes straight back to your pack.")
                .defineInRange("quiverRefundChance", 0.35, 0.0, 1.0);
        COIN_PURSE_BONUS = b.comment("Coin purse: extra currency on trades that pay you in currency, as a fraction (0.1 = 10%).")
                .defineInRange("coinPurseBonus", 0.1, 0.0, 10.0);
        WATERSKIN_SAVING = b.comment("Waterskin: the share of hunger drain (exhaustion) that is saved.")
                .defineInRange("waterskinSaving", 0.25, 0.0, 1.0);
        b.pop();
        SPEC = b.build();
    }

    private Config() {}

    public static Item currencyItem() {
        ResourceLocation id = ResourceLocation.tryParse(CURRENCY.get());
        return id == null ? Items.EMERALD : BuiltInRegistries.ITEM.getOptional(id).orElse(Items.EMERALD);
    }
}
