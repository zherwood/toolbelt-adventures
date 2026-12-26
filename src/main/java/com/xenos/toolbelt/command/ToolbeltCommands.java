package com.xenos.toolbelt.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.ability.Abilities;
import com.xenos.toolbelt.camp.Camp;
import com.xenos.toolbelt.camp.CampEval;
import com.xenos.toolbelt.camp.CampManager;
import com.xenos.toolbelt.camp.CampState;
import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.gear.GearManager;
import com.xenos.toolbelt.loadout.Loadout;
import com.xenos.toolbelt.loadout.Loadouts;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.CampfireBlock;
import java.util.Optional;

import java.util.ArrayList;
import java.util.List;

/**
 * /ability for everyone; /toolbelt for looking at the loadout (everyone) and for testing (operators).
 * The operator commands skip the camp rule, so gear can be tried out before camps exist.
 */
public final class ToolbeltCommands {
    private ToolbeltCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("ability").executes(c -> {
            Abilities.use(c.getSource().getPlayerOrException());
            return 1;
        }));

        d.register(Commands.literal("toolbelt")
                .then(Commands.literal("guide").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    com.xenos.toolbelt.guide.Guide.give(p);
                    p.displayClientMessage(Component.translatable("msg.xenostoolbelt.guide.given"), true);
                    return 1;
                }))
                .then(Commands.literal("list").executes(c -> list(c.getSource().getPlayerOrException())))
                .then(Commands.literal("info").executes(c -> info(c.getSource().getPlayerOrException())))
                .then(Commands.literal("give").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("all").executes(c -> give(c, null)))
                        .then(gearArg().executes(ToolbeltCommands::giveOne)))
                .then(Commands.literal("take").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("all").executes(c -> take(c, null)))
                        .then(gearArg().executes(ToolbeltCommands::takeOne)))
                .then(Commands.literal("equip").requires(s -> s.hasPermission(2))
                        .then(gearArg().executes(c -> equip(c, gear(c)))))
                .then(Commands.literal("unequip").requires(s -> s.hasPermission(2))
                        .then(gearArg().executes(c -> unequip(c, gear(c)))))
                .then(Commands.literal("refill").requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            Loadouts.of(c.getSource().getPlayerOrException()).refillCharges();
                            return reply(c, "msg.xenostoolbelt.refilled");
                        }))
                .then(Commands.literal("camp")
                        .then(Commands.literal("info").executes(c -> campInfo(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("show").executes(c -> campShow(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("force").requires(s -> s.hasPermission(2))
                                .executes(c -> campForce(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("end").requires(s -> s.hasPermission(2))
                                .executes(c -> campEnd(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("unlock").requires(s -> s.hasPermission(2))
                                .executes(c -> {
                                    Loadouts.of(c.getSource().getPlayerOrException()).lockCamp(0);
                                    return reply(c, "msg.xenostoolbelt.camp_unlocked");
                                })))
                .then(Commands.literal("resetcooldowns").requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            Loadouts.of(c.getSource().getPlayerOrException()).resetCooldowns();
                            return reply(c, "msg.xenostoolbelt.cooldowns_reset");
                        })));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> gearArg() {
        return Commands.argument("gear", ResourceLocationArgument.id())
                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(GearManager.INSTANCE.ids(), b));
    }

    /** The gear named in the command, or an error message and null. */
    private static Gear gear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ResourceLocation typed = ResourceLocationArgument.getId(c, "gear");
        Gear g = GearManager.INSTANCE.find(typed);
        if (g == null) c.getSource().sendFailure(Component.translatable("msg.xenostoolbelt.unknown_gear", typed.toString()));
        return g;
    }

    private static int reply(CommandContext<CommandSourceStack> c, String key, Object... args) {
        c.getSource().sendSuccess(() -> Component.translatable(key, args), false);
        return 1;
    }

    private static int give(CommandContext<CommandSourceStack> c, Gear g) throws CommandSyntaxException {
        Loadout l = Loadouts.of(c.getSource().getPlayerOrException());
        List<Gear> targets = g == null ? new ArrayList<>(GearManager.INSTANCE.all()) : List.of(g);
        int n = 0;
        for (Gear t : targets) if (l.grant(t.id())) n++;
        return reply(c, "msg.xenostoolbelt.given", n);
    }

    private static int take(CommandContext<CommandSourceStack> c, Gear g) throws CommandSyntaxException {
        Loadout l = Loadouts.of(c.getSource().getPlayerOrException());
        List<ResourceLocation> targets = g == null ? new ArrayList<>(l.owned()) : List.of(g.id());
        int n = 0;
        for (ResourceLocation id : targets) if (l.revoke(id)) n++;
        return reply(c, "msg.xenostoolbelt.taken", n);
    }

    private static int giveOne(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Gear g = gear(c);
        return g == null ? 0 : give(c, g);
    }

    private static int takeOne(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Gear g = gear(c);
        return g == null ? 0 : take(c, g);
    }

    private static int equip(CommandContext<CommandSourceStack> c, Gear g) throws CommandSyntaxException {
        if (g == null) return 0;
        Loadout l = Loadouts.of(c.getSource().getPlayerOrException());
        Loadout.EquipResult r = l.equip(g);
        return switch (r) {
            case OK -> reply(c, "msg.xenostoolbelt.equipped", g.name());
            case NOT_OWNED -> fail(c, "msg.xenostoolbelt.not_owned", g.name());
            case ALREADY -> fail(c, "msg.xenostoolbelt.already_equipped", g.name());
            case SLOTS_FULL -> fail(c, "msg.xenostoolbelt.slots_full", g.name());
        };
    }

    private static int unequip(CommandContext<CommandSourceStack> c, Gear g) throws CommandSyntaxException {
        if (g == null) return 0;
        Loadout l = Loadouts.of(c.getSource().getPlayerOrException());
        return l.unequip(g.id()) ? reply(c, "msg.xenostoolbelt.unequipped", g.name())
                : fail(c, "msg.xenostoolbelt.not_equipped", g.name());
    }

    private static int fail(CommandContext<CommandSourceStack> c, String key, Object... args) {
        c.getSource().sendFailure(Component.translatable(key, args));
        return 0;
    }

    private static int list(ServerPlayer p) {
        Loadout l = Loadouts.of(p);
        p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.list_header", GearManager.INSTANCE.all().size()));
        for (Gear g : GearManager.INSTANCE.all()) {
            String mark = l.isEquipped(g.id()) ? "[x] " : l.owns(g.id()) ? "[o] " : "[ ] ";
            String kind = g.isAbility() ? "ability " : "passive ";
            p.sendSystemMessage(Component.literal(mark + kind).append(g.name())
                    .append(Component.literal(" (" + g.id().getPath() + ")")));
        }
        return 1;
    }

    private static int info(ServerPlayer p) {
        Loadout l = Loadouts.of(p);
        long now = p.level().getGameTime();
        p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.info_header",
                l.passives().size(), com.xenos.toolbelt.Config.PASSIVE_SLOTS.get(),
                l.abilities().size(), com.xenos.toolbelt.Config.ABILITY_SLOTS.get()));
        for (ResourceLocation id : l.abilities()) {
            Gear g = GearManager.INSTANCE.get(id);
            if (g == null) continue;
            long wait = Math.max(0, (l.readyAt(g) - now + 19) / 20);
            p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.info_ability", g.name(), l.chargesLeft(g), g.charges(), wait));
        }
        for (ResourceLocation id : l.passives()) {
            Gear g = GearManager.INSTANCE.get(id);
            if (g != null) p.sendSystemMessage(Component.literal("- ").append(g.name()));
        }
        return 1;
    }

    // ---- camp debugging ----

    private static ServerLevel levelOf(ServerPlayer p) { return p.serverLevel(); }

    private static int campInfo(ServerPlayer p) {
        ServerLevel level = levelOf(p);
        Optional<CampManager.Located> found = CampManager.campCovering(level, p.blockPosition());
        if (found.isEmpty()) {
            p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_none"));
            return 0;
        }
        CampManager.Located c = found.get();
        CampState st = CampManager.state(level, c.camp(), true);
        p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_info",
                c.camp().fire().toShortString(), c.camp().ownerName(), st.area().size(), st.pieces(), st.tents().size(),
                st.valid() ? Component.literal("Valid.") : CampManager.problemText(st)));
        return 1;
    }

    private static int campShow(ServerPlayer p) {
        ServerLevel level = levelOf(p);
        Optional<CampManager.Located> found = CampManager.campCovering(level, p.blockPosition());
        if (found.isEmpty()) {
            p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_none"));
            return 0;
        }
        CampManager.pulse(level, found.get().camp(), 100);
        return 1;
    }

    /** Makes a camp at the nearest lit campfire, without the hold-still wait or the spacing rule. The camp must still be valid. */
    private static int campForce(ServerPlayer p) {
        ServerLevel level = levelOf(p);
        BlockPos origin = p.blockPosition();
        BlockPos fire = null;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-6, -3, -6), origin.offset(6, 3, 6))) {
            if (level.getBlockState(pos).getBlock() instanceof CampfireBlock && level.getBlockState(pos).getValue(CampfireBlock.LIT)
                    && (fire == null || pos.distSqr(origin) < fire.distSqr(origin))) fire = pos.immutable();
        }
        if (fire == null) {
            p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_no_fire"));
            return 0;
        }
        CampState st = CampEval.evaluate(level, fire, p.getUUID(), p.getGameProfile().getName());
        if (!st.valid()) {
            p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp.cannot", CampManager.problemText(st)));
            return 0;
        }
        Camp camp = CampManager.create(level, fire, p);
        CampManager.pulse(level, camp, 80);
        p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_forced"));
        return 1;
    }

    private static int campEnd(ServerPlayer p) {
        Optional<CampManager.Located> found = CampManager.campOwnedBy(p.getServer(), p.getUUID());
        if (found.isEmpty()) {
            p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_none"));
            return 0;
        }
        CampManager.end(found.get().level(), found.get().camp(), null);
        p.sendSystemMessage(Component.translatable("msg.xenostoolbelt.camp_ended_by_command"));
        return 1;
    }
}
