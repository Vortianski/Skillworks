package xox.labvorty.skillworks.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.data.SkillManager;
import xox.labvorty.skillworks.data.TreeData;
import xox.labvorty.skillworks.init.SkillworksAttachments;
import xox.labvorty.skillworks.level.LevelManager;
import xox.labvorty.skillworks.network.SkillStatePayload;
import xox.labvorty.skillworks.network.SkillworksSession;
import xox.labvorty.skillworks.skill.PointType;
import xox.labvorty.skillworks.skill.Skill;
import xox.labvorty.skillworks.skill.SkillRegistry;
import xox.labvorty.skillworks.skill.SkillTree;

public final class SkillworksAPI {
    public static TreeData getTreeData(LivingEntity entity, ResourceLocation treeId) {
        return SkillworksAttachments.PROGRESSION.has(entity) ? SkillworksAttachments.PROGRESSION.get(entity).tree(treeId) : TreeData.EMPTY;
    }

    public static int getSkillLevel(LivingEntity entity, ResourceLocation skillId) {
        Skill skill = SkillRegistry.skill(skillId);
        return skill == null ? 0 : getTreeData(entity, skill.treeId()).skillLevel(skillId);
    }

    public static int getTreeLevel(LivingEntity entity, SkillTree tree) {
        return getTreeData(entity, tree.id()).level();
    }

    public static long getExperience(LivingEntity entity, SkillTree tree) {
        return getTreeData(entity, tree.id()).experience();
    }

    public static long getRequiredExperience(LivingEntity entity, SkillTree tree) {
        if (entity.level().isClientSide) {
            SkillStatePayload snapshot = SkillworksSession.clientState();
            SkillStatePayload.TreeState state = snapshot == null || !snapshot.playerId().equals(entity.getUUID().toString())
                    ? null : snapshot.trees().get(tree.id());
            return state == null ? 0 : state.requiredExperience();
        }

        int level = getTreeLevel(entity, tree);

        return level >= tree.maxLevel() ? 0 : tree.leveling().checkedExperience(level);
    }

    public static int getPoints(LivingEntity entity, SkillTree tree, PointType type) {
        return getTreeData(entity, tree.id()).points(type);
    }

    public static void removeExperience(LivingEntity entity, SkillTree tree, long amount) {
        LevelManager.removeExperience(entity, tree, amount);
    }

    public static void setLevel(LivingEntity entity, SkillTree tree, int level) {
        LevelManager.setLevel(entity, tree, level);
    }

    public static void resetSkills(LivingEntity entity, SkillTree tree) {
        SkillManager.resetSkills(entity, tree);
    }

    public static void addExperience(LivingEntity entity, SkillTree tree, long amount) {
        LevelManager.addExperience(entity, tree, amount);
    }

    public static void addPoints(LivingEntity entity, SkillTree tree, PointType type, int amount) {
        LevelManager.addPoints(entity, tree, type, amount);
    }

    public static boolean canUpgrade(LivingEntity entity, Skill skill) {
        return SkillManager.canUpgrade(entity, skill);
    }

    public static boolean canDowngrade(LivingEntity entity, Skill skill) {
        return SkillManager.canDowngrade(entity, skill);
    }

    public static boolean upgrade(LivingEntity entity, Skill skill) {
        return SkillManager.upgrade(entity, skill);
    }

    public static boolean downgrade(LivingEntity entity, Skill skill) {
        return SkillManager.downgrade(entity, skill);
    }

    public static void reset(LivingEntity entity, SkillTree tree) {
        SkillManager.reset(entity, tree);
    }
}
