package aquaguard.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Immutable alert (CONCEPT: Encapsulation). */
public final class Alert {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final String tankId;
    private final AlertType type;
    private final String message;
    private final LocalDateTime time = LocalDateTime.now();

    public Alert(String tankId, AlertType type, String message) {
        this.tankId = tankId;
        this.type = type;
        this.message = message;
    }

    public String getTankId() { return tankId; }
    public AlertType getType() { return type; }
    public String getMessage() { return message; }
    public LocalDateTime getTime() { return time; }

    @Override
    public String toString() {
        return "[" + time.format(FMT) + "] " + type + " " + tankId + " - " + message;
    }
}
