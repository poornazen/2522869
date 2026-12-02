package wildliferescue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Finds rescue teams that suit an incident. */
public class TeamMatcher {

    /** Suitable = available, handles the animal type, has the skill and all required equipment. */
    public boolean isSuitable(RescueIncident incident, RescueTeam team) {
        return team.isAvailable()
                && team.canHandle(incident.getAnimal().getAnimalType())
                && team.hasSkill(incident.getAnimal().getRequiredSkill())
                && hasRequiredEquipment(incident, team);
    }

    public boolean hasRequiredEquipment(RescueIncident incident, RescueTeam team) {
        for (String item : incident.getSpecialRequirements()) {
            if (!team.hasEquipment(item)) return false;
        }
        return true;
    }

    /** Returns suitable teams, least busy first (ties broken by team ID). */
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> result = new ArrayList<>();
        for (RescueTeam t : teams) {
            if (isSuitable(incident, t)) result.add(t);
        }
        result.sort(Comparator.comparingInt(RescueTeam::getCurrentWorkload).thenComparing(RescueTeam::getTeamId));
        return result;
    }
}
