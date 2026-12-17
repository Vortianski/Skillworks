package xox.labvorty.skillworks.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.api.SkillworksAPI;
import xox.labvorty.skillworks.data.SkillManager;
import xox.labvorty.skillworks.data.TreeData;
import xox.labvorty.skillworks.level.LevelManager;
import xox.labvorty.skillworks.skill.PointType;
import xox.labvorty.skillworks.skill.Skill;
import xox.labvorty.skillworks.skill.SkillRegistry;
import xox.labvorty.skillworks.skill.SkillTree;

public final class SkillworksCommands {
    private SkillworksCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("skillworks")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("xp").then(target().then(tree().then(
                Commands.argument("amount", LongArgumentType.longArg(1))
                .executes(context -> experience(context, false))))))
                .then(Commands.literal("remove_xp").then(target().then(tree().then(
                Commands.argument("amount", LongArgumentType.longArg(1))
                .executes(context -> experience(context, true))))))
                .then(Commands.literal("points").then(target().then(tree()
                .then(Commands.literal("skill").then(Commands.argument("amount", IntegerArgumentType.integer())
                .executes(context -> points(context, PointType.SKILL))))
                .then(Commands.literal("perk").then(Commands.argument("amount", IntegerArgumentType.integer())
                .executes(context -> points(context, PointType.PERK)))))))
                .then(Commands.literal("level").then(target().then(tree().then(
                Commands.argument("level", IntegerArgumentType.integer(1))
                .executes(SkillworksCommands::setLevel)))))
                .then(Commands.literal("upgrade").then(target().then(skill().executes(context -> upgrade(context, false)))))
                .then(Commands.literal("downgrade").then(target().then(skill().executes(context -> upgrade(context, true)))))
                .then(Commands.literal("reset").then(target().then(tree().executes(context -> reset(context, false)))))
                .then(Commands.literal("respec").then(target().then(tree().executes(context -> reset(context, true)))))
                .then(Commands.literal("inspect").then(target().then(tree().executes(SkillworksCommands::inspectTree))
                .executes(SkillworksCommands::inspectAll))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> target() {
        // The original player selector syntax still works, while NPCs can also be inspected.
        return Commands.argument("target", EntityArgument.entity());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> tree() {
        return Commands.argument("tree", ResourceLocationArgument.id())
                .suggests((context, builder) -> {
            SkillRegistry.trees().forEach(tree -> builder.suggest(tree.id().toString()));
            return builder.buildFuture();
        });
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> skill() {
        return Commands.argument("skill", ResourceLocationArgument.id())
                .suggests((context, builder) -> {
            SkillRegistry.trees().forEach(tree -> SkillRegistry.skills(tree.id())
                    .forEach(skill -> builder.suggest(skill.id().toString())));
            return builder.buildFuture();
        });
    }

    private static LivingEntity entity(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (EntityArgument.getEntity(context, "target") instanceof LivingEntity living) {
            return living;
        }
        context.getSource().sendFailure(Component.literal("Target must be a living entity"));
        return null;
    }

    private static SkillTree tree(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        SkillTree tree = SkillRegistry.tree(ResourceLocationArgument.getId(context, "tree"));
        if (tree == null) {
            context.getSource().sendFailure(Component.literal("Unknown skill tree"));
        }
        return tree;
    }

    private static int experience(CommandContext<CommandSourceStack> context, boolean remove) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        SkillTree tree = tree(context);
        if (entity == null || tree == null) {
            return 0;
        }
        long amount = LongArgumentType.getLong(context, "amount");
        if (remove) {
            LevelManager.removeExperience(entity, tree, amount);
        } else {
            LevelManager.addExperience(entity, tree, amount);
        }
        return success(context);
    }

    private static int points(CommandContext<CommandSourceStack> context, PointType type) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        SkillTree tree = tree(context);
        if (entity == null || tree == null) {
            return 0;
        }
        LevelManager.addPoints(entity, tree, type, IntegerArgumentType.getInteger(context, "amount"));
        return success(context);
    }

    private static int setLevel(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        SkillTree tree = tree(context);
        if (entity == null || tree == null) {
            return 0;
        }
        LevelManager.setLevel(entity, tree, IntegerArgumentType.getInteger(context, "level"));
        return success(context);
    }

    private static int upgrade(CommandContext<CommandSourceStack> context, boolean downgrade) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        Skill skill = SkillRegistry.skill(ResourceLocationArgument.getId(context, "skill"));
        if (entity == null || skill == null) {
            context.getSource().sendFailure(Component.literal("Unknown skill or invalid target"));
            return 0;
        }
        boolean changed = downgrade ? SkillManager.downgrade(entity, skill) : SkillManager.upgrade(entity, skill);
        if (!changed) {
            context.getSource().sendFailure(Component.literal("Skill requirements or point balance prevent this change"));
            return 0;
        }
        return success(context);
    }

    private static int reset(CommandContext<CommandSourceStack> context, boolean skillsOnly) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        SkillTree tree = tree(context);
        if (entity == null || tree == null) {
            return 0;
        }
        if (skillsOnly) {
            SkillManager.resetSkills(entity, tree);
        } else {
            SkillManager.reset(entity, tree);
        }
        return success(context);
    }

    private static int inspectTree(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        SkillTree tree = tree(context);
        return entity == null || tree == null ? 0 : report(context, entity, tree);
    }

    private static int inspectAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        LivingEntity entity = entity(context);
        if (entity == null) {
            return 0;
        }
        for (SkillTree tree : SkillRegistry.trees()) {
            report(context, entity, tree);
        }
        return 1;
    }

    private static int success(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.literal("Skillworks progression updated."), false);
        return 1;
    }

    private static int report(CommandContext<CommandSourceStack> context, LivingEntity entity, SkillTree tree) {
        TreeData data = SkillworksAPI.getTreeData(entity, tree.id());
        context.getSource().sendSuccess(() -> Component.literal(tree.id() + " | Level " + data.level()
                + " | XP " + data.experience() + " | Skill points " + data.skillPoints()
                + " | Perk points " + data.perkPoints()), false);

        for (Skill skill : SkillRegistry.skills(tree.id())) {
            int rank = data.skillLevel(skill.id());
            if (rank > 0) {
                context.getSource().sendSuccess(() -> Component.literal("  " + skill.id()
                        + ": " + rank + "/" + skill.maxLevel()), false);
            }
        }
        return 1;
    }
}
