package aquaguard.monitor;

import aquaguard.model.*;
import java.util.Optional;

/** A sudden drop bigger than 8% of capacity in one reading = possible leakage. */
public class LeakageRule implements AlertRule {
    private static final double SUDDEN_DROP_PERCENT = 8.0;
    @Override
    public Optional<Alert> check(Tank tank, WaterReading r) {
        double dropPct = -r.getChange() * 100.0 / tank.getCapacity();
        return dropPct > SUDDEN_DROP_PERCENT
            ? Optional.of(new Alert(tank.getId(), AlertType.POSSIBLE_LEAKAGE,
                  String.format("sudden drop of %.1f%% (%.0f L)", dropPct, -r.getChange())))
            : Optional.empty();
    }
}
