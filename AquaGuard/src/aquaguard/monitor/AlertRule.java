package aquaguard.monitor;

import aquaguard.model.Alert;
import aquaguard.model.Tank;
import aquaguard.model.WaterReading;
import java.util.Optional;

/** CONCEPT: Polymorphism - Monitor treats every rule the same way. */
public interface AlertRule {
    Optional<Alert> check(Tank tank, WaterReading reading);
}
