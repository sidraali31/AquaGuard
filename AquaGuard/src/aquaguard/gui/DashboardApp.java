package aquaguard.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Program yahan se shuru hota hai. */
public class DashboardApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) {
                System.err.println("Could not set the look and feel: " + e.getMessage());
            }
            new MainWindow().setVisible(true);
        });
    }
}
