package xox.labvorty.skillworks.reward;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public interface SkillReward {
    void apply(LivingEntity entity, ResourceLocation modifierId, int level);

    default Component description(int level) {
        return Component.empty();
    }
}
