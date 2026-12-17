package xox.labvorty.skillworks.level;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.data.ProgressionData;
import xox.labvorty.skillworks.data.TreeData;
import xox.labvorty.skillworks.init.SkillworksAttachments;
import xox.labvorty.skillworks.skill.PointType;
import xox.labvorty.skillworks.skill.SkillRegistry;
import xox.labvorty.skillworks.skill.SkillTree;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class LevelManager {
    private static final Map<LivingEntity, Set<ResourceLocation>> PENDING = new WeakHashMap<>();

    public static void addExperience(LivingEntity entity, SkillTree tree, long amount) {
        if (entity.level().isClientSide || amount <= 0 || SkillRegistry.tree(tree.id()) == null
                || !tree.available().test(entity)
        ) {
            return;
        }
        advance(entity, tree, amount);
    }

    private static void advance(LivingEntity entity, SkillTree tree, long amount) {
        if (!tree.available().test(entity)) {
            clearPending(entity, tree.id());
            return;
        }

        ProgressionData all = SkillworksAttachments.PROGRESSION.get(entity);
        TreeData old = all.tree(tree.id());
        if (old.level() >= tree.maxLevel()) {
            clearPending(entity, tree.id());
            return;
        }

        long experience = amount > Long.MAX_VALUE - old.experience() ? Long.MAX_VALUE : old.experience() + amount;
        LevelingProvider curve = tree.leveling();
        if (!(tree.skillPointsPerLevel() instanceof PointProvider.Constant)
                || !(tree.perkPointsPerLevel() instanceof PointProvider.Constant)
        ) {
            curve = curve::checkedExperience;
        }

        LevelProgression.Result result = LevelProgression.advance(curve, old.level(), experience, tree.maxLevel());
        TreeData next = new TreeData(result.level(), result.experience(),
                tree.skillPointsPerLevel().grant(old.level(), result.level(), old.skillPoints()),
                tree.perkPointsPerLevel().grant(old.level(), result.level(), old.perkPoints()), old.skills());
        if (!next.equals(old)) {
            SkillworksAttachments.PROGRESSION.set(entity, all.withTree(tree.id(), next));
        }

        if (result.pending()) {
            PENDING.computeIfAbsent(entity, ignored -> new HashSet<>()).add(tree.id());
        } else {
            clearPending(entity, tree.id());
        }
    }

    public static void resumePending(LivingEntity entity) {
        if (entity.level().isClientSide || !SkillworksAttachments.PROGRESSION.has(entity)) {
            return;
        }

        ProgressionData progression = SkillworksAttachments.PROGRESSION.get(entity);
        for (SkillTree tree : SkillRegistry.trees()) {
            TreeData data = progression.tree(tree.id());
            if (tree.available().test(entity) && data.level() < tree.maxLevel()
                    && data.experience() >= tree.leveling().checkedExperience(data.level())) {
                PENDING.computeIfAbsent(entity, ignored -> new HashSet<>()).add(tree.id());
            }
        }
    }

    public static void tick(MinecraftServer server) {
        for (LivingEntity entity : new ArrayList<>(PENDING.keySet())) {
            if (entity == null || entity.isRemoved()) {
                PENDING.remove(entity);
                continue;
            }

            if (entity.getServer() != server) {
                continue;
            }

            Set<ResourceLocation> trees = PENDING.get(entity);
            if (trees == null) {
                continue;
            }

            for (ResourceLocation id : Set.copyOf(trees)) {
                SkillTree tree = SkillRegistry.tree(id);
                if (tree == null) {
                    clearPending(entity, id);
                } else {
                    advance(entity, tree, 0);
                }
            }
        }
    }

    public static void clear() {
        PENDING.clear();
    }

    private static void clearPending(LivingEntity entity, ResourceLocation tree) {
        Set<ResourceLocation> trees = PENDING.get(entity);
        if (trees != null) {
            trees.remove(tree);
            if (trees.isEmpty()) {
                PENDING.remove(entity);
            }
        }
    }

    public static void removeExperience(LivingEntity entity, SkillTree tree, long amount) {
        if (entity.level().isClientSide || amount <= 0 || !SkillworksAttachments.PROGRESSION.has(entity)) {
            return;
        }

        ProgressionData all = SkillworksAttachments.PROGRESSION.get(entity);
        TreeData old = all.tree(tree.id());
        TreeData next = new TreeData(old.level(), old.experience() - Math.min(amount, old.experience()), old.skillPoints(), old.perkPoints(), old.skills());
        SkillworksAttachments.PROGRESSION.set(entity, all.withTree(tree.id(), next));
    }

    public static void setLevel(LivingEntity entity, SkillTree tree, int level) {
        if (entity.level().isClientSide) {
            return;
        }

        int target = Math.max(1, Math.min(tree.maxLevel(), level));
        ProgressionData all = SkillworksAttachments.PROGRESSION.get(entity);
        TreeData old = all.tree(tree.id());
        long experience = target >= tree.maxLevel() ? 0 : Math.min(old.experience(), tree.leveling().checkedExperience(target) - 1);
        SkillworksAttachments.PROGRESSION.set(entity, all.withTree(tree.id(), new TreeData(target, experience, old.skillPoints(), old.perkPoints(), old.skills())));
        clearPending(entity, tree.id());
    }

    public static void addPoints(LivingEntity entity, SkillTree tree, PointType type, int amount) {
        if (entity.level().isClientSide) {
            return;
        }

        ProgressionData all = SkillworksAttachments.PROGRESSION.get(entity);
        TreeData old = all.tree(tree.id());
        SkillworksAttachments.PROGRESSION.set(entity, all.withTree(tree.id(), old.withPoints(type, clamp((long) old.points(type) + amount))));
    }

    private static int clamp(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }
}
