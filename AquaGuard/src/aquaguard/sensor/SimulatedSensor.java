package aquaguard.sensor;

import aquaguard.model.Tank;
import java.util.Random;

/**
 * Simulated hardware. Each tank has its own sensor THREAD.
 * CONCEPT: Multithreading (start/sleep/stop) + Polymorphism (implements Sensor).
 * Behaviour: normal consumption, occasional leak (big drop), pump refills when tank is low.
 */
public class SimulatedSensor implements Sensor {
    private final Tank tank;
    private final ReadingQueue queue;
    private final long intervalMs;
    private final Random random = new Random();
    private static final int LEAK_ONE_IN = 90; // a leak roughly once per minute per tank
    private volatile boolean running = true;

    public SimulatedSensor(Tank tank, ReadingQueue queue, long intervalMs) {
        this.tank = tank;
        this.queue = queue;
        this.intervalMs = intervalMs;
    }

    @Override public String getTankId() { return tank.getId(); }
    @Override public void stop() { running = false; }

    @Override
    public void run() {
        double cap = tank.getCapacity();
        try {
            while (running) {
                double change;
                double pct = tank.getPercent();
                if (pct < 25 && random.nextInt(3) == 0) {
                    change = cap * 0.30;                       // pump refill
                } else if (random.nextInt(LEAK_ONE_IN) == 0) {
                    change = -cap * (0.10 + random.nextDouble() * 0.05); // leak / burst
                } else {
                    change = -cap * (0.005 + random.nextDouble() * 0.02); // normal usage
                }
                queue.put(new ReadingQueue.RawReading(tank.getId(), change));
                Thread.sleep(intervalMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // restore flag, then exit
        }
    }
}
