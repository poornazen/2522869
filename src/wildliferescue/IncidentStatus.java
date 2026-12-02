package wildliferescue;

/** Life-cycle states of a rescue incident. */
public enum IncidentStatus {
    PENDING_ASSIGNMENT("Pending Assignment"), IN_PROGRESS("In Progress"),
    COMPLETED("Completed"), CANCELLED("Cancelled");

    private final String label;

    IncidentStatus(String label) { this.label = label; }

    public static IncidentStatus fromString(String text) {
        String t = text == null ? "" : text.trim().replace(' ', '_');
        for (IncidentStatus s : values()) {
            if (s.name().equalsIgnoreCase(t)) return s;
        }
        throw new IllegalArgumentException("Invalid incident status: '" + text + "'");
    }

    @Override
    public String toString() { return label; }
}
