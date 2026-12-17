package xox.labvorty.skillworks.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import xox.labvorty.skillworks.data.TreeData;
import xox.labvorty.skillworks.requirement.SkillRequirement;
import xox.labvorty.skillworks.reward.SkillReward;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.function.BiPredicate;

public record Skill(
        ResourceLocation id,
        ResourceLocation treeId,
        int x,
        int y, SkillIcon icon,
        ResourceLocation background,
        int size,
        PointType pointType,
        int maxLevel,
        CostProvider cost,
        List<SkillConnection> connections,
        List<SkillRequirement> requirements,
        List<SkillReward> rewards,
        BiPredicate<LivingEntity, TreeData> visible,
        ResourceLocation maxLevelBackground,
        SkillIcon completedIcon, int tooltipColor,
        Map<Integer, List<SkillReward>> rankRewards,
        SkillTooltip tooltip
) {
    public Skill {
        Objects.requireNonNull(id);
        Objects.requireNonNull(treeId);
        Objects.requireNonNull(icon);
        Objects.requireNonNull(pointType);
        Objects.requireNonNull(cost);
        if (maxLevel < 1 || size < 16 || size > 128) {
            throw new IllegalArgumentException("Invalid skill settings");
        }

        tooltipColor &= 0xFFFFFF;
        connections = List.copyOf(connections);
        requirements = List.copyOf(requirements);
        rewards = List.copyOf(rewards);
        Objects.requireNonNull(tooltip);
        Map<Integer, List<SkillReward>> copied = new LinkedHashMap<>();
        rankRewards.forEach((rank, values) -> {
            if (rank < 1 || rank > maxLevel) {
                throw new IllegalArgumentException("Invalid reward rank: " + rank);
            }
            copied.put(rank, List.copyOf(values));
        });
        rankRewards = Map.copyOf(copied);
    }

    public Skill(
            ResourceLocation id,
            ResourceLocation treeId,
            int x,
            int y,
            SkillIcon icon,
            ResourceLocation background,
            int size,
            PointType pointType,
            int maxLevel,
            int cost,
            List<SkillConnection> connections,
            List<SkillRequirement> requirements,
            List<SkillReward> rewards,
            BiPredicate<LivingEntity, TreeData> visible
    ) {
        this(id, treeId, x, y, icon, background, size, pointType, maxLevel, CostProvider.constant(cost), connections, requirements, rewards, visible, null, null, 0xFFFFFF, Map.of(), SkillTooltip.EMPTY);
    }

    public Skill(
            ResourceLocation id,
            ResourceLocation treeId,
            int x,
            int y,
            SkillIcon icon,
            ResourceLocation background,
            int size, PointType pointType,
            int maxLevel,
            int cost,
            List<SkillConnection> connections,
            List<SkillRequirement> requirements,
            List<SkillReward> rewards,
            BiPredicate<LivingEntity, TreeData> visible,
            ResourceLocation maxLevelBackground
    ) {
        this(id, treeId, x, y, icon, background, size, pointType, maxLevel, CostProvider.constant(cost), connections, requirements, rewards, visible, maxLevelBackground, null, 0xFFFFFF, Map.of(), SkillTooltip.EMPTY);
    }

    public Skill(
            ResourceLocation id,
            ResourceLocation treeId,
            int x,
            int y,
            SkillIcon icon,
            ResourceLocation background,
            int size,
            PointType pointType,
            int maxLevel,
            int cost,
            List<SkillConnection> connections,
            List<SkillRequirement> requirements,
            List<SkillReward> rewards,
            BiPredicate<LivingEntity, TreeData> visible,
            ResourceLocation maxLevelBackground,
            SkillIcon completedIcon,
            int tooltipColor
    ) {
        this(id, treeId, x, y, icon, background, size, pointType, maxLevel, CostProvider.constant(cost), connections, requirements, rewards, visible, maxLevelBackground, completedIcon, tooltipColor, Map.of(), SkillTooltip.EMPTY);
    }

    public int cost(int currentRank) {
        return cost.checkedCost(currentRank);
    }

    public Component name() {
        return Component.translatable(id.toLanguageKey("skill"));
    }

    public Component description() {
        return Component.translatable(id.toLanguageKey("skill") + ".description");
    }

    public static Builder builder(ResourceLocation id, SkillTree tree) {
        return new Builder(id, tree.id());
    }

    public static final class Builder {
        private final ResourceLocation id;
        private final ResourceLocation treeId;
        private int x;
        private int y;
        private int size = 26;
        private int maxLevel = 1;
        private CostProvider cost = CostProvider.constant(1);
        private SkillIcon icon = SkillIcon.item(Items.PAPER);
        private ResourceLocation background;
        private ResourceLocation maxLevelBackground;
        private SkillIcon completedIcon;
        private int tooltipColor = 0xFFFFFF;
        private PointType pointType = PointType.PERK;
        private final List<SkillConnection> connections = new ArrayList<>();
        private final List<SkillRequirement> requirements = new ArrayList<>();
        private final List<SkillReward> rewards = new ArrayList<>();
        private final Map<Integer, List<SkillReward>> rankRewards = new LinkedHashMap<>();
        private SkillTooltip tooltip = SkillTooltip.EMPTY;
        private BiPredicate<LivingEntity, TreeData> visible = (entity, data) -> true;

        private Builder(ResourceLocation id, ResourceLocation treeId) {
            this.id = id;
            this.treeId = treeId;
        }

        public Builder position(int x, int y) {
            this.x = x;
            this.y = y;
            return this;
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

        public Builder maxLevelBackground(ResourceLocation texture) {
            maxLevelBackground = texture;
            return this;
        }

        public Builder completedIcon(ItemLike item) {
            completedIcon = SkillIcon.item(item);
            return this;
        }

        public Builder completedIcon(ResourceLocation texture) {
            completedIcon = SkillIcon.texture(texture);
            return this;
        }

        public Builder tooltipColor(int color) {
            tooltipColor = color & 0xFFFFFF;
            return this;
        }

        public Builder size(int value) {
            size = value;
            return this;
        }

        public Builder pointType(PointType value) {
            pointType = value;
            return this;
        }

        public Builder maxLevel(int value) {
            maxLevel = value;
            return this;
        }

        public Builder cost(int value) {
            return cost(CostProvider.constant(value));
        }

        public Builder cost(CostProvider provider) {
            cost = Objects.requireNonNull(provider);
            return this;
        }

        public Builder connection(SkillConnection value) {
            connections.add(value);
            return this;
        }

        public Builder requirement(SkillRequirement value) {
            requirements.add(value);
            return this;
        }

        public Builder reward(SkillReward value) {
            rewards.add(value);
            return this;
        }

        public Builder reward(int rank, SkillReward value) {
            if (rank < 1) {
                throw new IllegalArgumentException("Reward rank must be positive");
            }
            rankRewards.computeIfAbsent(rank, key -> new ArrayList<>())
                    .add(Objects.requireNonNull(value));
            return this;
        }

        public Builder tooltip(SkillTooltip provider) {
            tooltip = Objects.requireNonNull(provider);
            return this;
        }

        public Builder visible(BiPredicate<LivingEntity, TreeData> value) {
            visible = value;
            return this;
        }

        public Skill build() {
            return new Skill(id, treeId, x, y, icon, background, size, pointType, maxLevel, cost, connections, requirements, rewards, visible, maxLevelBackground, completedIcon, tooltipColor, rankRewards, tooltip);
        }
    }
}
