package wildliferescue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/** Reads and writes incidents and teams as CSV, and writes the report file. */
public class FileManager {
    private static final Logger LOG = AppLogger.get();
    private static final String INCIDENT_HEADER = "incidentId,animalType,condition,location,animalCount,"
            + "immediateDanger,specialRequirements,reporterContact,status,priority,priorityScore,"
            + "reportedAt,completedAt,notes,assignedTeamId";
    private static final String TEAM_HEADER = "teamId,name,members,animalCategories,skills,equipment,"
            + "status,maxIncidents,currentWorkload";

    private final Path incidentFile;
    private final Path teamFile;
    private final Path reportFile;
    private final List<String> warnings = new ArrayList<>();

    public FileManager(String dataDirectory) {
        Path dir = Paths.get(dataDirectory);
        this.incidentFile = dir.resolve("incidents.csv");
        this.teamFile = dir.resolve("teams.csv");
        this.reportFile = dir.resolve("rescue_report.txt");
    }

    /** Problems found while loading (bad rows are skipped, not fatal). */
    public synchronized List<String> getWarnings() { return new ArrayList<>(warnings); }
    public synchronized void addWarning(String w) { warnings.add(w); LOG.warning(w); }

    // ---------------------------------------------------------------- incidents

    public synchronized List<RescueIncident> loadIncidents() throws IOException {
        List<RescueIncident> list = new ArrayList<>();
        if (!Files.exists(incidentFile)) return list;
        List<String> lines = Files.readAllLines(incidentFile, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            try {
                list.add(parseIncident(splitCsv(lines.get(i))));
            } catch (RescueException | RuntimeException e) {
                addWarning("incidents.csv line " + (i + 1) + " skipped: " + e.getMessage());
            }
        }
        return list;
    }

    private RescueIncident parseIncident(List<String> f) throws RescueException {
        if (f.size() != 15) throw new InvalidCsvDataException("expected 15 columns but found " + f.size());
        Animal animal = Animal.create(f.get(1), f.get(2));
        RescueIncident inc = new RescueIncident(f.get(0), animal, f.get(3), parseInt(f.get(4)),
                parseBoolean(f.get(5)), splitList(f.get(6)), f.get(7), parseTime(f.get(11)));
        inc.setStatus(IncidentStatus.fromString(f.get(8)));
        inc.setPriority(Priority.fromString(f.get(9)), parseInt(f.get(10)));
        inc.setCompletedAt(f.get(12).isBlank() ? null : parseTime(f.get(12)));
        inc.setNotes(f.get(13));
        inc.setAssignedTeamId(f.get(14).isBlank() ? null : f.get(14));
        return inc;
    }

    public synchronized void saveIncidents(List<RescueIncident> incidents) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : incidents) {
            lines.add(String.join(",",
                    esc(i.getIncidentId()), esc(i.getAnimal().getAnimalType()), esc(i.getAnimal().getCondition()),
                    esc(i.getLocation()), String.valueOf(i.getAnimalCount()),
                    String.valueOf(i.isImmediateDanger()), esc(joinList(i.getSpecialRequirements())),
                    esc(i.getReporterContact()), i.getStatus().name(), i.getPriority().name(),
                    String.valueOf(i.getPriorityScore()), i.getReportedAt().toString(),
                    i.getCompletedAt() == null ? "" : i.getCompletedAt().toString(),
                    esc(i.getNotes()), i.getAssignedTeamId() == null ? "" : esc(i.getAssignedTeamId())));
        }
        write(incidentFile, lines);
    }

    // -------------------------------------------------------------------- teams

    public synchronized List<RescueTeam> loadTeams() throws IOException {
        List<RescueTeam> list = new ArrayList<>();
        if (!Files.exists(teamFile)) return list;
        List<String> lines = Files.readAllLines(teamFile, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            try {
                list.add(parseTeam(splitCsv(lines.get(i))));
            } catch (RescueException | RuntimeException e) {
                addWarning("teams.csv line " + (i + 1) + " skipped: " + e.getMessage());
            }
        }
        return list;
    }

    private RescueTeam parseTeam(List<String> f) throws RescueException {
        if (f.size() != 9) throw new InvalidCsvDataException("expected 9 columns but found " + f.size());
        List<Equipment> equipment = new ArrayList<>();
        int n = 1;
        for (String name : splitList(f.get(5))) {
            equipment.add(new Equipment(f.get(0) + "-E" + n++, name, "rescue"));
        }
        return new RescueTeam(f.get(0), f.get(1), splitList(f.get(2)), splitList(f.get(3)),
                splitList(f.get(4)), equipment, TeamStatus.fromString(f.get(6)),
                parseInt(f.get(7)), parseInt(f.get(8)));
    }

    public synchronized void saveTeams(List<RescueTeam> teams) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : teams) {
            List<String> equipmentNames = new ArrayList<>();
            for (Equipment e : t.getEquipment()) equipmentNames.add(e.getName());
            lines.add(String.join(",", esc(t.getTeamId()), esc(t.getName()), esc(joinList(t.getMembers())),
                    esc(joinList(t.getAnimalCategories())), esc(joinList(t.getSkills())),
                    esc(joinList(equipmentNames)), t.getStatus().name(),
                    String.valueOf(t.getMaxIncidents()), String.valueOf(t.getCurrentWorkload())));
        }
        write(teamFile, lines);
    }

    // ------------------------------------------------------------------- report

    public synchronized void writeReport(String text) throws IOException {
        write(reportFile, List.of(text));
    }

    public Path getReportFile() { return reportFile; }

    // ------------------------------------------------------------------ helpers

    private void write(Path path, List<String> lines) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.write(path, lines, StandardCharsets.UTF_8);
        LOG.info("Wrote " + path);
    }

    private static int parseInt(String s) throws InvalidCsvDataException {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new InvalidCsvDataException("'" + s + "' is not a number");
        }
    }

    private static boolean parseBoolean(String s) throws InvalidCsvDataException {
        if (s.trim().equalsIgnoreCase("true")) return true;
        if (s.trim().equalsIgnoreCase("false")) return false;
        throw new InvalidCsvDataException("'" + s + "' is not true/false");
    }

    private static LocalDateTime parseTime(String s) throws InvalidCsvDataException {
        try {
            return LocalDateTime.parse(s.trim());
        } catch (RuntimeException e) {
            throw new InvalidCsvDataException("'" + s + "' is not a valid date-time");
        }
    }

    /** Lists inside one CSV column are separated by '|'. */
    static String joinList(List<String> items) { return String.join("|", items); }

    static List<String> splitList(String s) {
        List<String> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        for (String part : s.split("\\|")) {
            if (!part.isBlank()) out.add(part.trim());
        }
        return out;
    }

    /** Quotes a CSV field when it contains a comma, quote or newline. */
    static String esc(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /** Splits one CSV line, understanding quoted fields. */
    static List<String> splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else if (c == '"') inQuotes = false;
                else cur.append(c);
            } else if (c == '"') inQuotes = true;
            else if (c == ',') { fields.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        fields.add(cur.toString());
        return fields;
    }
}
