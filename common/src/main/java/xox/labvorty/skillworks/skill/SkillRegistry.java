package xox.labvorty.skillworks.skill;

import net.minecraft.resources.ResourceLocation;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SkillRegistry {
    private static final Map<ResourceLocation, SkillTree> TREES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Skill> SKILLS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, String> COMPATIBILITY_VERSIONS = new LinkedHashMap<>();
    private static final Set<ResourceLocation> DISABLED_TREES = new HashSet<>();
    private static boolean frozen;
    private static String fingerprint;

    private SkillRegistry() {
    }

    public static synchronized SkillTree registerTree(SkillTree tree) {
        checkOpen();
        if (DISABLED_TREES.contains(tree.id())) {
            return tree;
        }
        if (TREES.putIfAbsent(tree.id(), tree) != null) {
            throw new IllegalArgumentException("Duplicate tree: " + tree.id());
        }
        return tree;
    }

    public static synchronized Skill register(Skill skill) {
        checkOpen();
        if (DISABLED_TREES.contains(skill.treeId())) {
            return skill;
        }
        if (SKILLS.putIfAbsent(skill.id(), skill) != null) {
            throw new IllegalArgumentException("Duplicate skill: " + skill.id());
        }
        return skill;
    }

    public static synchronized void disableTree(ResourceLocation treeId) {
        checkOpen();
        DISABLED_TREES.add(treeId);
        TREES.remove(treeId);
        SKILLS.values().removeIf(skill -> skill.treeId().equals(treeId));
    }

    public static synchronized void registerCompatibilityVersion(ResourceLocation owner, String version) {
        checkOpen();
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Empty compatibility version");
        }
        if (COMPATIBILITY_VERSIONS.putIfAbsent(owner, version) != null) {
            throw new IllegalArgumentException("Duplicate compatibility version: " + owner);
        }
    }

    public static synchronized void freeze() {
        if (frozen) {
            return;
        }

        for (Skill skill : SKILLS.values()) {
            if (!TREES.containsKey(skill.treeId())) {
                throw new IllegalStateException("Unknown tree: " + skill.treeId());
            }

            for (SkillConnection connection : skill.connections()) {
                Skill target = SKILLS.get(connection.target());
                if (target == null || !target.treeId().equals(skill.treeId()) || target.id().equals(skill.id())) {
                    throw new IllegalStateException("Invalid connection: " + skill.id() + " -> " + connection.target());
                }

                if (connection.type() == SkillConnection.Type.REQUIRED_LEVEL && connection.level() > target.maxLevel()) {
                    throw new IllegalStateException("Impossible required level: " + skill.id());
                }
            }
        }

        fingerprint = calculateFingerprint();
        frozen = true;
    }

    public static synchronized String fingerprint() {
        freeze();
        return fingerprint;
    }

    private static String calculateFingerprint() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            append(digest, "skillworks-registry-v1");
            COMPATIBILITY_VERSIONS.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
                    .forEach(entry -> append(digest, "version", entry.getKey(), entry.getValue()));
            for (SkillTree tree : TREES.values().stream()
                    .sorted(Comparator.comparing(tree -> tree.id().toString())).toList()) {
                append(digest, "tree", tree.id());
            }

            for (Skill skill : SKILLS.values().stream()
                    .sorted(Comparator.comparing(skill -> skill.id().toString())).toList()) {
                append(digest, "skill", skill.id(), skill.treeId(), skill.maxLevel(), skill.pointType());

                for (SkillConnection connection : skill.connections().stream()
                        .sorted(Comparator.comparing((SkillConnection value) -> value.target().toString())
                                .thenComparing(value -> value.type().name())
                                .thenComparingInt(SkillConnection::level)).toList()) {
                    append(digest, connection.target(), connection.type(), connection.level());
                }
            }

            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private static void append(MessageDigest digest, Object... values) {
        for (Object value : values) {
            byte[] bytes = String.valueOf(value).getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
            digest.update(bytes);
        }
    }

    private static void checkOpen() {
        if (frozen) {
            throw new IllegalStateException("Skill registry is frozen");
        }
    }

    public static SkillTree tree(ResourceLocation id) {
        return TREES.get(id);
    }

    public static Skill skill(ResourceLocation id) {
        return SKILLS.get(id);
    }

    public static List<SkillTree> trees() {
        return List.copyOf(TREES.values());
    }

    public static List<Skill> skills(ResourceLocation treeId) {
        return SKILLS.values().stream().filter(s -> s.treeId().equals(treeId)).toList();
    }
}
