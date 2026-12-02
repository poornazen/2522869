package wildliferescue;

import java.util.List;

/**
 * Abstract animal involved in an incident.
 * Subclasses (Bird, Reptile, Mammal) show inheritance and polymorphism:
 * each one decides which rescue skill it needs.
 */
public abstract class Animal {
    public static final List<String> VALID_CONDITIONS =
            List.of("injured", "trapped", "displaced", "abandoned");

    private final String animalType;
    private final String condition;

    protected Animal(String animalType, String condition) throws InvalidAnimalTypeException {
        if (condition == null || !VALID_CONDITIONS.contains(condition.trim().toLowerCase())) {
            throw new InvalidAnimalTypeException("Invalid condition '" + condition
                    + "'. Valid: " + VALID_CONDITIONS);
        }
        this.animalType = animalType;
        this.condition = condition.trim().toLowerCase();
    }

    /** Factory method: builds the right subclass or rejects an invalid type. */
    public static Animal create(String type, String condition) throws InvalidAnimalTypeException {
        String t = type == null ? "" : type.trim().toLowerCase();
        switch (t) {
            case "bird":    return new Bird(condition);
            case "reptile": return new Reptile(condition);
            case "mammal":  return new Mammal(condition);
            default:
                throw new InvalidAnimalTypeException("Invalid animal type '" + type
                        + "'. Valid: bird, reptile, mammal");
        }
    }

    public String getAnimalType() { return animalType; }
    public String getCondition() { return condition; }

    /** Polymorphic: skill a team needs to rescue this animal. */
    public abstract String getRequiredSkill();

    @Override
    public String toString() { return animalType + " (" + condition + ")"; }
}
