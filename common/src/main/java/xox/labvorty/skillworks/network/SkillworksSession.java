package xox.labvorty.skillworks.network;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import xox.labvorty.skillworks.skill.SkillRegistry;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class SkillworksSession {
    private static final Map<ServerGamePacketListenerImpl, Session> SESSIONS = new HashMap<>();
    private static volatile SkillStatePayload clientState;

    public static void login(ServerPlayer player, Consumer<CustomPacketPayload> send) {
        SESSIONS.put(player.connection, new Session(player.serverLevel().getServer().getTickCount()));
        send.accept(new RegistryHelloPayload(SkillRegistry.fingerprint()));
    }

    public static void logout(ServerPlayer player) {
        SESSIONS.remove(player.connection);
    }

    public static void clearServer() {
        SESSIONS.clear();
    }

    public static void acknowledge(ServerPlayer player, RegistryAcknowledgePayload payload, Consumer<CustomPacketPayload> send) {
        Session session = SESSIONS.get(player.connection);
        if (session == null || !SkillRegistry.fingerprint().equals(payload.fingerprint())) {
            player.connection.disconnect(Component.translatable("skillworks.network.registry_mismatch"));
            return;
        }
        session.acknowledged = true;
        refresh(player, send);
    }

    public static boolean ready(ServerPlayer player) {
        Session session = SESSIONS.get(player.connection);
        return session != null && session.acknowledged;
    }

    public static void tick(ServerPlayer player, Consumer<CustomPacketPayload> send) {
        Session session = SESSIONS.get(player.connection);
        if (session == null) {
            return;
        }
        if (!session.acknowledged) {
            if (player.serverLevel().getServer().getTickCount() - session.joinTick > 200) {
                player.connection.disconnect(Component.translatable("skillworks.network.handshake_timeout"));
            }
            return;
        }
        if (player.tickCount % 10 == 0) {
            refresh(player, send);
        }
    }

    public static void refresh(ServerPlayer player, Consumer<CustomPacketPayload> send) {
        Session session = SESSIONS.get(player.connection);
        if (session == null || !session.acknowledged) {
            return;
        }
        SkillStatePayload snapshot = SkillStatePayload.capture(player);
        if (!snapshot.equals(session.lastState)) {
            session.lastState = snapshot;
            send.accept(snapshot);
        }
    }

    public static void acceptClient(SkillStatePayload state) {
        clientState = state;
    }

    public static SkillStatePayload clientState() {
        return clientState;
    }

    public static void clearClient() {
        clientState = null;
    }

    private static final class Session {
        private final int joinTick;
        private boolean acknowledged;
        private SkillStatePayload lastState;

        private Session(int joinTick) {
            this.joinTick = joinTick;
        }
    }
}
