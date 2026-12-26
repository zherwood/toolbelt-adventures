package com.xenos.toolbelt.net;

import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.ability.Abilities;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Network {
    private static final String VERSION = "1";

    private Network() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(XenosToolbelt.MODID).versioned(VERSION);
        registrar.playToServer(UseAbilityPayload.TYPE, UseAbilityPayload.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                        Abilities.use(player);
                    }
                }));
        registrar.playToClient(AtlasPayload.TYPE, AtlasPayload.CODEC, (payload, context) ->
                context.enqueueWork(() -> ClientAtlas.set(payload)));
    }
}
