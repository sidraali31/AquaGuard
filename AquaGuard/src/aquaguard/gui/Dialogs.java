package aquaguard.gui;

import java.awt.Component;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Refill, Transfer aur Report ki windows. */
public class Dialogs {

    /** Sahi input par command string deta hai, Cancel par null. */
    public static String refill(Component parent, List<TankRow> tanks, int selected) {
        JComboBox<String> tank = combo(tanks, selected);
        JTextField litres = new JTextField();
        while (ask(parent, "Refill", new JLabel("Tank"), tank, new JLabel("Litres"), litres)) {
            TankRow t = tanks.get(tank.getSelectedIndex());
            double amount = parse(litres.getText());
            if (amount <= 0) error(parent, "Enter a number of litres greater than 0.");
            else if (amount > t.getCapacity() - t.getLevel()) error(parent, "The tank does not have enough space.");
            else return String.format(Locale.US, "REFILL %s %.2f", t.getId(), amount);
        }
        return null;
    }

    public static String transfer(Component parent, List<TankRow> tanks, int selected) {
        JComboBox<String> from = combo(tanks, selected);
        JComboBox<String> to = combo(tanks, selected == 0 ? 1 : 0);
        JTextField litres = new JTextField();
        while (ask(parent, "Transfer", new JLabel("From"), from, new JLabel("To"), to,
                new JLabel("Litres"), litres)) {
            TankRow a = tanks.get(from.getSelectedIndex());
            TankRow b = tanks.get(to.getSelectedIndex());
            double amount = parse(litres.getText());
            if (a.getId().equals(b.getId())) error(parent, "Choose two different tanks.");
            else if (amount <= 0) error(parent, "Enter a number of litres greater than 0.");
            else if (amount > a.getLevel()) error(parent, "The source tank does not have that much water.");
            else if (amount > b.getCapacity() - b.getLevel()) error(parent, "The destination tank does not have enough space.");
            else return String.format(Locale.US, "TRANSFER %s %s %.2f", a.getId(), b.getId(), amount);
        }
        return null;
    }

    public static void report(Component parent, List<String> lines) {
        DefaultTableModel model = new DefaultTableModel(
                new String[] {"Tank", "Readings", "Average (L)", "Alerts"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (String line : lines) {
            String[] p = line.split("\\|");
            if (p.length >= 5) model.addRow(new Object[] {p[1], p[2], p[3], p[4]});
        }
        JOptionPane.showMessageDialog(parent, new JScrollPane(new JTable(model)),
                "Report", JOptionPane.PLAIN_MESSAGE);
    }

    private static JComboBox<String> combo(List<TankRow> tanks, int selected) {
        JComboBox<String> box = new JComboBox<>();
        for (TankRow t : tanks) box.addItem(t.getId() + " (" + t.getBuilding() + ")");
        if (selected >= 0 && selected < tanks.size()) box.setSelectedIndex(selected);
        return box;
    }

    private static boolean ask(Component parent, String title, JComponent... fields) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        for (JComponent f : fields) panel.add(f);
        return JOptionPane.showConfirmDialog(parent, panel, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private static double parse(String text) {
        try {
            double d = Double.parseDouble(text.trim());
            return Double.isFinite(d) ? d : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Input check", JOptionPane.ERROR_MESSAGE);
    }
}
