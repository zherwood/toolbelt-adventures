package com.xenos.toolbelt.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.net.ClientAtlas;
import com.xenos.toolbelt.net.UseAbilityPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client-only: the ability key and the atlas HUD. This class is only loaded on a client (see XenosToolbelt). */
public final class ClientSetup {
    public static final KeyMapping ABILITY_KEY = new KeyMapping(
            "key.xenostoolbelt.ability", InputConstants.KEY_R, "key.categories.xenostoolbelt");

    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(ABILITY_KEY));
        modBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(XenosToolbelt.MODID, "atlas"), AtlasHud::render));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientAtlas.clear());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            // consumeClick() is only true for presses with no screen open; drain it so presses don't pile up.
            while (ABILITY_KEY.consumeClick()) {
                if (mc.player != null && mc.getConnection() != null) PacketDistributor.sendToServer(new UseAbilityPayload());
            }
        });
    }
}
