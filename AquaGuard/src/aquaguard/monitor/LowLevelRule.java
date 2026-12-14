package aquaguard.monitor;

import aquaguard.model.*;
import java.util.Optional;

public class LowLevelRule implements AlertRule {
    private static final double CRITICAL_PERCENT = 20.0;
    @Override
    public Optional<Alert> check(Tank tank, WaterReading r) {
        double pct = r.getLevelAfter() * 100.0 / tank.getCapacity();
        return pct < CRITICAL_PERCENT
            ? Optional.of(new Alert(tank.getId(), AlertType.LOW_WATER, String.format("level at %.0f%%", pct)))
            : Optional.empty();
    }
}
