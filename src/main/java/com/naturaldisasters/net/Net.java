package com.naturaldisasters.net;

import com.naturaldisasters.NaturalDisasters;
import com.naturaldisasters.core.Disaster;
import com.naturaldisasters.core.DisasterManager;
import com.naturaldisasters.core.DisasterType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class Net {
    /** Estado de un desastre tal y como lo ve el cliente. */
    public record State(int id, String type, double x, double y, double z, float dirX, float dirZ,
                        int power, float radius, float height) {}

    public record Sync(List<State> states) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(NaturalDisasters.id("sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.states.size());
            for (State s : p.states) {
                buf.writeVarInt(s.id); buf.writeUtf(s.type);
                buf.writeDouble(s.x); buf.writeDouble(s.y); buf.writeDouble(s.z);
                buf.writeFloat(s.dirX); buf.writeFloat(s.dirZ);
                buf.writeVarInt(s.power); buf.writeFloat(s.radius); buf.writeFloat(s.height);
            }
        }, buf -> {
            int n = buf.readVarInt();
            List<State> list = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                list.add(new State(buf.readVarInt(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readFloat()));
            }
            return new Sync(list);
        });
        @Override public Type<Sync> type() { return TYPE; }
    }

    public record OpenMenu() implements CustomPacketPayload {
        public static final Type<OpenMenu> TYPE = new Type<>(NaturalDisasters.id("open_menu"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenu> CODEC = StreamCodec.unit(new OpenMenu());
        @Override public Type<OpenMenu> type() { return TYPE; }
    }

    /** Acciones del menú: 0 = invocar, 1 = detener tipo, 2 = detener todo. */
    public record Action(int action, String disaster, int power) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(NaturalDisasters.id("action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.action); buf.writeUtf(p.disaster, 64); buf.writeVarInt(p.power);
        }, buf -> new Action(buf.readVarInt(), buf.readUtf(64), buf.readVarInt()));
        @Override public Type<Action> type() { return TYPE; }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(Sync.TYPE, Sync.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenMenu.TYPE, OpenMenu.CODEC);
        PayloadTypeRegistry.playC2S().register(Action.TYPE, Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (payload, context) ->
                context.server().execute(() -> handle(context.player(), payload)));
    }

    private static void handle(ServerPlayer player, Action a) {
        // El servidor vuelve a comprobar permisos: nunca se confía en el cliente.
        if (!player.hasPermissions(2)) {
            player.sendSystemMessage(Component.translatable("naturaldisasters.noperm"));
            return;
        }
        DisasterType type = DisasterType.byName(a.disaster());
        if (a.action() == 2) {
            DisasterManager.stop(d -> true);
        } else if (type != null && a.action() == 1) {
            DisasterManager.stop(d -> d.type.equals(type));
        } else if (type != null && a.action() == 0) {
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            boolean here = type.id().equals("tsunami") || type.id().equals("flood");
            Vec3 pos = here ? player.position() : player.position().add(look.scale(24));
            boolean ok = DisasterManager.spawn(type, player.serverLevel(), pos, look, a.power()) != null;
            player.sendSystemMessage(ok
                    ? Component.translatable("naturaldisasters.spawned",
                            Component.translatable("naturaldisasters.type." + type.id()), Math.max(1, Math.min(10, a.power())))
                    : Component.translatable("naturaldisasters.limit",
                            com.naturaldisasters.config.ModConfig.get().maxActiveDisasters));
        }
    }

    public static void openMenu(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, OpenMenu.TYPE)) ServerPlayNetworking.send(player, new OpenMenu());
    }

    public static void sync(MinecraftServer server, List<Disaster> active) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!ServerPlayNetworking.canSend(player, Sync.TYPE)) continue;
            List<State> states = new ArrayList<>();
            for (Disaster d : active) {
                if (d.level != player.serverLevel()) continue;
                states.add(new State(d.id, d.type.id(), d.pos.x, d.pos.y, d.pos.z, (float) d.direction.x,
                        (float) d.direction.z, d.intensity.level(), d.radius(), d.height()));
            }
            ServerPlayNetworking.send(player, new Sync(states));
        }
    }
}
