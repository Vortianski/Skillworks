package xox.labvorty.skillworks.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.client.SkillworksClient;
import xox.labvorty.skillworks.network.SkillworksSession;

@EventBusSubscriber(modid = SkillworksMod.MOD_ID, value = Dist.CLIENT)
public final class SkillworksNeoForgeClient {
    private static final KeyMapping KEY = new KeyMapping("key.skillworks.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.skillworks");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        SkillworksClient.register(PacketDistributor::sendToServer);
        event.register(KEY);
    }

    @EventBusSubscriber(modid = SkillworksMod.MOD_ID, value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            SkillworksSession.clearClient();
        }

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft client = Minecraft.getInstance();
            while (KEY.consumeClick()) {
                SkillworksClient.open(client.screen);
            }
        }
    }
}
