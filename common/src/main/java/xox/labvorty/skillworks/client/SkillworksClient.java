package xox.labvorty.skillworks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import xox.labvorty.skillworks.network.SkillworksSession;
import xox.labvorty.skillworks.network.UpgradePayload;

import java.util.Objects;
import java.util.function.Consumer;

public final class SkillworksClient {
    private static Consumer<UpgradePayload> sender;

    public static void register(Consumer<UpgradePayload> packetSender) {
        sender = Objects.requireNonNull(packetSender);
    }

    public static boolean canOpen() {
        return sender != null && SkillworksSession.clientState() != null && Minecraft.getInstance().player != null;
    }

    public static void open(Screen parent) {
        if (canOpen() && !(parent instanceof SkillTreeScreen)) {
            Minecraft.getInstance().setScreen(new SkillTreeScreen(parent, sender));
        }
    }
}
