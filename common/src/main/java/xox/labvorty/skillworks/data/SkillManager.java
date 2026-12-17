package xox.labvorty.skillworks.data;

import net.minecraft.resources.ResourceLocation;
import xox.labvorty.skillworks.reward.SkillReward;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.init.SkillworksAttachments;
import xox.labvorty.skillworks.level.LevelManager;
import xox.labvorty.skillworks.skill.Skill;
import xox.labvorty.skillworks.skill.SkillRegistry;
import xox.labvorty.skillworks.skill.SkillTree;

public final class SkillManager {
    private SkillManager() {
    }

    public static boolean canUpgrade(LivingEntity entity, Skill skill) {
        if (entity.level().isClientSide) {
            return false;
        }

        TreeData data = SkillworksAttachments.PROGRESSION.has(entity) ? SkillworksAttachments.PROGRESSION.get(entity).tree(skill.treeId()) : TreeData.EMPTY;
        return upgradedData(entity, skill, data) != null;
    }

    public static boolean upgrade(LivingEntity entity, Skill skill) {
        if (entity.level().isClientSide) {
            return false;
        }

        ProgressionData all = SkillworksAttachments.PROGRESSION.has(entity)
                ? SkillworksAttachments.PROGRESSION.get(entity) : ProgressionData.EMPTY;
        TreeData next = upgradedData(entity, skill, all.tree(skill.treeId()));
        if (next == null) {
            return false;
        }

        SkillworksAttachments.PROGRESSION.set(entity, all.withTree(skill.treeId(), next));
        apply(entity, skill, next.skillLevel(skill.id()));

        return true;
    }

    private static TreeData upgradedData(LivingEntity entity, Skill skill, TreeData data) {
        SkillTree tree = SkillRegistry.tree(skill.treeId());
        int rank = data.skillLevel(skill.id());
        if (tree == null || !tree.available().test(entity) || rank >= skill.maxLevel()
                || !skill.visible().test(entity, data)
                || !skill.connections().stream().allMatch(connection -> connection.test(data))
                || !skill.requirements().stream().allMatch(requirement -> requirement.test(entity, data))) {
            return null;
        }
        int cost = skill.cost(rank);
        int balance = data.points(skill.pointType());
        if (balance < cost) {
            return null;
        }
        TreeData next = data.withSkill(skill.id(), rank + 1)
                .withPoints(skill.pointType(), balance - cost);

        return preservesRequirements(entity, skill, data, next) ? next : null;
    }

    public static boolean canDowngrade(LivingEntity entity, Skill skill) {
        if (entity.level().isClientSide || !SkillworksAttachments.PROGRESSION.has(entity)) {
            return false;
        }

        TreeData data = SkillworksAttachments.PROGRESSION.get(entity).tree(skill.treeId());

        return checkedDowngrade(entity, skill, data) != null;
    }

    public static boolean downgrade(LivingEntity entity, Skill skill) {
        if (entity.level().isClientSide || !SkillworksAttachments.PROGRESSION.has(entity)) {
            return false;
        }

        ProgressionData all = SkillworksAttachments.PROGRESSION.get(entity);
        TreeData next = checkedDowngrade(entity, skill, all.tree(skill.treeId()));
        if (next == null) {
            return false;
        }

        SkillworksAttachments.PROGRESSION.set(entity, all.withTree(skill.treeId(), next));
        apply(entity, skill, next.skillLevel(skill.id()));

        return true;
    }

    private static TreeData checkedDowngrade(LivingEntity entity, Skill skill, TreeData data) {
        SkillTree tree = SkillRegistry.tree(skill.treeId());
        if (tree == null || !tree.canDowngrade(entity) || !tree.available().test(entity)
                || data.skillLevel(skill.id()) == 0 || !skill.visible().test(entity, data)) {
            return null;
        }

        TreeData next = downgradedData(entity, skill, data);

        return preservesRequirements(entity, skill, data, next) ? next : null;
    }

