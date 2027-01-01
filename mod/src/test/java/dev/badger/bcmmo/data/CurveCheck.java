package dev.badger.bcmmo.data;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Checks the mod's maths against the balance workbench without starting Minecraft.
 *
 * <p>Nothing in {@code dev.badger.bcmmo.data} touches a Minecraft class, so this runs on any
 * recent JDK with only Gson on the classpath. It prints the same figures the pacing sweep prints,
 * so the two can be compared line by line.
 *
 * <pre>
 *   javac -cp gson.jar -d out $(find src/main/java/dev/badger/bcmmo/data -name '*.java') \
 *         src/test/java/dev/badger/bcmmo/data/CurveCheck.java
 *   java  -cp "out;gson.jar" dev.badger.bcmmo.data.CurveCheck ../data/skills
 * </pre>
 */
public final class CurveCheck {
    private static final int[] HOURS = {10, 50, 100, 250, 500, 1000};

    public static void main(String[] args) throws IOException {
        String dir = args.length > 0 ? args[0] : "../data/skills";

        Map<String, SkillDefinition> loaded = new LinkedHashMap<>();
        for (String id : SkillRegistry.SKILL_IDS) {
            try (InputStream in = new FileInputStream(dir + "/" + id + ".json")) {
                loaded.put(id, SkillDefinition.read(in));
            }
        }
        SkillRegistry registry = SkillRegistry.of(loaded);
        System.out.println("loaded " + registry.ids().size() + " skills from " + dir);

        System.out.println();
        System.out.println("=== PACE (level reached after N hours of total play) ===");
        StringBuilder head = new StringBuilder(pad("skill", 13));
        for (int h : HOURS) {
            head.append(padLeft(h + "h", 8));
        }
        head.append("   knee at");
        System.out.println(head);

        for (SkillDefinition skill : registry.all()) {
            StringBuilder row = new StringBuilder(pad(skill.displayName, 13));
            for (int h : HOURS) {
                double level = Math.max(1.0, h * skill.xp.estimatedXpPerHour / skill.xp.base);
                row.append(padLeft(String.valueOf(Math.round(level)), 8));
            }
            double kneeHours = 1000 * skill.xp.base / skill.xp.estimatedXpPerHour;
            row.append("   ").append(Math.round(kneeHours)).append(" h");
            System.out.println(row);
        }

        System.out.println();
        System.out.println("=== PERK VALUES AT LEVELS 1, 500, 1000, 5000 ===");
        for (SkillDefinition skill : registry.all()) {
            for (Perk perk : skill.perks) {
                System.out.printf("%-13s %-20s %10s %10s %10s %10s  %s%n",
                        skill.displayName, perk.name,
                        show(perk.valueAt(1)), show(perk.valueAt(500)),
                        show(perk.valueAt(1000)), show(perk.valueAt(5000)),
                        perk.unit);
            }
        }

        System.out.println();
        System.out.println("=== LEVEL ROUND TRIP (experience to level and back) ===");
        boolean ok = true;
        for (SkillDefinition skill : registry.all()) {
            for (int level : new int[]{0, 1, 150, 999, 1000, 1001, 12345}) {
                double total = skill.xp.totalXpForLevel(level);
                int back = skill.xp.levelFor(total);
                if (back != level) {
                    ok = false;
                    System.out.printf("  MISMATCH %s level %d -> %.1f xp -> level %d%n",
                            skill.id, level, total, back);
                }
            }
        }
        System.out.println(ok ? "  every level survives the round trip" : "  ROUND TRIP FAILED");

        System.out.println();
        System.out.println("=== FADING SOURCES (share of the payout still counted) ===");
        for (SkillDefinition skill : registry.all()) {
            for (Map.Entry<String, Double> entry : skill.xp.fadingHalfLevel.entrySet()) {
                System.out.printf("%-13s %-28s half at %-6.0f  l1 %.2f  l%.0f %.2f  l2000 %.2f%n",
                        skill.displayName, entry.getKey(), entry.getValue(),
                        skill.xp.fadeMultiplier(entry.getKey(), 1),
                        entry.getValue(),
                        skill.xp.fadeMultiplier(entry.getKey(), entry.getValue()),
                        skill.xp.fadeMultiplier(entry.getKey(), 2000));
            }
        }
    }

    private static String show(double v) {
        return Double.isNaN(v) ? "switch" : String.format("%.2f", v);
    }

    private static String pad(String s, int n) {
        return s.length() >= n ? s : s + " ".repeat(n - s.length());
    }

    private static String padLeft(String s, int n) {
        return s.length() >= n ? s : " ".repeat(n - s.length()) + s;
    }
}
