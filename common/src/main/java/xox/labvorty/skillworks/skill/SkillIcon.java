package xox.labvorty.skillworks.skill;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Objects;

public record SkillIcon(ItemStack item, ResourceLocation texture) {
    public SkillIcon {
        if ((item == null) == (texture == null)) {
            throw new IllegalArgumentException("Exactly one icon required");
        }
        if (item != null) {
            item = item.copy();
        }
    }

    public static SkillIcon item(ItemLike item) {
        return new SkillIcon(new ItemStack(item), null);
    }

    public static SkillIcon texture(ResourceLocation texture) {
        return new SkillIcon(null, Objects.requireNonNull(texture));
    }

    @Override
    public ItemStack item() {
        return item == null ? null : item.copy();
    }
}
