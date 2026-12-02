package wildliferescue;

/** A piece of rescue equipment owned by a team. */
public class Equipment {
    private final String equipmentId;
    private final String name;
    private final String type;

    public Equipment(String equipmentId, String name, String type) {
        this.equipmentId = equipmentId;
        this.name = name;
        this.type = type;
    }

    public String getEquipmentId() { return equipmentId; }
    public String getName() { return name; }
    public String getType() { return type; }

    @Override
    public String toString() { return name; }
}
