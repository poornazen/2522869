package wildliferescue;

import java.util.List;

/** Plain data holder for a new incident report (used for single and concurrent reporting). */
public class IncidentRequest {
    private final String animalType;
    private final String condition;
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final List<String> specialRequirements;
    private final String reporterContact;

    public IncidentRequest(String animalType, String condition, String location, int animalCount,
                           boolean immediateDanger, List<String> specialRequirements,
                           String reporterContact) {
        this.animalType = animalType;
        this.condition = condition;
        this.location = location;
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements;
        this.reporterContact = reporterContact;
    }

    public String getAnimalType() { return animalType; }
    public String getCondition() { return condition; }
    public String getLocation() { return location; }
    public int getAnimalCount() { return animalCount; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<String> getSpecialRequirements() { return specialRequirements; }
    public String getReporterContact() { return reporterContact; }
}
