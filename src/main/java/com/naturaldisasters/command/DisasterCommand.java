package com.naturaldisasters.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.core.Disaster;
import com.naturaldisasters.core.DisasterManager;
import com.naturaldisasters.core.DisasterType;
import com.naturaldisasters.net.Net;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class DisasterCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("disaster").requires(s -> s.hasPermission(2))
                .then(literal("spawn")
                        .then(argument("tipo", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(DisasterType.ALL.keySet(), b))
                                .executes(c -> spawn(c, 3, null))
                                .then(argument("intensidad", IntegerArgumentType.integer(1, 10))
                                        .executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "intensidad"), null))
                                        .then(argument("posicion", Vec3Argument.vec3())
                                                .executes(c -> spawn(c, IntegerArgumentType.getInteger(c, "intensidad"),
                                                        Vec3Argument.getVec3(c, "posicion")))))))
                .then(literal("stop")
                        .executes(DisasterCommand::stopNearest)
                        .then(literal("all").executes(c -> stopped(c, DisasterManager.stop(d -> true))))
                        .then(argument("tipo", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(DisasterType.ALL.keySet(), b))
                                .executes(c -> {
                                    DisasterType t = DisasterType.byName(StringArgumentType.getString(c, "tipo"));
                                    return stopped(c, DisasterManager.stop(d -> d.type.equals(t)));
                                })))
                .then(literal("list").executes(DisasterCommand::list))
                .then(literal("menu").executes(DisasterCommand::menu))
                .then(literal("random")
                        .then(literal("on").executes(c -> random(c, true)))
                        .then(literal("off").executes(c -> random(c, false))))
                .then(literal("reload").executes(c -> {
                    boolean ok = ModConfig.load();
                    say(c, ok ? "naturaldisasters.reload.ok" : "naturaldisasters.reload.error");
                    return ok ? 1 : 0;
                })));
    }

    private static void say(CommandContext<CommandSourceStack> c, String key, Object... args) {
        c.getSource().sendSuccess(() -> Component.translatable(key, args), true);
    }

    private static int spawn(CommandContext<CommandSourceStack> c, int power, Vec3 at) {
        CommandSourceStack source = c.getSource();
        DisasterType type = DisasterType.byName(StringArgumentType.getString(c, "tipo"));
        if (type == null) {
            source.sendFailure(Component.translatable("naturaldisasters.unknown", String.join(", ", DisasterType.ALL.keySet())));
            return 0;
        }
        Vec3 look = Vec3.directionFromRotation(0, source.getRotation().y);
        // Sin coordenadas aparece 24 bloques delante de ti (el tsunami y la inundación, donde estás).
        Vec3 pos = at != null ? at
                : type.id().equals("tsunami") || type.id().equals("flood") ? source.getPosition()
                : source.getPosition().add(look.scale(24));
        if (DisasterManager.spawn(type, source.getLevel(), pos, look, power) == null) {
            source.sendFailure(Component.translatable("naturaldisasters.limit", ModConfig.get().maxActiveDisasters));
            return 0;
        }
        say(c, "naturaldisasters.spawned", Component.translatable("naturaldisasters.type." + type.id()), power);
        return 1;
    }

    private static int stopNearest(CommandContext<CommandSourceStack> c) {
        CommandSourceStack source = c.getSource();
        Disaster nearest = null;
        for (Disaster d : DisasterManager.active()) {
            if (d.level == source.getLevel() && (nearest == null
                    || d.pos.distanceToSqr(source.getPosition()) < nearest.pos.distanceToSqr(source.getPosition()))) {
                nearest = d;
            }
        }
        Disaster target = nearest;
        return stopped(c, DisasterManager.stop(d -> d == target));
    }

    private static int stopped(CommandContext<CommandSourceStack> c, int count) {
        say(c, "naturaldisasters.stopped", count);
        return count;
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        var active = DisasterManager.active();
        if (active.isEmpty()) say(c, "naturaldisasters.none");
        for (Disaster d : active) {
            say(c, "naturaldisasters.entry", Component.translatable("naturaldisasters.type." + d.type.id()),
                    d.intensity.level(), (int) d.pos.x, (int) d.pos.z, (d.duration - d.age) / 20);
        }
        return active.size();
    }

    private static int menu(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Net.openMenu(c.getSource().getPlayerOrException());
        return 1;
    }

    private static int random(CommandContext<CommandSourceStack> c, boolean on) {
        ModConfig.get().randomDisasters = on;
        ModConfig.save();
        say(c, on ? "naturaldisasters.random.on" : "naturaldisasters.random.off");
        return 1;
    }
}
