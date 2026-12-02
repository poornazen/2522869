package wildliferescue;

/** A mammal. */
public class Mammal extends Animal {
    public Mammal(String condition) throws InvalidAnimalTypeException { super("mammal", condition); }

    @Override
    public String getRequiredSkill() { return "mammal handling"; }
}
