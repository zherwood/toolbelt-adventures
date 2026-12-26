package com.xenos.toolbelt.block;

import com.xenos.toolbelt.XenosToolbelt;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(XenosToolbelt.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(XenosToolbelt.MODID);

    /** One tent block per dye colour: tent_white, tent_orange, ... */
    public static final Map<DyeColor, DeferredBlock<TentBlock>> TENTS = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, DeferredItem<? extends Item>> TENT_ITEMS = new EnumMap<>(DyeColor.class);

    public static final DeferredBlock<StakesBlock> STAKES = BLOCKS.register("stakes", () -> new StakesBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.3F)
                    .sound(SoundType.BAMBOO)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<? extends Item> STAKES_ITEM = ITEMS.registerSimpleBlockItem(STAKES);

    static {
        for (DyeColor color : DyeColor.values()) {
            DeferredBlock<TentBlock> block = BLOCKS.register("tent_" + color.getName(), () -> new TentBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(color)
                            .strength(0.8F)
                            .sound(SoundType.WOOL)
                            .noOcclusion()
                            .pushReaction(PushReaction.DESTROY)));
            TENTS.put(color, block);
            TENT_ITEMS.put(color, ITEMS.registerSimpleBlockItem(block));
        }
    }

    private ModBlocks() {}

    public static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            TENT_ITEMS.values().forEach(item -> event.accept(item.get()));
            event.accept(STAKES_ITEM.get());
        }
    }
}
