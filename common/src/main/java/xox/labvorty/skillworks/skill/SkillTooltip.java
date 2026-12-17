package xox.labvorty.skillworks.skill;

import net.minecraft.network.chat.Component;
import xox.labvorty.skillworks.data.TreeData;

import java.util.List;

@FunctionalInterface
public interface SkillTooltip {
    SkillTooltip EMPTY = context -> List.of();

    List<Component> getLines(Context context);

    record Context(
            Skill skill,
            TreeData data,
            int rank,
            int upgradeCost,
            boolean canUpgrade,
            boolean canDowngrade,
            List<Boolean> requirements
    ) {
        public Context {
            requirements = List.copyOf(requirements);
        }

        public int nextRank() {
            return rank >= skill.maxLevel() ? rank : rank + 1;
        }

        public boolean maxed() {
            return rank >= skill.maxLevel();
        }
    }
}
