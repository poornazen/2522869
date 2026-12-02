package wildliferescue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/** Console user interface for the Urban Wildlife Rescue Coordination System. */
public class Main {
    private static final Scanner IN = new Scanner(System.in);
    private static IncidentManager manager;
    private static RescueCoordinator coordinator;

    public static void main(String[] args) {
        FileManager fileManager = new FileManager("data");
        manager = new IncidentManager(fileManager);
        coordinator = new RescueCoordinator("C-001", "Coordinator", manager);
        try {
            manager.loadData();
        } catch (IOException e) {
            System.out.println("Could not read data files: " + e.getMessage());
        }
        for (String w : fileManager.getWarnings()) System.out.println("WARNING: " + w);

        System.out.println("=== Urban Wildlife Rescue Coordination System ===");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = IN.nextLine().trim();
            try {
                switch (choice) {
                    case "1": reportIncident(); break;
                    case "2": listIncidents(); break;
                    case "3": viewIncident(); break;
                    case "4": registerTeam(); break;
                    case "5": listTeams(); break;
                    case "6": assignTeam(); break;
                    case "7": updateStatus(); break;
                    case "8": System.out.println(manager.generateReport()); break;
                    case "9": concurrencyMenu(); break;
                    case "0": running = false; break;
                    default: System.out.println("Please choose a number from the menu.");
                }
            } catch (RescueException e) {
                System.out.println("ERROR: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("FILE ERROR: " + e.getMessage() + " - please try again.");
            }
        }
        System.out.println("Goodbye.");
    }

    private static void printMenu() {
        System.out.println("\n1. Report incident        2. List incidents (by priority)   3. View incident");
        System.out.println("4. Register rescue team   5. List teams                     6. Search & assign team");
        System.out.println("7. Update incident status 8. Generate rescue report         9. Concurrency demo");
        System.out.println("0. Exit");
        System.out.print("Choice: ");
    }

    // ------------------------------------------------------------- use cases

    private static void reportIncident() throws RescueException, IOException {
        String type = ask("Animal type (bird/reptile/mammal): ");
        String condition = ask("Condition (injured/trapped/displaced/abandoned): ");
        String location = ask("Approximate location: ");
        int count = askInt("Number of animals: ", 1, 1000);
        boolean danger = askYesNo("Immediate danger? (y/n): ");
        List<String> requirements = askList("Special requirements (comma separated, blank for none): ");
        String contact = ask("Reporter contact details: ");
        RescueIncident i = manager.reportIncident(
                new IncidentRequest(type, condition, location, count, danger, requirements, contact));
        System.out.println("Incident reported: " + i.getIncidentId() + " | Priority: " + i.getPriority()
                + " (score " + i.getPriorityScore() + ")");
    }

    private static void listIncidents() {
        List<RescueIncident> list = manager.getIncidentsByPriority();
        if (list.isEmpty()) System.out.println("No incidents recorded.");
        for (RescueIncident i : list) System.out.println(i);
    }

    private static void viewIncident() throws RescueException {
        RescueIncident i = coordinator.viewIncident(ask("Incident ID: "));
        System.out.println("ID: " + i.getIncidentId() + "\nAnimal: " + i.getAnimal() + " x" + i.getAnimalCount()
                + "\nLocation: " + i.getLocation() + "\nImmediate danger: " + i.isImmediateDanger()
                + "\nRequirements: " + i.getSpecialRequirements() + "\nReporter: " + i.getReporterContact()
                + "\nPriority: " + i.getPriority() + " (score " + i.getPriorityScore() + ")"
                + "\nStatus: " + i.getStatus() + "\nAssigned team: "
                + (i.getAssignedTeamId() == null ? "-" : i.getAssignedTeamId())
                + "\nReported: " + i.getReportedAt() + "\nNotes: " + i.getNotes());
    }

    private static void registerTeam() throws RescueException, IOException {
        String id = ask("Team ID: ");
        String name = ask("Team name: ");
        List<String> members = askList("Members (comma separated): ");
        List<String> categories = askList("Animal categories (bird, reptile, mammal): ");
        List<String> skills = askList("Skills (e.g. bird handling, climbing): ");
        List<Equipment> equipment = new ArrayList<>();
        int n = 1;
        for (String e : askList("Equipment (comma separated): ")) {
            equipment.add(new Equipment(id + "-E" + n++, e, "rescue"));
        }
        int max = askInt("Max simultaneous incidents: ", 1, 20);
        manager.registerTeam(new RescueTeam(id, name, members, categories, skills, equipment,
                TeamStatus.AVAILABLE, max, 0));
        System.out.println("Team registered.");
    }

