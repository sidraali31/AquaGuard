package aquaguard.gui;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Server se socket par baat karta hai. Sirf SwingWorker se call karo. */
public class ServerConnection {
    /** Set with -Daquaguard.host=... and -Daquaguard.port=... (default: this computer, port 5050). */
    private static String host() { return System.getProperty("aquaguard.host", "localhost"); }
    private static int port() { return Integer.getInteger("aquaguard.port", 5050); }

    /** Server ne ERROR bheja. */
    public static class ServerException extends Exception {
        public ServerException(String code, String message) {
            super(code.equals("UNKNOWN_COMMAND")
                    ? "This feature is not available on the server yet." : message);
        }
    }

    public List<String> send(String command) throws IOException, ServerException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host(), port()), 2000);
            socket.setSoTimeout(3000);
            PrintWriter out = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8));
            out.println(command);
            String status = in.readLine();
            List<String> lines = new ArrayList<>();
            String line;
            while ((line = in.readLine()) != null && !line.equals("END")) {
                lines.add(line);
            }
            if (status == null || line == null) throw new IOException("Incomplete reply");
            if (status.startsWith("ERROR|")) {
                String[] p = status.split("\\|", 3);
                throw new ServerException(p[1], p.length > 2 ? p[2] : p[1]);
            }
            if (!status.equals("OK")) throw new IOException("Invalid reply: " + status);
            return lines;
        }
    }
}
