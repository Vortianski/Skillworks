package xox.labvorty.skillworks.network;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.data.SkillManager;
import xox.labvorty.skillworks.data.TreeData;
import xox.labvorty.skillworks.init.SkillworksAttachments;
import xox.labvorty.skillworks.skill.Skill;
import xox.labvorty.skillworks.skill.SkillRegistry;
import xox.labvorty.skillworks.skill.SkillTree;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record SkillStatePayload(String playerId, Map<ResourceLocation, TreeState> trees, Map<ResourceLocation, State> skills) implements CustomPacketPayload {
    public static final Type<SkillStatePayload> TYPE = new Type<>(SkillworksMod.id("skill_state"));
    private static final Codec<SkillStatePayload> DATA_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("player").forGetter(SkillStatePayload::playerId),
            Codec.unboundedMap(ResourceLocation.CODEC, TreeState.CODEC).fieldOf("trees").forGetter(SkillStatePayload::trees),
            Codec.unboundedMap(ResourceLocation.CODEC, State.CODEC).fieldOf("skills").forGetter(SkillStatePayload::skills)
    ).apply(instance, SkillStatePayload::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkillStatePayload> CODEC = ByteBufCodecs.fromCodecWithRegistries(DATA_CODEC);

    public SkillStatePayload {
        trees = Map.copyOf(trees);
        skills = Map.copyOf(skills);
    }

    public static SkillStatePayload capture(ServerPlayer player) {
        Map<ResourceLocation, TreeState> trees = new LinkedHashMap<>();
        Map<ResourceLocation, State> skills = new LinkedHashMap<>();
        for (SkillTree tree : SkillRegistry.trees()) {
            boolean available = tree.available().test(player);
            TreeData data = SkillworksAttachments.PROGRESSION.has(player)
                    ? SkillworksAttachments.PROGRESSION.get(player).tree(tree.id()) : TreeData.EMPTY;
            boolean maxed = data.level() >= tree.maxLevel();
            long requiredExperience = maxed ? 0 : tree.leveling().checkedExperience(data.level());
            trees.put(tree.id(), new TreeState(available, requiredExperience, maxed));
            if (!available) {
                continue;
            }
            for (Skill skill : SkillRegistry.skills(tree.id())) {
                boolean visible = skill.visible().test(player, data);
                if (!visible) {
                    continue;
                }
                List<Boolean> requirements = skill.requirements().stream()
                        .map(requirement -> requirement.test(player, data))
                        .toList();
                int rank = data.skillLevel(skill.id());
                int upgradeCost = rank >= skill.maxLevel() ? 1 : skill.cost(rank);
                skills.put(skill.id(), new State(
                        SkillManager.canUpgrade(player, skill),
                        SkillManager.canDowngrade(player, skill),
                        requirements,
                        upgradeCost
                ));
            }
        }
        return new SkillStatePayload(player.getUUID().toString(), trees, skills);
    }

    @Override
    public Type<SkillStatePayload> type() {
        return TYPE;
    }

    public record TreeState(boolean available, long requiredExperience, boolean maxed) {
        public static final Codec<TreeState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.fieldOf("available").forGetter(TreeState::available),
                Codec.LONG.fieldOf("required_experience").forGetter(TreeState::requiredExperience),
                Codec.BOOL.fieldOf("maxed").forGetter(TreeState::maxed)
        ).apply(instance, TreeState::new));
    }

    public record State(boolean canUpgrade, boolean canDowngrade, List<Boolean> requirements, int upgradeCost) {
        public static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.fieldOf("upgrade").forGetter(State::canUpgrade),
                Codec.BOOL.fieldOf("downgrade").forGetter(State::canDowngrade),
                Codec.BOOL.listOf().fieldOf("requirements").forGetter(State::requirements),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("upgrade_cost").forGetter(State::upgradeCost)
        ).apply(instance, State::new));

        public State {
            requirements = List.copyOf(requirements);
        }
    }
}
