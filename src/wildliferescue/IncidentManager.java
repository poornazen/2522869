package wildliferescue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.logging.Logger;

/**
 * Core controller: holds incidents and teams, and runs every use case.
 * Methods that change shared data are synchronized so two users/threads
 * cannot assign the same team at the same moment.
 */
public class IncidentManager {
    private static final Logger LOG = AppLogger.get();
    private static final int THREADS = 4;

    private final List<RescueIncident> incidents = new ArrayList<>();
    private final List<RescueTeam> teams = new ArrayList<>();
    private final FileManager fileManager;
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();
    private int nextNumber = 1;

    public IncidentManager(FileManager fileManager) { this.fileManager = fileManager; }

    // ------------------------------------------------------------------ loading

    public synchronized void loadData() throws IOException {
        teams.clear();
        incidents.clear();
        for (RescueTeam t : fileManager.loadTeams()) {
            if (findTeam(t.getTeamId()) != null) {
                fileManager.addWarning("Duplicate team ID skipped: " + t.getTeamId());
            } else {
                teams.add(t);
            }
        }
        for (RescueIncident i : fileManager.loadIncidents()) {
            try {
                registerIncident(i);
            } catch (DuplicateIncidentException e) {
                fileManager.addWarning(e.getMessage() + " (row skipped)");
            }
        }
        LOG.info("Loaded " + teams.size() + " teams and " + incidents.size() + " incidents");
    }

    // ---------------------------------------------------------------- reporting

    /** Use case: Report Incident (validate, generate ID, calculate priority, save). */
    public RescueIncident reportIncident(IncidentRequest request) throws RescueException, IOException {
        RescueIncident incident = buildIncident(request);
        synchronized (this) {
            registerIncident(incident);
            try {
                fileManager.saveIncidents(incidents);
            } catch (IOException e) {
                incidents.remove(incident);   // undo so memory matches the file
                throw e;
            }
        }
        LOG.info("Reported " + incident.getIncidentId() + " priority " + incident.getPriority());
        return incident;
    }

    /** Validates the request, creates the incident and calculates its priority (no shared state touched). */
    private RescueIncident buildIncident(IncidentRequest r) throws RescueException {
        if (r.getLocation() == null || r.getLocation().isBlank())
            throw new MissingLocationException("Location is required");
        Animal animal = Animal.create(r.getAnimalType(), r.getCondition());
        RescueIncident incident = new RescueIncident(nextId(), animal, r.getLocation(), r.getAnimalCount(),
                r.isImmediateDanger(), r.getSpecialRequirements(), r.getReporterContact());
        calculator.assess(incident);
        return incident;
    }

    private synchronized String nextId() { return String.format("INC-%04d", nextNumber++); }

    private void registerIncident(RescueIncident incident) throws DuplicateIncidentException {
        synchronized (this) {
            if (findIncident(incident.getIncidentId()) != null)
                throw new DuplicateIncidentException("Duplicate incident ID: " + incident.getIncidentId());
            incidents.add(incident);
            try {
                int n = Integer.parseInt(incident.getIncidentId().replaceAll("\\D", ""));
                if (n >= nextNumber) nextNumber = n + 1;
            } catch (NumberFormatException ignored) {
                // custom ID format - counter unaffected
            }
        }
    }

    // ----------------------------------------------------------------- teams

    /** Use case: Register Rescue Team. */
    public synchronized void registerTeam(RescueTeam team) throws RescueException, IOException {
        if (findTeam(team.getTeamId()) != null)
            throw new InvalidTeamException("Team ID already exists: " + team.getTeamId());
        teams.add(team);
        try {
            fileManager.saveTeams(teams);
        } catch (IOException e) {
            teams.remove(team);
            throw e;
        }
        LOG.info("Registered team " + team.getTeamId());
    }

    /** Use case: Search Available Teams for one incident. */
    public synchronized List<RescueTeam> findSuitableTeams(String incidentId) throws RescueException {
        return matcher.findSuitableTeams(requireIncident(incidentId), teams);
    }

