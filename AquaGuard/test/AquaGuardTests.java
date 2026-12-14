import aquaguard.exception.InvalidReadingException;
import aquaguard.model.*;
import aquaguard.monitor.*;
import aquaguard.sensor.ReadingQueue;
import java.util.*;

/** Plain-Java test runner (no JUnit needed). Run: see README. */
public class AquaGuardTests {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) passed++; else failed++;
    }

    static Monitor monitorFor(Tank t) {
        Map<String, Tank> m = new LinkedHashMap<>();
        m.put(t.getId(), t);
        return new Monitor(m, new ReadingQueue(5), List.of(new LeakageRule(), new OverflowRule(), new LowLevelRule()));
    }

    public static void main(String[] args) throws Exception {
        // 1. normal reading -> no alert
        Tank t = new Tank("T1", "A", 1000, 600);
        Monitor mon = monitorFor(t);
        mon.process("T1", -10);
        check("normal reading raises no alert", mon.getAlerts().isEmpty());

        // 2. low water
        t = new Tank("T2", "A", 1000, 250);
        mon = monitorFor(t);
        mon.process("T2", -60);
        check("low water alert", mon.getAlerts().size() == 1 && mon.getAlerts().get(0).getType() == AlertType.LOW_WATER);

        // 3. overflow
        t = new Tank("T3", "A", 1000, 900);
        mon = monitorFor(t);
        mon.process("T3", +80);
        check("overflow alert", mon.getAlerts().size() == 1 && mon.getAlerts().get(0).getType() == AlertType.OVERFLOW);

        // 4. leakage
        t = new Tank("T4", "A", 1000, 800);
        mon = monitorFor(t);
        mon.process("T4", -120);
        check("leakage alert", mon.getAlerts().size() == 1 && mon.getAlerts().get(0).getType() == AlertType.POSSIBLE_LEAKAGE);

        // 5. invalid reading
        Tank bad = new Tank("T5", "A", 1000, 500);
        boolean thrown = false;
        try { bad.applyChange(Double.NaN); } catch (InvalidReadingException e) { thrown = true; }
        check("NaN reading throws InvalidReadingException", thrown);
        thrown = false;
        try { bad.applyChange(5000); } catch (InvalidReadingException e) { thrown = true; }
        check("change larger than capacity rejected", thrown);
        check("level unchanged after rejected readings", bad.getLevel() == 500);

        // 6. level is clamped
        Tank clamp = new Tank("T6", "A", 1000, 100);
        clamp.applyChange(-900);
        check("level never goes below 0", clamp.getLevel() == 0);

        // 7. concurrency: 50 threads x 1000 (+1 then -1) must end at the start value
        final Tank shared = new Tank("T7", "A", 1_000_000, 500_000);
        Thread[] threads = new Thread[50];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try {
                    for (int k = 0; k < 1000; k++) { shared.applyChange(+1); shared.applyChange(-1); }
                } catch (InvalidReadingException ignored) { }
            });
            threads[i].start();
        }
        for (Thread th : threads) th.join();
        check("50 concurrent threads: level stays exactly 500000", shared.getLevel() == 500_000);

        // 8. producer/consumer queue: nothing lost, wait/notify works with small buffer
        final ReadingQueue q = new ReadingQueue(3);
        final int total = 500;
        final int[] received = {0};
        Thread consumer = new Thread(() -> {
            try { for (int i = 0; i < total; i++) { q.take(); received[0]++; } }
            catch (InterruptedException ignored) { }
        });
        Thread producer = new Thread(() -> {
            try { for (int i = 0; i < total; i++) q.put(new ReadingQueue.RawReading("X", i)); }
            catch (InterruptedException ignored) { }
        });
        consumer.start(); producer.start();
        producer.join(5000); consumer.join(5000);
        check("queue delivers all 500 readings with buffer of 3", received[0] == total && q.size() == 0);

        // 9. TRANSFER keeps the total water constant
        Tank a = new Tank("A1", "X", 1000, 600), b = new Tank("B1", "X", 1000, 100);
        Tank.transfer(a, b, 250);
        check("transfer moves water and keeps the total", a.getLevel() == 350 && b.getLevel() == 350);

        // 10. TRANSFER rejects impossible requests
        boolean noWater = false, overflow = false, same = false;
        try { Tank.transfer(a, b, 500); } catch (InvalidReadingException e) { noWater = true; }
        try { Tank.transfer(new Tank("A2", "X", 1000, 900), new Tank("B2", "X", 1000, 900), 200); } catch (InvalidReadingException e) { overflow = true; }
        try { Tank.transfer(a, a, 10); } catch (InvalidReadingException e) { same = true; }
        check("transfer rejected: not enough water", noWater);
        check("transfer rejected: destination would overflow", overflow);
        check("transfer rejected: same tank", same);
        check("failed transfers change nothing", a.getLevel() == 350 && b.getLevel() == 350);

        // 11. DEADLOCK TEST: opposite transfers at the same time must finish (no freeze) and keep the total
        final Tank x = new Tank("D1", "X", 1_000_000, 500_000), y = new Tank("D2", "X", 1_000_000, 500_000);
        Thread t1 = new Thread(() -> {
            try { for (int k = 0; k < 20000; k++) Tank.transfer(x, y, 1); } catch (InvalidReadingException ignored) { }
        });
        Thread t2 = new Thread(() -> {
            try { for (int k = 0; k < 20000; k++) Tank.transfer(y, x, 1); } catch (InvalidReadingException ignored) { }
        });
        t1.start(); t2.start();
        t1.join(10000); t2.join(10000);
        boolean finished = !t1.isAlive() && !t2.isAlive();
        check("opposite transfers T1->T2 and T2->T1 do not deadlock", finished);
        check("total water unchanged after 40000 transfers", x.getLevel() + y.getLevel() == 1_000_000);

        System.out.println("\nPassed: " + passed + "  Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
