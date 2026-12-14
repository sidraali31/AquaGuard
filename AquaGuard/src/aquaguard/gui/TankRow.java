package aquaguard.gui;

/** Ek tank ka data, jaisa GUI ko chahiye. */
public class TankRow {
    private final String id;
    private final String building;
    private final double capacity;
    private final double level;

    public TankRow(String id, String building, double capacity, double level) {
        this.id = id;
        this.building = building;
        this.capacity = capacity;
        this.level = level;
    }

    public String getId() { return id; }
    public String getBuilding() { return building; }
    public double getCapacity() { return capacity; }
    public double getLevel() { return level; }

    public double getPercent() {
        return capacity > 0 ? level * 100 / capacity : 0;
    }

    public String getStatus() {
        if (getPercent() < 20) return "Low";
        if (getPercent() >= 95) return "Full";
        return "Normal";
    }
}