    /** Use case: Assign Rescue Team. */
    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException, IOException {
        RescueIncident incident = requireIncident(incidentId);
        RescueTeam team = findTeam(teamId);
        if (team == null) throw new InvalidTeamException("Team not found: " + teamId);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT)
            throw new RescueException("Incident " + incidentId + " is not pending assignment (" + incident.getStatus() + ")");
        if (!team.isAvailable())
            throw new TeamUnavailableException("Team " + teamId + " is not available");
        if (!matcher.hasRequiredEquipment(incident, team))
            throw new MissingEquipmentException("Team " + teamId + " lacks required equipment "
                    + incident.getSpecialRequirements());

        TeamStatus oldStatus = team.getStatus();
        int oldWorkload = team.getCurrentWorkload();
        team.assignIncident();
        incident.setStatus(IncidentStatus.IN_PROGRESS);
        incident.setAssignedTeamId(teamId);
        try {
            fileManager.saveTeams(teams);
            fileManager.saveIncidents(incidents);
        } catch (IOException e) {          // roll back so memory matches the files
            team.setStatus(oldStatus);
            team.setCurrentWorkload(oldWorkload);
            incident.setStatus(IncidentStatus.PENDING_ASSIGNMENT);
            incident.setAssignedTeamId(null);
            throw e;
        }
        LOG.info("Assigned " + teamId + " to " + incidentId);
    }

    /** Use case: Update Incident Status (Completed or Cancelled), frees the team. */
    public synchronized void updateStatus(String incidentId, IncidentStatus newStatus, String notes)
            throws RescueException, IOException {
        RescueIncident incident = requireIncident(incidentId);
        if (incident.getStatus() != IncidentStatus.IN_PROGRESS || incident.getAssignedTeamId() == null)
            throw new RescueException("Incident " + incidentId + " has no assigned team in progress");
        if (newStatus != IncidentStatus.COMPLETED && newStatus != IncidentStatus.CANCELLED)
            throw new RescueException("Final status must be Completed or Cancelled");

        RescueTeam team = findTeam(incident.getAssignedTeamId());
        incident.setStatus(newStatus);
        incident.setNotes(notes);
        incident.setCompletedAt(LocalDateTime.now().withNano(0));
        if (team != null) team.releaseIncident();
        fileManager.saveIncidents(incidents);
        fileManager.saveTeams(teams);
        LOG.info("Incident " + incidentId + " set to " + newStatus);
    }

    // ------------------------------------------------------------------ report

    /** Use case: Generate Rescue Report (completed and pending incidents), also saved to a file. */
    public synchronized String generateReport() throws IOException {
        StringBuilder sb = new StringBuilder("=== RESCUE REPORT (" + LocalDateTime.now().withNano(0) + ") ===\n");
        appendSection(sb, "COMPLETED", IncidentStatus.COMPLETED);
        appendSection(sb, "PENDING ASSIGNMENT", IncidentStatus.PENDING_ASSIGNMENT);
        appendSection(sb, "IN PROGRESS", IncidentStatus.IN_PROGRESS);
        appendSection(sb, "CANCELLED", IncidentStatus.CANCELLED);
        String report = sb.toString();
        fileManager.writeReport(report);
        return report;
    }

    private void appendSection(StringBuilder sb, String title, IncidentStatus status) {
        List<RescueIncident> matches = new ArrayList<>();
        for (RescueIncident i : getIncidentsByPriority()) {
            if (i.getStatus() == status) matches.add(i);
        }
        sb.append("\n--- ").append(title).append(" (").append(matches.size()).append(") ---\n");
        for (RescueIncident i : matches) {
            sb.append(i).append(i.getNotes().isBlank() ? "" : " | notes: " + i.getNotes()).append('\n');
        }
    }

    // ------------------------------------------------------------- concurrency

    /** Processes many reports at once: each is validated and prioritised on its own thread. */
    public List<String> reportIncidentsConcurrently(List<IncidentRequest> requests) throws IOException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        List<Future<String[]>> futures = new ArrayList<>();
        List<RescueIncident> built = new ArrayList<>();
        for (IncidentRequest r : requests) {
            futures.add(pool.submit(() -> {
                RescueIncident inc = buildIncident(r);
                synchronized (built) { built.add(inc); }
                return new String[]{Thread.currentThread().getName(), inc.getIncidentId(),
                        inc.getPriority().toString()};
            }));
        }
        pool.shutdown();

        List<String> results = new ArrayList<>();
        for (int i = 0; i < futures.size(); i++) {
            try {
                String[] r = futures.get(i).get();
                results.add("[" + r[0] + "] Report " + (i + 1) + " -> " + r[1] + " priority " + r[2]);
            } catch (ExecutionException e) {
                results.add("Report " + (i + 1) + " rejected: " + e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                results.add("Report " + (i + 1) + " interrupted");
            }
        }
        synchronized (this) {
            for (RescueIncident inc : built) {
                try {
                    registerIncident(inc);
                } catch (DuplicateIncidentException e) {
                    results.add("Skipped: " + e.getMessage());
                }
            }
            fileManager.saveIncidents(incidents);
        }
        return results;
    }

    /** Recalculates every open incident's priority in parallel. Returns how many were updated. */
    public int recalculatePrioritiesConcurrently() throws IOException {
        List<RescueIncident> snapshot = getAllIncidents();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (RescueIncident i : snapshot) {
            futures.add(pool.submit(() -> {
                calculator.assess(i);
                return Boolean.TRUE;
            }));
        }
        pool.shutdown();
        int done = 0;
        for (Future<Boolean> f : futures) {
            try {
                if (f.get()) done++;
            } catch (ExecutionException e) {
                LOG.warning("Priority calculation failed: " + e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (this) { fileManager.saveIncidents(incidents); }
        return done;
    }

    /** Searches suitable teams for every pending incident in parallel (most urgent first). */
    public Map<RescueIncident, List<RescueTeam>> searchTeamsForPendingConcurrently() {
        List<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident i : getIncidentsByPriority()) {
            if (i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) pending.add(i);
        }
        List<RescueTeam> teamSnapshot = getTeams();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        Map<RescueIncident, Future<List<RescueTeam>>> futures = new LinkedHashMap<>();
        for (RescueIncident i : pending) {
            futures.put(i, pool.submit(() -> matcher.findSuitableTeams(i, teamSnapshot)));
        }
        pool.shutdown();
        Map<RescueIncident, List<RescueTeam>> results = new LinkedHashMap<>();
        for (Map.Entry<RescueIncident, Future<List<RescueTeam>>> e : futures.entrySet()) {
            try {
                results.put(e.getKey(), e.getValue().get());
            } catch (ExecutionException | InterruptedException ex) {
                if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                results.put(e.getKey(), new ArrayList<>());
            }
        }
        return results;
    }

    // ----------------------------------------------------------------- queries

    public synchronized RescueIncident findIncident(String id) {
        for (RescueIncident i : incidents) {
            if (i.getIncidentId().equalsIgnoreCase(id.trim())) return i;
        }
        return null;
    }

    public synchronized RescueTeam findTeam(String id) {
        for (RescueTeam t : teams) {
            if (t.getTeamId().equalsIgnoreCase(id.trim())) return t;
        }
        return null;
    }

    public RescueIncident requireIncident(String id) throws RescueException {
        RescueIncident i = findIncident(id);
        if (i == null) throw new RescueException("Incident not found: " + id);
        return i;
    }

    public synchronized List<RescueIncident> getAllIncidents() { return new ArrayList<>(incidents); }
    public synchronized List<RescueTeam> getTeams() { return new ArrayList<>(teams); }

    /** Critical first, then High, Medium, Low; older reports first within the same priority. */
    public synchronized List<RescueIncident> getIncidentsByPriority() {
        List<RescueIncident> sorted = new ArrayList<>(incidents);
        sorted.sort(Comparator.comparingInt((RescueIncident i) -> -i.getPriority().getRank())
                .thenComparing(RescueIncident::getReportedAt));
        return sorted;
    }
}
