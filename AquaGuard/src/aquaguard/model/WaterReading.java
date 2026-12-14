package aquaguard.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** One reading: how much the level changed and what the level became. */
public final class WaterReading {
    private final String tankId;
    private final double change;      // litres, negative = consumption/loss
    private final double levelAfter;  // litres
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final LocalDateTime time = LocalDateTime.now();

    public WaterReading(String tankId, double change, double levelAfter) {
        this.tankId = tankId;
        this.change = change;
        this.levelAfter = levelAfter;
    }

    public String getTankId() { return tankId; }
    public double getChange() { return change; }
    public double getLevelAfter() { return levelAfter; }
    public LocalDateTime getTime() { return time; }

    @Override
    public String toString() {
        return String.format("%s %s change=%.1fL level=%.1fL", time.format(FMT), tankId, change, levelAfter);
    }
}
