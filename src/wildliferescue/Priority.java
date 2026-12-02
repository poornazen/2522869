package wildliferescue;

/** Incident priority categories. Higher rank = more urgent. */
public enum Priority {
    CRITICAL(4, "Critical"), HIGH(3, "High"), MEDIUM(2, "Medium"), LOW(1, "Low");

    private final int rank;
    private final String label;

    Priority(int rank, String label) { this.rank = rank; this.label = label; }

    public int getRank() { return rank; }

    public static Priority fromString(String text) throws InvalidPriorityException {
        if (text != null) {
            for (Priority p : values()) {
                if (p.name().equalsIgnoreCase(text.trim()) || p.label.equalsIgnoreCase(text.trim())) {
                    return p;
                }
            }
        }
        throw new InvalidPriorityException("Invalid priority: '" + text + "'");
    }

    @Override
    public String toString() { return label; }
}
