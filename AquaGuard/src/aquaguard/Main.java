package aquaguard;

import aquaguard.model.Tank;
import aquaguard.monitor.*;
import aquaguard.sensor.*;
import aquaguard.server.AquaServer;
import java.util.*;

/** Starts the whole system: tanks -> sensor threads -> queue -> monitor thread -> socket server. */
public class Main {
    public static void main(String[] args) throws Exception {
        Map<String, Tank> tanks = new LinkedHashMap<>();
        tanks.put("T1", new Tank("T1", "Library",   10000, 8000));
        tanks.put("T2", new Tank("T2", "CBM",  15000, 6000));
        tanks.put("T3", new Tank("T3", "CCSIS",   8000, 2500));
        tanks.put("T4", new Tank("T4", "SAC",  5000, 4800));
        tanks.put("T5", new Tank("T5", "SSK",  5000, 4800));

        ReadingQueue queue = new ReadingQueue(20);
        Monitor monitor = new Monitor(tanks, queue,
                List.of(new LeakageRule(), new OverflowRule(), new LowLevelRule()));

        List<Sensor> sensors = new ArrayList<>();
        for (Tank t : tanks.values()) sensors.add(new SimulatedSensor(t, queue, 700));

        new Thread(monitor, "monitor").start();
        for (Sensor s : sensors) new Thread(s, "sensor-" + s.getTankId()).start();

        AquaServer server = new AquaServer(Integer.getInteger("aquaguard.port", 5050), tanks, monitor);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            sensors.forEach(Sensor::stop);
            monitor.stop();
            server.stop();
        }));
        server.start();
    }
}