package aquaguard.server;

import aquaguard.exception.InvalidReadingException;
import aquaguard.model.*;
import aquaguard.monitor.Monitor;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * CONCEPT: Socket programming + multithreading. One thread per connected client.
 * Protocol: see docs/PROTOCOL.md. One command per line; the reply is
 *   OK (or ERROR|CODE|message), then data lines, then END.
 */
public class AquaServer {
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final int MAX_ALERTS = 100;

    /** An error that is sent to the client as ERROR|CODE|message. */
    private static final class ProtocolException extends Exception {
        final String code;
        ProtocolException(String code, String message) { super(message); this.code = code; }
    }

    private final int port;
    private final Map<String, Tank> tanks;
    private final Monitor monitor;
    private volatile boolean running = true;
    private ServerSocket serverSocket;

    public AquaServer(int port, Map<String, Tank> tanks, Monitor monitor) {
        this.port = port; this.tanks = tanks; this.monitor = monitor;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("AquaGuard server listening on port " + port);
        while (running) {
            try {
                Socket client = serverSocket.accept();
                Thread worker = new Thread(() -> handleClient(client), "client-" + client.getPort());
                worker.start();
            } catch (SocketException e) {
                if (running) throw e; // closed on purpose = normal shutdown
            }
        }
    }

    public void stop() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) { }
    }

    private void handleClient(Socket socket) {
        try (socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.trim().equalsIgnoreCase("QUIT")) break;
                try {
                    List<String> lines = execute(line.trim());
                    out.println("OK");
                    lines.forEach(out::println);
                } catch (ProtocolException e) {
                    out.println("ERROR|" + e.code + "|" + clean(e.getMessage()));
                } catch (RuntimeException e) {
                    out.println("ERROR|SERVER_ERROR|" + clean(String.valueOf(e.getMessage())));
                }
                out.println("END");
            }
        } catch (IOException e) {
            System.err.println("Client connection problem: " + e.getMessage());
        }
    }

    private List<String> execute(String request) throws ProtocolException {
        String[] p = request.split("\\s+");
        List<String> out = new ArrayList<>();
        switch (p[0].toUpperCase()) {
            case "LIST":
                for (Tank t : tanks.values()) {
                    out.add(String.format(Locale.US, "TANK|%s|%s|%.1f|%.1f",
                            t.getId(), clean(t.getBuildingName()), t.getCapacity(), t.getLevel()));
                }
                return out;
            case "ALERTS": {
                List<Alert> all = monitor.getAlerts();
                for (int i = all.size() - 1; i >= 0 && out.size() < MAX_ALERTS; i--) { // newest first
                    Alert a = all.get(i);
                    out.add("ALERT|" + (i + 1) + "|" + a.getTime().format(ISO) + "|" + a.getTankId()
                            + "|" + protocolType(a.getType()) + "|" + clean(a.getMessage()));
                }
                return out;
            }
            case "HISTORY":
                for (WaterReading r : monitor.getHistory(requireTank(p, 1).getId())) { // oldest first
                    out.add(String.format(Locale.US, "READING|%s|%.1f|%.1f",
                            r.getTime().format(ISO), r.getLevelAfter(), r.getChange()));
                }
                return out;
            case "REFILL": {
                Tank t = requireTank(p, 1);
                double litres = amount(p, 2);
                try {
                    monitor.refill(t.getId(), litres);
                } catch (InvalidReadingException e) {
                    throw new ProtocolException(e.getCode(), e.getMessage());
                }
                out.add(String.format(Locale.US, "MSG|Added %.1f L to %s. Level is now %.1f L.", litres, t.getId(), t.getLevel()));
                return out;
            }
            case "TRANSFER": {
                Tank from = requireTank(p, 1);
                Tank to = requireTank(p, 2);
                double litres = amount(p, 3);
                try {
                    monitor.transfer(from.getId(), to.getId(), litres);
                } catch (InvalidReadingException e) {
                    throw new ProtocolException(e.getCode(), e.getMessage());
                }
                out.add(String.format(Locale.US, "MSG|Moved %.1f L from %s to %s.", litres, from.getId(), to.getId()));
                return out;
            }
            case "REPORT":
                for (String[] row : monitor.getReportRows()) {
                    out.add("REPORT|" + String.join("|", row));
                }
                return out;
            default:
                throw new ProtocolException("UNKNOWN_COMMAND", "Unknown command");
        }
    }

    private Tank requireTank(String[] p, int index) throws ProtocolException {
        Tank t = index < p.length ? tanks.get(p[index]) : null;
        if (t == null) {
            throw new ProtocolException("UNKNOWN_TANK", "Tank " + (index < p.length ? p[index] : "") + " not found");
        }
        return t;
    }

    private double amount(String[] p, int index) throws ProtocolException {
        try {
            if (index >= p.length) throw new NumberFormatException();
            double v = Double.parseDouble(p[index]);
            if (Double.isNaN(v) || Double.isInfinite(v) || v <= 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException e) {
            throw new ProtocolException("BAD_AMOUNT", "Litres must be a number greater than 0");
        }
    }

    private static String protocolType(AlertType t) {
        switch (t) {
            case LOW_WATER: return "LOW";
            case POSSIBLE_LEAKAGE: return "LEAK";
            default: return t.name();
        }
    }

    /** '|' separates the fields, so it must never appear inside a value. */
    private static String clean(String text) {
        return text.replace('|', '/').replace('\n', ' ');
    }
}
