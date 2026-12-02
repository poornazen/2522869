package wildliferescue;

/** Abstract base for people who use the system. */
public abstract class Person {
    private final String id;
    private final String name;

    protected Person(String id, String name) { this.id = id; this.name = name; }

    public String getId() { return id; }
    public String getName() { return name; }

    /** Polymorphic: each kind of person reports its role. */
    public abstract String getRole();
}
