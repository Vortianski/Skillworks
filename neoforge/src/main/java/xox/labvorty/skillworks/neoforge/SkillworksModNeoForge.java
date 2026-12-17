package xox.labvorty.skillworks.neoforge;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.command.SkillworksCommands;
import xox.labvorty.skillworks.data.SkillManager;
import xox.labvorty.skillworks.level.LevelManager;
import xox.labvorty.skillworks.network.*;
import xox.labvorty.skillworks.skill.SkillRegistry;

@Mod(SkillworksMod.MOD_ID)
public final class SkillworksModNeoForge {
    public SkillworksModNeoForge(IEventBus modBus) {
        SkillworksMod.init();
        modBus.addListener(this::payloads);
        NeoForge.EVENT_BUS.addListener(this::commands);
        NeoForge.EVENT_BUS.addListener(this::starting);
        NeoForge.EVENT_BUS.addListener(this::stopped);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::joined);
        NeoForge.EVENT_BUS.addListener(this::login);
        NeoForge.EVENT_BUS.addListener(this::logout);
        NeoForge.EVENT_BUS.addListener(this::respawn);
    }

    private void payloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
        registrar.playToClient(RegistryHelloPayload.TYPE, RegistryHelloPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (!payload.accept()) {
                context.disconnect(Component.translatable("skillworks.network.registry_mismatch"));
                return;
            }
            context.reply(new RegistryAcknowledgePayload(payload.fingerprint()));
        }));
        registrar.playToClient(SkillStatePayload.TYPE, SkillStatePayload.CODEC, (payload, context) -> context.enqueueWork(() -> SkillworksSession.acceptClient(payload)));
        registrar.playToServer(RegistryAcknowledgePayload.TYPE, RegistryAcknowledgePayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillworksSession.acknowledge(player, payload, packet -> PacketDistributor.sendToPlayer(player, packet));
            }
        }));
        registrar.playToServer(UpgradePayload.TYPE, UpgradePayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (payload.handle(player)) {
                    SkillworksSession.refresh(player, packet -> PacketDistributor.sendToPlayer(player, packet));
                }
            }
        }));
    }

    private void commands(RegisterCommandsEvent event) {
        SkillworksCommands.register(event.getDispatcher());
    }

    private void starting(ServerStartingEvent event) {
        SkillRegistry.freeze();
        SkillworksSession.clearServer();
        LevelManager.clear();
    }

    private void stopped(ServerStoppedEvent event) {
        SkillworksSession.clearServer();
        LevelManager.clear();
    }

    private void tick(ServerTickEvent.Post event) {
        LevelManager.tick(event.getServer());
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            SkillworksSession.tick(player, packet -> PacketDistributor.sendToPlayer(player, packet));
        }
    }

    private void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.refreshRewards(player);
            SkillworksSession.login(player, packet -> PacketDistributor.sendToPlayer(player, packet));
        }
    }

    private void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillworksSession.logout(player);
        }
    }

    private void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.refreshRewards(player);
        }
    }

    private void joined(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof LivingEntity living) {
            SkillManager.refreshRewards(living);
        }
    }
}
