package wildliferescue;

import java.io.IOException;
import java.util.List;

/** The staff member who views incidents and assigns teams (delegates to IncidentManager). */
public class RescueCoordinator extends Person {
    private final IncidentManager manager;

    public RescueCoordinator(String coordinatorId, String name, IncidentManager manager) {
        super(coordinatorId, name);
        this.manager = manager;
    }

    @Override
    public String getRole() { return "Rescue Coordinator"; }

    public RescueIncident viewIncident(String incidentId) throws RescueException {
        return manager.requireIncident(incidentId);
    }

    public List<RescueTeam> findSuitableTeams(String incidentId) throws RescueException {
        return manager.findSuitableTeams(incidentId);
    }

    public void assignTeam(String incidentId, String teamId) throws RescueException, IOException {
        manager.assignTeam(incidentId, teamId);
    }
}
