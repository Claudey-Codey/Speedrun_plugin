package dev.dueley.fabric;

/** The game mode of a match, chosen with the toggle in the seed menu. Worlds are the same in both. */
public enum MatchMode {
    /** A normal match: everyone starts with nothing. */
    VANILLA("Vanilla", "<green>"),
    /** Starting kit (stone tools, steak, logs) and three craftable Hoplite items with abilities. */
    HOPLITIFIED("Hoplitified", "<gold>");

    private final String displayName;
    private final String color;

    MatchMode(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String displayName() {
        return displayName;
    }

    /** MiniMessage colour tag of this mode, e.g. {@code <gold>}. */
    public String color() {
        return color;
    }

    public MatchMode other() {
        return this == VANILLA ? HOPLITIFIED : VANILLA;
    }
}
