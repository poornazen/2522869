package wildliferescue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A reported wildlife rescue incident. */
public class RescueIncident {
    private final String incidentId;
    private final Animal animal;
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final List<String> specialRequirements;
    private final String reporterContact;
    private final LocalDateTime reportedAt;

    private volatile IncidentStatus status = IncidentStatus.PENDING_ASSIGNMENT;
    private volatile Priority priority = Priority.LOW;
    private volatile int priorityScore;
    private volatile LocalDateTime completedAt;
    private volatile String notes = "";
    private volatile String assignedTeamId;

    /** Creates a brand-new incident stamped with the current time. */
    public RescueIncident(String incidentId, Animal animal, String location, int animalCount,
                          boolean immediateDanger, List<String> specialRequirements,
                          String reporterContact) throws RescueException {
        this(incidentId, animal, location, animalCount, immediateDanger, specialRequirements,
                reporterContact, LocalDateTime.now().withNano(0));
    }

    /** Full constructor; also used when loading from CSV (keeps the original report time). */
    public RescueIncident(String incidentId, Animal animal, String location, int animalCount,
                          boolean immediateDanger, List<String> specialRequirements,
                          String reporterContact, LocalDateTime reportedAt) throws RescueException {
        if (incidentId == null || incidentId.isBlank()) throw new RescueException("Incident ID is required");
        if (location == null || location.isBlank()) throw new MissingLocationException("Location is required");
        if (animalCount < 1) throw new RescueException("Number of animals must be at least 1");
        this.incidentId = incidentId.trim();
        this.animal = animal;
        this.location = location.trim();
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = new ArrayList<>(specialRequirements);
        this.reporterContact = reporterContact == null ? "" : reporterContact.trim();
        this.reportedAt = reportedAt;
    }

    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public String getLocation() { return location; }
    public int getAnimalCount() { return animalCount; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<String> getSpecialRequirements() { return new ArrayList<>(specialRequirements); }
    public String getReporterContact() { return reporterContact; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public IncidentStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public int getPriorityScore() { return priorityScore; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getNotes() { return notes; }
    public String getAssignedTeamId() { return assignedTeamId; }

    public void setPriority(Priority priority, int score) { this.priority = priority; this.priorityScore = score; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes; }
    public void setAssignedTeamId(String assignedTeamId) { this.assignedTeamId = assignedTeamId; }

    @Override
    public String toString() {
        return String.format("%s | %-8s | %-9s | %-20s | %s | %s", incidentId, priority, animal.getAnimalType(),
                location, status, assignedTeamId == null ? "-" : assignedTeamId);
    }
}
