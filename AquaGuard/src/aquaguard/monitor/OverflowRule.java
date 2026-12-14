package aquaguard.monitor;

import aquaguard.model.*;
import java.util.Optional;

public class OverflowRule implements AlertRule {
    private static final double OVERFLOW_PERCENT = 95.0;
    @Override
    public Optional<Alert> check(Tank tank, WaterReading r) {
        double pct = r.getLevelAfter() * 100.0 / tank.getCapacity();
        return pct >= OVERFLOW_PERCENT
            ? Optional.of(new Alert(tank.getId(), AlertType.OVERFLOW, String.format("level at %.0f%%", pct)))
            : Optional.empty();
    }
}
