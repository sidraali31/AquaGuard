package aquaguard.monitor;

import aquaguard.exception.InvalidReadingException;
import aquaguard.model.*;
import aquaguard.sensor.ReadingQueue;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single consumer thread: takes raw readings, updates the tank, runs all rules,
 * stores history and alerts. Server threads only READ from here (thread-safe getters).
 */
public class Monitor implements Runnable {
    private static final int MAX_HISTORY = 50;

    private final Map<String, Tank> tanks;
    private final ReadingQueue queue;
    private final List<AlertRule> rules;
    private final Map<String, Deque<WaterReading>> history = new ConcurrentHashMap<>();
    private final List<Alert> alerts = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, double[]> stats = new HashMap<>(); // tankId -> {readings, levelSum, alerts}, guarded by stats
    private final Map<String, AlertType> lastAlert = new ConcurrentHashMap<>(); // used by monitor AND client threads
    private volatile boolean running = true;

    public Monitor(Map<String, Tank> tanks, ReadingQueue queue, List<AlertRule> rules) {
        this.tanks = tanks;
        this.queue = queue;
        this.rules = rules;
        for (String id : tanks.keySet()) {
            history.put(id, new ArrayDeque<>());
            stats.put(id, new double[3]);
        }
    }

    public void stop() { running = false; }

    /** Rows {tankId, readings, average level, alerts} for REPORT, counted in memory. */
    public List<String[]> getReportRows() {
        List<String[]> rows = new ArrayList<>();
        for (String id : tanks.keySet()) {
            synchronized (stats) {
                double[] s = stats.get(id);
                long count = (long) s[0];
                rows.add(new String[] {id, String.valueOf(count),
                    String.format(Locale.US, "%.1f", count == 0 ? 0.0 : s[1] / count), String.valueOf((long) s[2])});
            }
        }
        return rows;
    }

    /** REFILL command: check and add inside one lock on the tank, so the check cannot go stale. */
    public void refill(String tankId, double litres) throws InvalidReadingException {
        Tank tank = tanks.get(tankId);
        if (tank == null) throw new InvalidReadingException("UNKNOWN_TANK", "Tank " + tankId + " not found");
        WaterReading reading;
        synchronized (tank) {
            if (Double.isNaN(litres) || litres <= 0) throw new InvalidReadingException("BAD_AMOUNT", "Litres must be greater than 0");
            if (tank.getLevel() + litres > tank.getCapacity()) {
                throw new InvalidReadingException("OVER_CAPACITY", tankId + " does not have enough space");
            }
            reading = tank.applyChange(litres);
        }
        record(reading);
        evaluate(tank, reading);
    }

    @Override
    public void run() {
        try {
            while (running) {
                ReadingQueue.RawReading raw = queue.take();
                process(raw.tankId, raw.change);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Public so server commands (e.g. REFILL) and tests can reuse the same pipeline. */
    public void process(String tankId, double change) {
        Tank tank = tanks.get(tankId);
        if (tank == null) return;
        try {
            WaterReading reading = tank.applyChange(change);
            record(reading);
            evaluate(tank, reading);
        } catch (InvalidReadingException e) {
            System.err.println("Rejected reading: " + e.getMessage()); // system keeps running
        }
    }

    /** TRANSFER command: moves water between two tanks, records both readings, checks low/overflow. */
    public void transfer(String fromId, String toId, double litres) throws InvalidReadingException {
        Tank from = tanks.get(fromId);
        Tank to = tanks.get(toId);
        if (from == null || to == null) throw new InvalidReadingException("UNKNOWN_TANK", "Tank not found");
        WaterReading[] result = Tank.transfer(from, to, litres);
        for (WaterReading r : result) {
            record(r);
            // a transfer is planned, not a leak: check the level with a zero-change reading
            evaluate(tanks.get(r.getTankId()), new WaterReading(r.getTankId(), 0, r.getLevelAfter()));
        }
    }

    private void record(WaterReading r) {
        synchronized (stats) {
            double[] st = stats.get(r.getTankId());
            st[0]++;
            st[1] += r.getLevelAfter();
        }
        Deque<WaterReading> d = history.get(r.getTankId());
        synchronized (d) {
            d.addLast(r);
            if (d.size() > MAX_HISTORY) d.removeFirst();
        }
    }

    private synchronized void evaluate(Tank tank, WaterReading reading) {
        Alert fired = null;
        for (AlertRule rule : rules) {
            Optional<Alert> a = rule.check(tank, reading);
            if (a.isPresent()) { fired = a.get(); break; }
        }
        AlertType previous = lastAlert.get(tank.getId());
        if (fired == null) {
            lastAlert.remove(tank.getId());
        } else if (fired.getType() != previous || fired.getType() == AlertType.POSSIBLE_LEAKAGE) {
            lastAlert.put(tank.getId(), fired.getType()); // avoid spamming the same alert
            alerts.add(fired);
            synchronized (stats) { stats.get(tank.getId())[2]++; }
            System.out.println("ALERT " + fired);
        }
    }

    public List<Alert> getAlerts() {
        synchronized (alerts) { return new ArrayList<>(alerts); }
    }

    public List<WaterReading> getHistory(String tankId) {
        Deque<WaterReading> d = history.get(tankId);
        if (d == null) return List.of();
        synchronized (d) { return new ArrayList<>(d); }
    }
}