    private static void listTeams() {
        List<RescueTeam> teams = manager.getTeams();
        if (teams.isEmpty()) System.out.println("No teams registered.");
        for (RescueTeam t : teams) {
            System.out.println(t + " | categories " + t.getAnimalCategories() + " | skills " + t.getSkills()
                    + " | equipment " + t.getEquipment());
        }
    }

    private static void assignTeam() throws RescueException, IOException {
        String incidentId = ask("Pending incident ID: ");
        RescueIncident incident = coordinator.viewIncident(incidentId);
        List<RescueTeam> matches = coordinator.findSuitableTeams(incidentId);
        if (matches.isEmpty()) {
            System.out.println("No suitable team available - incident stays Pending Assignment.");
            return;
        }
        System.out.println("Suitable teams for " + incident.getIncidentId() + " (least busy first):");
        for (RescueTeam t : matches) System.out.println("  " + t);
        coordinator.assignTeam(incidentId, ask("Team ID to assign: "));
        System.out.println("Team assigned. Incident is now In Progress.");
    }

    private static void updateStatus() throws RescueException, IOException {
        String id = ask("Incident ID: ");
        String s = ask("Final status (completed/cancelled): ");
        IncidentStatus status;
        try {
            status = IncidentStatus.fromString(s);
        } catch (IllegalArgumentException e) {
            throw new RescueException(e.getMessage());
        }
        manager.updateStatus(id, status, ask("Rescue notes: "));
        System.out.println("Status updated; team is free again.");
    }

    // ------------------------------------------------------------ concurrency

    private static void concurrencyMenu() throws IOException {
        System.out.println("a) Process 6 sample reports concurrently (1 is invalid on purpose)");
        System.out.println("b) Recalculate all priorities concurrently");
        System.out.println("c) Search teams for all pending incidents concurrently");
        System.out.print("Choice: ");
        switch (IN.nextLine().trim().toLowerCase()) {
            case "a":
                List<IncidentRequest> reqs = new ArrayList<>();
                reqs.add(new IncidentRequest("bird", "injured", "Galle Road, Colombo", 1, true,
                        List.of("animal carrier"), "0771111111"));
                reqs.add(new IncidentRequest("reptile", "trapped", "Drain near Park Street", 2, false,
                        List.of(), "0772222222"));
                reqs.add(new IncidentRequest("mammal", "displaced", "Garden, Kandy", 1, false,
                        List.of(), "0773333333"));
                reqs.add(new IncidentRequest("dragon", "injured", "Fort", 1, false, List.of(), "0774444444"));
                reqs.add(new IncidentRequest("bird", "trapped", "Rooftop, Nugegoda", 3, true,
                        List.of("climbing equipment"), "0775555555"));
                reqs.add(new IncidentRequest("mammal", "abandoned", "", 1, false, List.of(), "0776666666"));
                for (String line : manager.reportIncidentsConcurrently(reqs)) System.out.println(line);
                break;
            case "b":
                System.out.println(manager.recalculatePrioritiesConcurrently() + " priorities recalculated.");
                break;
            case "c":
                Map<RescueIncident, List<RescueTeam>> result = manager.searchTeamsForPendingConcurrently();
                if (result.isEmpty()) System.out.println("No pending incidents.");
                for (Map.Entry<RescueIncident, List<RescueTeam>> e : result.entrySet()) {
                    System.out.println(e.getKey().getIncidentId() + " (" + e.getKey().getPriority() + ") -> "
                            + (e.getValue().isEmpty() ? "no suitable team" : e.getValue()));
                }
                break;
            default:
                System.out.println("Unknown option.");
        }
    }

    // ---------------------------------------------------------- input helpers

    private static String ask(String prompt) {
        System.out.print(prompt);
        return IN.nextLine().trim();
    }

    private static int askInt(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(ask(prompt));
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {
                // fall through to message
            }
            System.out.println("Enter a whole number between " + min + " and " + max + ".");
        }
    }

    private static boolean askYesNo(String prompt) {
        while (true) {
            String a = ask(prompt).toLowerCase();
            if (a.equals("y") || a.equals("yes")) return true;
            if (a.equals("n") || a.equals("no")) return false;
            System.out.println("Please answer y or n.");
        }
    }

    private static List<String> askList(String prompt) {
        List<String> out = new ArrayList<>();
        for (String s : ask(prompt).split(",")) {
            if (!s.isBlank()) out.add(s.trim());
        }
        return out;
    }
}
