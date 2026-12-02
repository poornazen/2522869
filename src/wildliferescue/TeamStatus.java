package wildliferescue;

/** Current status of a rescue team. */
public enum TeamStatus {
    AVAILABLE("Available"), ASSIGNED("Assigned"), UNAVAILABLE("Unavailable");

    private final String label;

    TeamStatus(String label) { this.label = label; }

    public static TeamStatus fromString(String text) {
        String t = text == null ? "" : text.trim();
        for (TeamStatus s : values()) {
            if (s.name().equalsIgnoreCase(t)) return s;
        }
        throw new IllegalArgumentException("Invalid team status: '" + text + "'");
    }

    @Override
    public String toString() { return label; }
}
