package aquaguard.sensor;

/** CONCEPT: Abstraction/Interface - the system does not care if a sensor is real or simulated. */
public interface Sensor extends Runnable {
    String getTankId();
    void stop();
}
