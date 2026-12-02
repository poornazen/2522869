package wildliferescue;

/**
 * Calculates a 0-100 priority score and maps it to Critical/High/Medium/Low.
 * Stateless, so it is safe to call from many threads at once.
 */
public class PriorityCalculator {
    private static final String[] HIGH_RISK_PLACES =
            {"road", "highway", "rail", "river", "canal", "drain", "roof", "construction"};

    /** Score = condition (15-40) + immediate danger (30) + animals (4 each, max 20) + location risk (5 or 15). */
    public int calculateScore(RescueIncident incident) throws InvalidPriorityException {
        if (incident == null || incident.getAnimal() == null)
            throw new InvalidPriorityException("Cannot calculate priority: incident data missing");
        int score;
        switch (incident.getAnimal().getCondition()) {
            case "injured":   score = 40; break;
            case "trapped":   score = 35; break;
            case "abandoned": score = 20; break;
            case "displaced": score = 15; break;
            default:
                throw new InvalidPriorityException("Unknown condition: " + incident.getAnimal().getCondition());
        }
        if (incident.isImmediateDanger()) score += 30;
        score += Math.min(incident.getAnimalCount(), 5) * 4;
        score += locationRisk(incident.getLocation());
        return score;
    }

    public Priority classify(int score) throws InvalidPriorityException {
        if (score < 0) throw new InvalidPriorityException("Priority score cannot be negative: " + score);
        if (score >= 70) return Priority.CRITICAL;
        if (score >= 50) return Priority.HIGH;
        if (score >= 30) return Priority.MEDIUM;
        return Priority.LOW;
    }

    /** Calculates and stores the score and category on the incident. */
    public Priority assess(RescueIncident incident) throws InvalidPriorityException {
        int score = calculateScore(incident);
        Priority priority = classify(score);
        incident.setPriority(priority, score);
        return priority;
    }

    private int locationRisk(String location) {
        String l = location.toLowerCase();
        for (String place : HIGH_RISK_PLACES) {
            if (l.contains(place)) return 15;
        }
        return 5;
    }
}
