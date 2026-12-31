package dev.badger.mcmmo.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The one treasure table, shared by Archaeology and Treasure Hunter.
 *
 * <p>One table on purpose. A sherd found in gravel and a sherd reeled out of a lake are the same
 * sherd, and two tables would have meant two sets of figures drifting apart. The two skills differ
 * only in how often they roll on it, which is the one thing that genuinely does differ: a shovel
 * swing takes a quarter of a second and a cast takes fifteen.
 *
 * <p>The file lives beside the skill files with a leading underscore in its name, which keeps the
 * skill loader from mistaking it for a thirteenth skill while still letting the build copy it in
 * with the rest.
 */
public final class TreasureTable {

    /** One band of the table: a weight, and everything that can come out of it. */
    public record Tier(String id, String name, int weight, List<String> items) {
    }

    private static final String RESOURCE = "/mcmmo_fabric/skills/_treasure.json";

    private final List<Tier> tiers;
    private final int totalWeight;

    private TreasureTable(List<Tier> tiers) {
        this.tiers = tiers;
        int sum = 0;
        for (Tier tier : tiers) {
            sum += tier.weight();
        }
        this.totalWeight = sum;
    }

    /**
     * Reads the table out of the jar.
     *
     * <p>A missing or broken file is not fatal: the two perks that read it simply find nothing and
     * do nothing, which is better than a server that will not start over a loot table.
     */
    public static TreasureTable loadFromResources() {
        try (InputStream in = TreasureTable.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                return new TreasureTable(List.of());
            }
            JsonObject root = JsonParser.parseReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<Tier> read = new ArrayList<>();
            JsonElement array = root.get("tiers");
            if (array != null && array.isJsonArray()) {
                for (JsonElement element : array.getAsJsonArray()) {
                    JsonObject tier = element.getAsJsonObject();
                    List<String> items = new ArrayList<>();
                    JsonElement list = tier.get("items");
                    if (list != null && list.isJsonArray()) {
                        for (JsonElement item : (JsonArray) list) {
                            items.add(item.getAsString());
                        }
                    }
                    if (items.isEmpty()) {
                        continue;
                    }
                    read.add(new Tier(
                            tier.get("id").getAsString(),
                            tier.has("name") ? tier.get("name").getAsString()
                                    : tier.get("id").getAsString(),
                            tier.has("weight") ? tier.get("weight").getAsInt() : 0,
                            List.copyOf(items)));
                }
            }
            return new TreasureTable(List.copyOf(read));
        } catch (IOException e) {
            throw new UncheckedIOException("could not read the treasure table", e);
        }
    }

    public boolean isEmpty() {
        return tiers.isEmpty() || totalWeight <= 0;
    }

    public List<Tier> tiers() {
        return tiers;
    }

    /**
     * Rolls one find: a tier by weight, then one of its items evenly.
     *
     * @return the item's id, or empty when the table could not be read
     */
    public Optional<String> roll(RandomSource random) {
        if (isEmpty()) {
            return Optional.empty();
        }
        int pick = random.nextInt(totalWeight);
        for (Tier tier : tiers) {
            pick -= tier.weight();
            if (pick < 0) {
                List<String> items = tier.items();
                return Optional.of(items.get(random.nextInt(items.size())));
            }
        }
        return Optional.empty();
    }

    /** Which tier an item belongs to, for saying so when it is found. */
    public Optional<Tier> tierOf(String itemId) {
        for (Tier tier : tiers) {
            if (tier.items().contains(itemId)) {
                return Optional.of(tier);
            }
        }
        return Optional.empty();
    }
}
