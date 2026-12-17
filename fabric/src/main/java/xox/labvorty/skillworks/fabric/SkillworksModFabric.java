package xox.labvorty.skillworks.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.command.SkillworksCommands;
import xox.labvorty.skillworks.data.SkillManager;
import xox.labvorty.skillworks.level.LevelManager;
import xox.labvorty.skillworks.network.*;
import xox.labvorty.skillworks.skill.SkillRegistry;

public final class SkillworksModFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SkillworksMod.init();
        registerNetworking();
        registerEvents();
    }

    private void registerNetworking() {
        PayloadTypeRegistry.playS2C().register(RegistryHelloPayload.TYPE, RegistryHelloPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SkillStatePayload.TYPE, SkillStatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RegistryAcknowledgePayload.TYPE, RegistryAcknowledgePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UpgradePayload.TYPE, UpgradePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RegistryAcknowledgePayload.TYPE, (payload, context) -> context.server().execute(() -> {
            ServerPlayer player = context.player();
            SkillworksSession.acknowledge(player, payload, packet -> ServerPlayNetworking.send(player, packet));
        }));
        ServerPlayNetworking.registerGlobalReceiver(UpgradePayload.TYPE, (payload, context) -> context.server().execute(() -> {
            ServerPlayer player = context.player();
            if (payload.handle(player)) {
                SkillworksSession.refresh(player, packet -> ServerPlayNetworking.send(player, packet));
            }
        }));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler.player, RegistryHelloPayload.TYPE) || !ServerPlayNetworking.canSend(handler.player, SkillStatePayload.TYPE)) {
                handler.disconnect(Component.translatable("skillworks.network.required"));
                return;
            }
            SkillManager.refreshRewards(handler.player);
            SkillworksSession.login(handler.player, packet -> ServerPlayNetworking.send(handler.player, packet));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SkillworksSession.logout(handler.player));
    }

    private void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            SkillRegistry.freeze();
            SkillworksSession.clearServer();
            LevelManager.clear();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SkillworksSession.clearServer();
            LevelManager.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            LevelManager.tick(server);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                SkillworksSession.tick(player, packet -> ServerPlayNetworking.send(player, packet));
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> SkillworksCommands.register(dispatcher));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof LivingEntity living) {
                SkillManager.refreshRewards(living);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> SkillManager.refreshRewards(newPlayer));
    }
}
