import aquaguard.gui.ServerConnection;
import aquaguard.model.Tank;
import aquaguard.monitor.*;
import aquaguard.sensor.ReadingQueue;
import aquaguard.server.AquaServer;
import java.util.*;

/** Checks that the server speaks docs/PROTOCOL.md, using the dashboard's own ServerConnection. */
public class ProtocolTests {
    static int passed, failed;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) passed++; else failed++;
    }
    static List<String> send(ServerConnection c, String cmd) throws Exception { return c.send(cmd); }
    static String errorOf(ServerConnection c, String cmd) {
        try { c.send(cmd); return "no error"; }
        catch (ServerConnection.ServerException e) { return e.getMessage(); }
        catch (Exception e) { return "other: " + e; }
    }

    public static void main(String[] args) throws Exception {
        Map<String, Tank> tanks = new LinkedHashMap<>();
        tanks.put("T1", new Tank("T1", "Library", 10000, 5000));
        tanks.put("T2", new Tank("T2", "Hostel A", 8000, 1000));
        Monitor monitor = new Monitor(tanks, new ReadingQueue(5), List.of(new LeakageRule(), new OverflowRule(), new LowLevelRule()));
        monitor.process("T2", -500);   // makes a LOW alert and a history entry
        AquaServer server = new AquaServer(5057, tanks, monitor);
        Thread t = new Thread(() -> { try { server.start(); } catch (Exception ignored) { } });
        t.setDaemon(true); t.start();
        Thread.sleep(500);
        System.setProperty("aquaguard.port", "5057");
        ServerConnection c = new ServerConnection();

        List<String> list = send(c, "LIST");
        check("LIST gives TANK|id|building|capacity|level", list.size() == 2 && list.get(0).equals("TANK|T1|Library|10000.0|5000.0"));
        List<String> alerts = send(c, "ALERTS");
        check("ALERTS: ALERT|number|time|tank|type|message", alerts.size() == 1
            && alerts.get(0).matches("ALERT\\|1\\|\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\|T2\\|LOW\\|.*"));
        List<String> hist = send(c, "HISTORY T2");
        check("HISTORY: READING|time|level|change", hist.size() == 1 && hist.get(0).matches("READING\\|[^|]+\\|500\\.0\\|-500\\.0"));
        check("REFILL answers MSG|...", send(c, "REFILL T1 1000").get(0).startsWith("MSG|") && tanks.get("T1").getLevel() == 6000);
        check("TRANSFER answers MSG|...", send(c, "TRANSFER T1 T2 500").get(0).startsWith("MSG|")
            && tanks.get("T1").getLevel() == 5500 && tanks.get("T2").getLevel() == 1000);
        List<String> rep = send(c, "REPORT");
        check("REPORT: REPORT|tank|count|average|alerts", rep.size() == 2 && rep.get(0).matches("REPORT\\|T1\\|\\d+\\|[\\d.]+\\|\\d+"));
        check("unknown tank -> error", errorOf(c, "REFILL T9 100").contains("T9"));
        check("bad amount -> error", errorOf(c, "REFILL T1 abc").toLowerCase().contains("number"));
        check("not enough water -> error", errorOf(c, "TRANSFER T2 T1 99999").contains("Not enough"));
        check("no space -> error", errorOf(c, "REFILL T1 99999").contains("space"));
        check("unknown command -> friendly message", errorOf(c, "FLY").contains("not available"));
        check("server still alive after errors", send(c, "LIST").size() == 2);
        System.out.println("\nPassed: " + passed + "  Failed: " + failed);
        System.exit(failed > 0 ? 1 : 0);
    }
}
