package com.logismart.delivery_optimizer.model;

/** Order priority. A lower rank is more urgent, so HIGH comes out of a PriorityQueue first. */
public enum Priority {
    HIGH(0), MEDIUM(1), LOW(2);

    private final int rank;

    Priority(int rank) { this.rank = rank; }

    public int rank() { return rank; }

    public static Priority parse(String text) {
        return switch (text.trim().toLowerCase()) {
            case "high" -> HIGH;
            case "medium" -> MEDIUM;
            case "low" -> LOW;
            default -> throw new IllegalArgumentException("Unknown priority: " + text);
        };
    }
}
