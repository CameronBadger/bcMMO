package dev.badger.bcmmo.data;

/** One step of a ranked perk: at and above {@code level}, the perk is worth {@code value}. */
public record Rank(int level, double value, String note) implements Comparable<Rank> {
    @Override
    public int compareTo(Rank other) {
        return Integer.compare(level, other.level);
    }
}
