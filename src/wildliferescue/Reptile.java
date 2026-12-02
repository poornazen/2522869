package wildliferescue;

/** A reptile. */
public class Reptile extends Animal {
    public Reptile(String condition) throws InvalidAnimalTypeException { super("reptile", condition); }

    @Override
    public String getRequiredSkill() { return "reptile handling"; }
}
