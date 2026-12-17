package xox.labvorty.skillworks.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import xox.labvorty.skillworks.client.SkillworksClient;
import xox.labvorty.skillworks.network.*;

public final class SkillworksModFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SkillworksClient.register(ClientPlayNetworking::send);
        ClientPlayNetworking.registerGlobalReceiver(RegistryHelloPayload.TYPE, (payload, context) -> context.client().execute(() -> {
            if (!payload.accept()) {
                context.client().getConnection().getConnection().disconnect(Component.translatable("skillworks.network.registry_mismatch"));
                return;
            }
            ClientPlayNetworking.send(new RegistryAcknowledgePayload(payload.fingerprint()));
        }));
        ClientPlayNetworking.registerGlobalReceiver(SkillStatePayload.TYPE, (payload, context) -> context.client().execute(() -> SkillworksSession.acceptClient(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SkillworksSession.clearClient());
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.skillworks.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.skillworks"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                if (client.player != null && ClientPlayNetworking.canSend(UpgradePayload.TYPE)) {
                    SkillworksClient.open(client.screen);
                }
            }
        });
    }
}
