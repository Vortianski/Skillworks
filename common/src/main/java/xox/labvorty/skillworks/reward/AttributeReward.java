package xox.labvorty.skillworks.reward;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Locale;

public record AttributeReward(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) implements SkillReward {
    public static AttributeReward addValue(Holder<Attribute> attribute, double amount) {
        return new AttributeReward(attribute, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public void apply(LivingEntity entity, ResourceLocation modifierId, int level) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(modifierId);
        if (level > 0) {
            instance.addTransientModifier(new AttributeModifier(modifierId, amount * level, operation));
        }
    }

    @Override
    public Component description(int level) {
        return Component.literal(String.format(Locale.ROOT, "%+.2f ", amount * level))
                .append(Component.translatable(attribute.value().getDescriptionId()));
    }
}
