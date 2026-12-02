package wildliferescue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Dependency-free test runner: run with  java -cp out wildliferescue.TestRunner */
public class TestRunner {
    private static int passed = 0, failed = 0;

    interface Check { void run() throws Exception; }

    static void test(String name, Check c) {
        try {
            c.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + " -> " + t);
        }
    }

    static void expect(boolean cond, String msg) { if (!cond) throw new AssertionError(msg); }

    static <T extends Throwable> void expectThrows(Class<T> type, Check c) {
        try {
            c.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) return;
            throw new AssertionError("Expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("Expected " + type.getSimpleName() + " but nothing was thrown");
    }

    static RescueIncident incident(String type, String cond, String loc, int n, boolean danger, List<String> req)
            throws Exception {
        return new RescueIncident("T-1", Animal.create(type, cond), loc, n, danger, req, "000");
    }

    static RescueTeam team(String id, String cat, String skill, String equip, TeamStatus st, int max, int load)
            throws Exception {
        return new RescueTeam(id, "Team " + id, List.of("A"), List.of(cat), List.of(skill),
                List.of(new Equipment(id + "-E1", equip, "rescue")), st, max, load);
    }

    static IncidentManager newManager(Path dir) throws Exception {
        IncidentManager m = new IncidentManager(new FileManager(dir.toString()));
        m.registerTeam(team("T-A", "bird", "bird handling", "animal carrier", TeamStatus.AVAILABLE, 1, 0));
        m.registerTeam(team("T-B", "mammal", "mammal handling", "net", TeamStatus.AVAILABLE, 2, 0));
        return m;
    }

    static IncidentRequest req(String type, String cond, String loc, int n, boolean danger, List<String> r) {
        return new IncidentRequest(type, cond, loc, n, danger, r, "0771234567");
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("wildlife-test");

        // ---- Priority
        test("Injured bird in danger on a road is Critical", () -> {
            RescueIncident i = incident("bird", "injured", "Galle Road", 1, true, List.of());
            expect(new PriorityCalculator().assess(i) == Priority.CRITICAL, "expected CRITICAL");
        });
        test("Displaced animal in a garden is Low", () -> {
            RescueIncident i = incident("mammal", "displaced", "Garden", 1, false, List.of());
            expect(new PriorityCalculator().assess(i) == Priority.LOW, "expected LOW");
        });
        test("Negative score rejected", () -> expectThrows(InvalidPriorityException.class,
                () -> new PriorityCalculator().classify(-1)));
        test("Priority.fromString rejects junk", () -> expectThrows(InvalidPriorityException.class,
                () -> Priority.fromString("urgent!!")));

        // ---- Validation / exceptions
        test("Invalid animal type", () -> expectThrows(InvalidAnimalTypeException.class,
                () -> Animal.create("dragon", "injured")));
        test("Invalid condition", () -> expectThrows(InvalidAnimalTypeException.class,
                () -> Animal.create("bird", "sleepy")));
        test("Missing location", () -> expectThrows(MissingLocationException.class,
                () -> newManager(Files.createTempDirectory(tmp, "a")).reportIncident(
                        req("bird", "injured", " ", 1, false, List.of()))));
        test("Invalid team information", () -> expectThrows(InvalidTeamException.class,
                () -> team("", "bird", "bird handling", "net", TeamStatus.AVAILABLE, 1, 0)));
        test("Polymorphism: each animal needs its own skill", () -> {
            expect(Animal.create("bird", "injured").getRequiredSkill().equals("bird handling"), "bird");
            expect(Animal.create("reptile", "trapped").getRequiredSkill().equals("reptile handling"), "reptile");
        });

        // ---- Matching
        test("Matcher picks bird team for bird, ignores mammal team", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "b"));
            RescueIncident i = m.reportIncident(req("bird", "injured", "Park", 1, false, List.of("animal carrier")));
            List<RescueTeam> found = m.findSuitableTeams(i.getIncidentId());
            expect(found.size() == 1 && found.get(0).getTeamId().equals("T-A"), "expected only T-A");
        });
        test("No suitable team when equipment missing", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "c"));
            RescueIncident i = m.reportIncident(req("bird", "trapped", "Roof", 1, false, List.of("ladder")));
            expect(m.findSuitableTeams(i.getIncidentId()).isEmpty(), "expected none");
        });

        // ---- Assignment rules
        test("Assign team changes team and incident status", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "d"));
            RescueIncident i = m.reportIncident(req("bird", "injured", "Park", 1, false, List.of()));
            m.assignTeam(i.getIncidentId(), "T-A");
            expect(i.getStatus() == IncidentStatus.IN_PROGRESS, "incident status");
            expect(m.findTeam("T-A").getStatus() == TeamStatus.ASSIGNED, "team status");
        });
        test("Assigning an unavailable (full) team fails", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "e"));
            RescueIncident i1 = m.reportIncident(req("bird", "injured", "Park", 1, false, List.of()));
            RescueIncident i2 = m.reportIncident(req("bird", "injured", "Lake", 1, false, List.of()));
            m.assignTeam(i1.getIncidentId(), "T-A");
            expectThrows(TeamUnavailableException.class, () -> m.assignTeam(i2.getIncidentId(), "T-A"));
        });
        test("Assigning team without required equipment fails", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "f"));
            RescueIncident i = m.reportIncident(req("bird", "trapped", "Roof", 1, false, List.of("ladder")));
            expectThrows(MissingEquipmentException.class, () -> m.assignTeam(i.getIncidentId(), "T-A"));
        });
        test("Completing incident frees the team", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "g"));
            RescueIncident i = m.reportIncident(req("bird", "injured", "Park", 1, false, List.of()));
            m.assignTeam(i.getIncidentId(), "T-A");
            m.updateStatus(i.getIncidentId(), IncidentStatus.COMPLETED, "Released");
            expect(m.findTeam("T-A").getStatus() == TeamStatus.AVAILABLE, "team should be available");
            expect(i.getCompletedAt() != null, "completion time logged");
        });
        test("Update status on unassigned incident fails", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "h"));
            RescueIncident i = m.reportIncident(req("bird", "injured", "Park", 1, false, List.of()));
            expectThrows(RescueException.class,
                    () -> m.updateStatus(i.getIncidentId(), IncidentStatus.COMPLETED, "x"));
        });

        // ---- Files
        test("Save then reload keeps data (file integrity)", () -> {
            Path dir = Files.createTempDirectory(tmp, "i");
            IncidentManager m = newManager(dir);
            m.reportIncident(req("mammal", "trapped", "Garden, with comma", 2, true, List.of("net")));
            IncidentManager m2 = new IncidentManager(new FileManager(dir.toString()));
            m2.loadData();
            expect(m2.getAllIncidents().size() == 1, "incident count");
            expect(m2.getAllIncidents().get(0).getLocation().equals("Garden, with comma"), "comma preserved");
            expect(m2.getTeams().size() == 2, "team count");
        });
        test("Invalid CSV rows are skipped with a warning", () -> {
            Path dir = Files.createTempDirectory(tmp, "j");
            Files.writeString(dir.resolve("incidents.csv"),
                    "header\nINC-0001,bird,injured,Park,1,true,,000,PENDING_ASSIGNMENT,HIGH,60,2026-01-01T10:00:00,,,\n"
                            + "garbage line\n"
                            + "INC-0001,bird,injured,Park,1,true,,000,PENDING_ASSIGNMENT,HIGH,60,2026-01-01T10:00:00,,,\n");
            FileManager fm = new FileManager(dir.toString());
            IncidentManager m = new IncidentManager(fm);
            m.loadData();
            expect(m.getAllIncidents().size() == 1, "only one valid, non-duplicate row");
            expect(fm.getWarnings().size() == 2, "bad row + duplicate = 2 warnings, got " + fm.getWarnings());
        });
        test("File write failure raises IOException and rolls back", () -> {
            Path dir = Files.createTempDirectory(tmp, "k");
            Files.createDirectory(dir.resolve("incidents.csv"));   // a folder where a file should be
            IncidentManager m = new IncidentManager(new FileManager(dir.toString()));
            expectThrows(java.io.IOException.class,
                    () -> m.reportIncident(req("bird", "injured", "Park", 1, false, List.of())));
            expect(m.getAllIncidents().isEmpty(), "incident should be rolled back");
        });

        // ---- Concurrency
        test("20 concurrent reports get 20 unique IDs", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "l"));
            List<IncidentRequest> reqs = new ArrayList<>();
            for (int n = 0; n < 20; n++) reqs.add(req("bird", "injured", "Road " + n, 1, n % 2 == 0, List.of()));
            m.reportIncidentsConcurrently(reqs);
            long unique = m.getAllIncidents().stream().map(RescueIncident::getIncidentId).distinct().count();
            expect(m.getAllIncidents().size() == 20 && unique == 20, "expected 20 unique incidents");
        });
        test("Concurrent batch rejects only the invalid report", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "m"));
            List<String> out = m.reportIncidentsConcurrently(List.of(
                    req("bird", "injured", "Park", 1, false, List.of()),
                    req("dragon", "injured", "Park", 1, false, List.of())));
            expect(m.getAllIncidents().size() == 1, "one valid incident saved");
            expect(out.stream().anyMatch(s -> s.contains("rejected")), "rejection reported");
        });
        test("Two threads racing for one team: exactly one wins", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "n"));
            RescueIncident i1 = m.reportIncident(req("bird", "injured", "Park", 1, false, List.of()));
            RescueIncident i2 = m.reportIncident(req("bird", "injured", "Lake", 1, false, List.of()));
            int[] wins = {0};
            Runnable r1 = () -> race(m, i1.getIncidentId(), wins);
            Runnable r2 = () -> race(m, i2.getIncidentId(), wins);
            Thread t1 = new Thread(r1), t2 = new Thread(r2);
            t1.start(); t2.start(); t1.join(); t2.join();
            expect(wins[0] == 1, "expected exactly 1 successful assignment but got " + wins[0]);
        });
        test("Concurrent team search covers all pending incidents", () -> {
            IncidentManager m = newManager(Files.createTempDirectory(tmp, "o"));
            for (int n = 0; n < 5; n++) m.reportIncident(req("mammal", "trapped", "Yard " + n, 1, false, List.of()));
            expect(m.searchTeamsForPendingConcurrently().size() == 5, "5 results expected");
        });

        System.out.println("\nResult: " + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void race(IncidentManager m, String id, int[] wins) {
        try {
            m.assignTeam(id, "T-A");
            synchronized (wins) { wins[0]++; }
        } catch (Exception ignored) {
            // loser gets TeamUnavailableException
        }
    }
}
