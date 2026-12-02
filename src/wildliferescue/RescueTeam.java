package wildliferescue;

import java.util.ArrayList;
import java.util.List;

/** A rescue team with its skills, equipment and workload (encapsulated, thread-safe state). */
public class RescueTeam {
    private final String teamId;
    private final String name;
    private final List<String> members;
    private final List<String> animalCategories;
    private final List<String> skills;
    private final List<Equipment> equipment;
    private final int maxIncidents;
    private TeamStatus status;
    private int currentWorkload;

    public RescueTeam(String teamId, String name, List<String> members, List<String> animalCategories,
                      List<String> skills, List<Equipment> equipment, TeamStatus status,
                      int maxIncidents, int currentWorkload) throws InvalidTeamException {
        if (teamId == null || teamId.isBlank()) throw new InvalidTeamException("Team ID is required");
        if (name == null || name.isBlank()) throw new InvalidTeamException("Team name is required");
        if (animalCategories == null || animalCategories.isEmpty())
            throw new InvalidTeamException("Team must handle at least one animal category");
        if (maxIncidents < 1) throw new InvalidTeamException("Max simultaneous incidents must be at least 1");
        if (currentWorkload < 0 || currentWorkload > maxIncidents)
            throw new InvalidTeamException("Current workload must be between 0 and " + maxIncidents);
        if (status == null) throw new InvalidTeamException("Team status is required");
        this.teamId = teamId.trim();
        this.name = name.trim();
        this.members = new ArrayList<>(members);
        this.animalCategories = new ArrayList<>(animalCategories);
        this.skills = new ArrayList<>(skills);
        this.equipment = new ArrayList<>(equipment);
        this.status = status;
        this.maxIncidents = maxIncidents;
        this.currentWorkload = currentWorkload;
    }

    public String getTeamId() { return teamId; }
    public String getName() { return name; }
    public List<String> getMembers() { return new ArrayList<>(members); }
    public List<String> getAnimalCategories() { return new ArrayList<>(animalCategories); }
    public List<String> getSkills() { return new ArrayList<>(skills); }
    public List<Equipment> getEquipment() { return new ArrayList<>(equipment); }
    public int getMaxIncidents() { return maxIncidents; }
    public synchronized TeamStatus getStatus() { return status; }
    public synchronized int getCurrentWorkload() { return currentWorkload; }

    public synchronized void setStatus(TeamStatus status) { this.status = status; }
    public synchronized void setCurrentWorkload(int workload) { this.currentWorkload = workload; }

    /** A team can take work if it is not Unavailable and has spare capacity. */
    public synchronized boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && currentWorkload < maxIncidents;
    }

    public synchronized void assignIncident() {
        currentWorkload++;
        status = TeamStatus.ASSIGNED;
    }

    public synchronized void releaseIncident() {
        if (currentWorkload > 0) currentWorkload--;
        if (currentWorkload == 0 && status == TeamStatus.ASSIGNED) status = TeamStatus.AVAILABLE;
    }

    public boolean canHandle(String category) { return containsIgnoreCase(animalCategories, category); }
    public boolean hasSkill(String skill) { return containsIgnoreCase(skills, skill); }

    public boolean hasEquipment(String item) {
        for (Equipment e : equipment) {
            if (e.getName().equalsIgnoreCase(item.trim())) return true;
        }
        return false;
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) {
            if (s.equalsIgnoreCase(value.trim())) return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return teamId + " - " + name + " [" + status + ", workload " + currentWorkload + "/" + maxIncidents + "]";
    }
}