    private static TreeData downgradedData(LivingEntity entity, Skill skill, TreeData data) {
        TreeData next = data.withSkill(skill.id(), data.skillLevel(skill.id()) - 1);
        SkillTree tree = SkillRegistry.tree(skill.treeId());
        int refunded = tree.refundProvider().checkedRefund(next.skillLevel(skill.id()), skill.cost());
        int points = (int) Math.min(Integer.MAX_VALUE, (long) next.points(skill.pointType()) + refunded);

        return next.withPoints(skill.pointType(), points);
    }

    private static boolean preservesRequirements(LivingEntity entity, Skill changed, TreeData before, TreeData after) {
        for (Skill other : SkillRegistry.skills(changed.treeId())) {
            if (after.skillLevel(other.id()) <= 0) {
                continue;
            }

            for (var connection : other.connections()) {
                if (connection.test(before) && !connection.test(after)) {
                    return false;
                }
            }

            if (!other.id().equals(changed.id())) {
                for (var requirement : other.requirements()) {
                    if (requirement.test(entity, before) && !requirement.test(entity, after)) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    public static void reset(LivingEntity entity, SkillTree tree) {
        if (entity.level().isClientSide) {
            return;
        }

        SkillworksAttachments.PROGRESSION.set(entity, SkillworksAttachments.PROGRESSION.get(entity).withTree(tree.id(), TreeData.EMPTY));
        for (Skill skill : SkillRegistry.skills(tree.id())) {
            apply(entity, skill, 0);
        }
    }

    public static void resetSkills(LivingEntity entity, SkillTree tree) {
        if (entity.level().isClientSide || !SkillworksAttachments.PROGRESSION.has(entity)) {
            return;
        }

        ProgressionData all = SkillworksAttachments.PROGRESSION.get(entity);
        TreeData data = all.tree(tree.id());
        TreeData next = data;
        for (Skill skill : SkillRegistry.skills(tree.id())) {
            int rank = data.skillLevel(skill.id());
            if (rank == 0) {
                continue;
            }

            next = next.withSkill(skill.id(), 0);
            long refunded = (long) tree.refundProvider().totalRefund(rank, skill.cost())
                    + next.points(skill.pointType());
            next = next.withPoints(skill.pointType(), (int) Math.min(Integer.MAX_VALUE, refunded));
        }

        SkillworksAttachments.PROGRESSION.set(entity, all.withTree(tree.id(), next));
        for (Skill skill : SkillRegistry.skills(tree.id())) {
            apply(entity, skill, 0);
        }
    }

    public static void refreshRewards(LivingEntity entity) {
        if (entity.level().isClientSide || !SkillworksAttachments.PROGRESSION.has(entity)) {
            return;
        }

        LevelManager.resumePending(entity);
        ProgressionData data = SkillworksAttachments.PROGRESSION.get(entity);
        for (SkillTree tree : SkillRegistry.trees()) {
            for (Skill skill : SkillRegistry.skills(tree.id())) {
                apply(entity, skill, Math.min(skill.maxLevel(), data.tree(tree.id()).skillLevel(skill.id())));
            }
        }
    }

    private static void apply(LivingEntity entity, Skill skill, int level) {
        String prefix = "skillworks/" + skill.id().getPath() + "/";
        String namespace = skill.id().getNamespace();

        for (int i = 0; i < skill.rewards().size(); i++) {
            ResourceLocation modifier = ResourceLocation.fromNamespaceAndPath(namespace, prefix + i);
            skill.rewards().get(i).apply(entity, modifier, level);
        }

        for (var entry : skill.rankRewards().entrySet()) {
            if (entry.getKey() != level) {
                applyRankRewards(entity, namespace, prefix, entry.getKey(), entry.getValue(), 0);
            }
        }
        var active = skill.rankRewards().get(level);
        if (active != null) {
            applyRankRewards(entity, namespace, prefix, level, active, 1);
        }
    }

    private static void applyRankRewards(LivingEntity entity, String namespace, String prefix, int rank, List<SkillReward> rewards, int active) {
        for (int i = 0; i < rewards.size(); i++) {
            ResourceLocation modifier = ResourceLocation.fromNamespaceAndPath(
                    namespace, prefix + "rank/" + rank + "/" + i
            );
            rewards.get(i).apply(entity, modifier, active);
        }
    }
}
