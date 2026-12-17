package xox.labvorty.skillworks.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import xox.labvorty.skillworks.level.LevelingProvider;
import xox.labvorty.skillworks.level.PointProvider;

import java.util.Objects;
import java.util.function.Predicate;

public record SkillTree(
        ResourceLocation id,
        SkillIcon icon,
        ResourceLocation background,
        LevelingProvider leveling,
        int maxLevel,
        PointProvider skillPointsPerLevel,
        PointProvider perkPointsPerLevel,
        Predicate<LivingEntity> available,
        boolean allowDowngrade,
        int experienceBarColor,
        int experienceBarBackgroundColor,
        ResourceLocation connectionTexture,
        int connectionWidth,
        RefundProvider refundProvider,
        Predicate<LivingEntity> downgradeCondition,
        ResourceLocation headerBackground
) {
    public static final ResourceLocation DEFAULT_CONNECTION_TEXTURE = ResourceLocation.fromNamespaceAndPath("skillworks", "textures/gui/skill_connection.png");
    public static final ResourceLocation DEFAULT_HEADER_BACKGROUND = ResourceLocation.withDefaultNamespace("textures/block/deepslate_tiles.png");

    public SkillTree {
        Objects.requireNonNull(id);
        Objects.requireNonNull(leveling);
        Objects.requireNonNull(connectionTexture);
        if (connectionWidth < 1 || connectionWidth > 32) {
            throw new IllegalArgumentException("Invalid connection width");
        }
        experienceBarColor &= 0xFFFFFF;
        experienceBarBackgroundColor &= 0xFFFFFF;
        Objects.requireNonNull(skillPointsPerLevel);
        Objects.requireNonNull(perkPointsPerLevel);
        Objects.requireNonNull(available);
        Objects.requireNonNull(refundProvider);
        Objects.requireNonNull(downgradeCondition);
        Objects.requireNonNull(headerBackground);
        Objects.requireNonNull(icon);
        Objects.requireNonNull(background);
        if (maxLevel < 1) {
            throw new IllegalArgumentException("Invalid tree settings");
        }
    }

    public boolean canDowngrade(LivingEntity entity) {
        return allowDowngrade && downgradeCondition.test(entity);
    }

    public Component name() {
        return Component.translatable(id.toLanguageKey("skilltree"));
    }

    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    public static final class Builder {
        private final ResourceLocation id;
        private SkillIcon icon = SkillIcon.item(Items.BOOK);
        private ResourceLocation background = ResourceLocation.withDefaultNamespace("textures/block/stone.png");
        private LevelingProvider leveling = LevelingProvider.linear(100, 50);
        private int maxLevel = 100;
        private PointProvider skillPoints = PointProvider.constant(1);
        private PointProvider perkPoints = PointProvider.constant(1);
        private Predicate<LivingEntity> available = entity -> true;
        private boolean allowDowngrade;
        private RefundProvider refundProvider = RefundProvider.Standard.FULL;
        private Predicate<LivingEntity> downgradeCondition = entity -> true;
        private ResourceLocation headerBackground = DEFAULT_HEADER_BACKGROUND;
        private int experienceBarColor = 0x80FF20;
        private int experienceBarBackgroundColor = 0xFFFFFF;
        private ResourceLocation connectionTexture = DEFAULT_CONNECTION_TEXTURE;
        private int connectionWidth = 3;

        private Builder(ResourceLocation id) {
            this.id = id;
        }

        public Builder icon(ItemLike item) {
            icon = SkillIcon.item(item);
            return this;
        }

        public Builder icon(ResourceLocation texture) {
            icon = SkillIcon.texture(texture);
            return this;
        }

        public Builder background(ResourceLocation texture) {
            background = texture;
            return this;
        }

        public Builder leveling(LevelingProvider value) {
            leveling = value;
            return this;
        }

        public Builder maxLevel(int value) {
            maxLevel = value;
            return this;
        }

        public Builder pointsPerLevel(int skill, int perk) {
            skillPoints = PointProvider.constant(skill);
            perkPoints = PointProvider.constant(perk);
            return this;
        }

        public Builder skillPointsPerLevel(int amount) {
            return skillPointsPerLevel(PointProvider.constant(amount));
        }

        public Builder skillPointsPerLevel(PointProvider provider) {
            skillPoints = Objects.requireNonNull(provider);
            return this;
        }

        public Builder perkPointsPerLevel(int amount) {
            return perkPointsPerLevel(PointProvider.constant(amount));
        }

        public Builder perkPointsPerLevel(PointProvider provider) {
            perkPoints = Objects.requireNonNull(provider);
            return this;
        }

        public Builder refundPoints(boolean value) {
            return refundProvider(value ? RefundProvider.Standard.FULL : RefundProvider.Standard.NONE);
        }

        public Builder refundProvider(RefundProvider provider) {
            refundProvider = Objects.requireNonNull(provider);
            return this;
        }

        public Builder headerBackground(ResourceLocation texture) {
            headerBackground = Objects.requireNonNull(texture);
            return this;
        }

        public Builder available(Predicate<LivingEntity> value) {
            available = value;
            return this;
        }

        public Builder allowDowngrade(boolean value) {
            allowDowngrade = value;
            downgradeCondition = entity -> true;
            return this;
        }

        public Builder allowDowngrade(Predicate<LivingEntity> condition) {
            allowDowngrade = true;
            downgradeCondition = Objects.requireNonNull(condition);
            return this;
        }

        public Builder experienceBarColor(int color) {
            this.experienceBarColor = color & 0xFFFFFF;
            return this;
        }

        public Builder experienceBarBackgroundColor(int color) {
            experienceBarBackgroundColor = color & 0xFFFFFF;
            return this;
        }

        public Builder connectionTexture(ResourceLocation texture) {
            connectionTexture = Objects.requireNonNull(texture);
            return this;
        }

        public Builder connectionWidth(int pixels) {
            connectionWidth = pixels;
            return this;
        }

        public SkillTree build() {
            return new SkillTree(id, icon, background, leveling, maxLevel, skillPoints, perkPoints, available, allowDowngrade, experienceBarColor, experienceBarBackgroundColor, connectionTexture, connectionWidth, refundProvider, downgradeCondition, headerBackground);
        }
    }
}
