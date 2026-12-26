package com.xenos.toolbelt;

import com.mojang.logging.LogUtils;
import com.xenos.toolbelt.ability.AbilityEffects;
import com.xenos.toolbelt.atlas.Atlas;
import com.xenos.toolbelt.block.ModBlocks;
import com.xenos.toolbelt.net.Network;
import com.xenos.toolbelt.loadout.Loadout;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.function.Supplier;

@Mod(XenosToolbelt.MODID)
public final class XenosToolbelt {
    public static final String MODID = "xenostoolbelt";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);

    /** The player's gear: what they own, what is equipped, charges and cooldowns. Kept across death. */
    public static final Supplier<AttachmentType<Loadout>> LOADOUT = ATTACHMENTS.register("loadout",
            () -> AttachmentType.builder(() -> new Loadout()).serialize(Loadout.CODEC).copyOnDeath().build());

    /** The structures the player has found with their atlas. Kept across death. */
    public static final Supplier<AttachmentType<Atlas>> ATLAS = ATTACHMENTS.register("atlas",
            () -> AttachmentType.builder(() -> new Atlas()).serialize(Atlas.CODEC).copyOnDeath().build());

    public XenosToolbelt(IEventBus modBus, ModContainer container) {
        ATTACHMENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.ITEMS.register(modBus);
        modBus.addListener(ModBlocks::addToCreativeTabs);
        modBus.addListener(Network::register);
        AbilityEffects.registerAll();
        // The key binding lives in client-only classes, so they are only touched on a client.
        if (FMLEnvironment.dist == Dist.CLIENT) com.xenos.toolbelt.client.ClientSetup.init(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}
