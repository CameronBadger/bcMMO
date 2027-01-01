package dev.badger.bcmmo.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** One whole skill, read straight from its file in {@code data/skills}. */
public final class SkillDefinition {
    public final String id;
    public final String displayName;
    public final String description;
    public final XpTable xp;
    public final List<Perk> perks;
    public final List<Milestone> milestones;
    private final Ability activeAbility;

    private SkillDefinition(String id, String displayName, String description, XpTable xp,
                            List<Perk> perks, List<Milestone> milestones, Ability activeAbility) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.xp = xp;
        this.perks = perks;
        this.milestones = milestones;
        this.activeAbility = activeAbility;
    }

    public static SkillDefinition read(InputStream in) throws IOException {
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

            List<Perk> perks = new ArrayList<>();
            JsonElement perkArray = root.get("perks");
            if (perkArray != null && perkArray.isJsonArray()) {
                for (JsonElement e : perkArray.getAsJsonArray()) {
                    perks.add(Perk.read(e.getAsJsonObject()));
                }
            }

            List<Milestone> milestones = new ArrayList<>();
            JsonElement milestoneArray = root.get("milestones");
            if (milestoneArray != null && milestoneArray.isJsonArray()) {
                for (JsonElement e : milestoneArray.getAsJsonArray()) {
                    milestones.add(Milestone.read(e.getAsJsonObject()));
                }
            }
            milestones.sort((a, b) -> Integer.compare(a.level(), b.level()));

            JsonObject ability = Json.obj(root, "active_ability");
            JsonObject xpObject = Json.obj(root, "xp");
            if (xpObject == null) {
                throw new IOException("skill file has no xp block");
            }

            return new SkillDefinition(
                    root.get("skill").getAsString(),
                    Json.str(root, "display_name", root.get("skill").getAsString()),
                    Json.str(root, "description", ""),
                    XpTable.read(xpObject),
                    List.copyOf(perks),
                    List.copyOf(milestones),
                    ability == null ? null : Ability.read(ability)
            );
        }
    }

    public Optional<Ability> activeAbility() {
        return Optional.ofNullable(activeAbility);
    }

    public Optional<Perk> perk(String perkId) {
        return perks.stream().filter(p -> p.id.equals(perkId)).findFirst();
    }

    /** Every milestone already reached at this level. */
    public List<Milestone> milestonesAt(double level) {
        return milestones.stream().filter(m -> level >= m.level()).toList();
    }

    /** The next milestone still ahead, if there is one. */
    public Optional<Milestone> nextMilestone(double level) {
        return milestones.stream().filter(m -> level < m.level()).findFirst();
    }
}
