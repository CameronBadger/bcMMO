package dev.badger.mcmmo.data;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The twelve skills, loaded once at start-up.
 *
 * <p>The files are copied into the jar from {@code data/skills} by the build, so the mod and the
 * balance workbench read the same bytes. A missing or malformed file is a hard failure: a server
 * running on half a rule set is worse than a server that refuses to start.
 */
public final class SkillRegistry {
    /** The canonical order, used by the commands and by every listing. */
    public static final List<String> SKILL_IDS = List.of(
            "mining", "woodcutting", "excavation", "herbalism", "fishing",
            "swords", "axes", "archery", "maces", "acrobatics",
            "smithing", "alchemy"
    );

    private static final String RESOURCE_ROOT = "/mcmmo_fabric/skills/";

    private final Map<String, SkillDefinition> skills;

    private SkillRegistry(Map<String, SkillDefinition> skills) {
        this.skills = skills;
    }

    public static SkillRegistry loadFromResources() {
        Map<String, SkillDefinition> loaded = new LinkedHashMap<>();
        for (String id : SKILL_IDS) {
            String path = RESOURCE_ROOT + id + ".json";
            try (InputStream in = SkillRegistry.class.getResourceAsStream(path)) {
                if (in == null) {
                    throw new IOException("missing skill file on the classpath: " + path);
                }
                SkillDefinition definition = SkillDefinition.read(in);
                if (!definition.id.equals(id)) {
                    throw new IOException(path + " declares skill id '" + definition.id + "'");
                }
                loaded.put(id, definition);
            } catch (IOException e) {
                throw new UncheckedIOException("could not load skill '" + id + "'", e);
            }
        }
        return new SkillRegistry(Map.copyOf(loaded));
    }

    /** Used by the standalone maths test, which reads the files from disk. */
    public static SkillRegistry of(Map<String, SkillDefinition> skills) {
        return new SkillRegistry(Map.copyOf(skills));
    }

    public Optional<SkillDefinition> get(String id) {
        return Optional.ofNullable(skills.get(id));
    }

    public SkillDefinition getOrThrow(String id) {
        SkillDefinition definition = skills.get(id);
        if (definition == null) {
            throw new IllegalArgumentException("no such skill: " + id);
        }
        return definition;
    }

    public Set<String> ids() {
        return skills.keySet();
    }

    public List<SkillDefinition> all() {
        return SKILL_IDS.stream().map(skills::get).filter(java.util.Objects::nonNull).toList();
    }

    /** Every skill that can earn experience from breaking the given block. */
    public List<SkillDefinition> skillsForBlock(String blockId) {
        return all().stream().filter(s -> s.xp.sources.containsKey(blockId)).toList();
    }

    /** Every skill that earns experience from dealing damage. */
    public List<SkillDefinition> combatSkills() {
        return all().stream().filter(s -> s.xp.perDamagePoint > 0.0).toList();
    }
}
