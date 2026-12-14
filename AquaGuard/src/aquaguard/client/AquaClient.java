package aquaguard.client;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

/** Console monitoring client. Run several of them at once. */
public class AquaClient {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5050;
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner console = new Scanner(System.in)) {
            System.out.println("Commands: LIST | ALERTS | REPORT | HISTORY <tankId> | TRANSFER <from> <to> <litres> | REFILL <tankId> <litres> | QUIT");
            while (console.hasNextLine()) {
                String cmd = console.nextLine();
                out.println(cmd);
                if (cmd.trim().equalsIgnoreCase("QUIT")) break;
                String line;
                while ((line = in.readLine()) != null && !line.equals("END")) System.out.println(line);
            }
        } catch (IOException e) {
            System.err.println("Cannot talk to server: " + e.getMessage());
        }
    }
}
