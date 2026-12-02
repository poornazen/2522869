package wildliferescue;

/** A bird. */
public class Bird extends Animal {
    public Bird(String condition) throws InvalidAnimalTypeException { super("bird", condition); }

    @Override
    public String getRequiredSkill() { return "bird handling"; }
}
