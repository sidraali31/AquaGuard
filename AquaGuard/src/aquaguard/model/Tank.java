package aquaguard.model;

import aquaguard.exception.InvalidReadingException;

/**
 * Shared resource: many threads (sensors, server workers) touch it.
 * CONCEPT: Encapsulation + Synchronization - fields are private and every
 * access goes through synchronized methods, so the level is never corrupted.
 */
public class Tank {
    private final String id;
    private final String buildingName;
    private final double capacity;
    private double level; // guarded by this

    public Tank(String id, String buildingName, double capacity, double initialLevel) {
        if (capacity <= 0 || initialLevel < 0 || initialLevel > capacity) {
            throw new IllegalArgumentException("Invalid tank configuration for " + id);
        }
        this.id = id;
        this.buildingName = buildingName;
        this.capacity = capacity;
        this.level = initialLevel;
    }

    public String getId() { return id; }
    public String getBuildingName() { return buildingName; }
    public double getCapacity() { return capacity; }
    public synchronized double getLevel() { return level; }
    public synchronized double getPercent() { return level * 100.0 / capacity; }

    /** Check-and-update in ONE synchronized method, so two threads cannot interleave. */
    public synchronized WaterReading applyChange(double change) throws InvalidReadingException {
        if (Double.isNaN(change) || Double.isInfinite(change)) {
            throw new InvalidReadingException("Reading for " + id + " is not a number");
        }
        if (Math.abs(change) > capacity) {
            throw new InvalidReadingException("OVER_CAPACITY", "Change " + change + " exceeds capacity of " + id);
        }
        level = Math.max(0, Math.min(capacity, level + change));
        return new WaterReading(id, change, level);
    }

    /**
     * Moves litres from one tank to another (distribution management).
     * DEADLOCK AVOIDANCE: we always lock the tank with the smaller ID first, whatever the
     * direction of the transfer. So T1->T2 and T2->T1 running at the same moment both lock
     * T1 first, then T2, and a circular wait can never happen.
     * Returns the two readings: [0] = source tank, [1] = destination tank.
     */
    public static WaterReading[] transfer(Tank from, Tank to, double litres) throws InvalidReadingException {
        if (from == to) throw new InvalidReadingException("Source and destination are the same tank");
        if (Double.isNaN(litres) || litres <= 0) throw new InvalidReadingException("Transfer amount must be positive");
        Tank first = from.id.compareTo(to.id) < 0 ? from : to;
        Tank second = (first == from) ? to : from;
        synchronized (first) {
            synchronized (second) {
                if (from.level < litres) {
                    throw new InvalidReadingException("NOT_ENOUGH_WATER", "Not enough water in " + from.id);
                }
                if (to.level + litres > to.capacity) {
                    throw new InvalidReadingException("OVER_CAPACITY", to.id + " does not have enough space");
                }
                from.level -= litres;
                to.level += litres;
                return new WaterReading[] {
                    new WaterReading(from.id, -litres, from.level),
                    new WaterReading(to.id, litres, to.level)
                };
            }
        }
    }

    @Override
    public synchronized String toString() {
        return String.format("%s (%s) %.0f/%.0f L (%.0f%%)", id, buildingName, level, capacity, getPercent());
    }
}
