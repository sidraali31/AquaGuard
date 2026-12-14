package aquaguard.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;

/** Dashboard ki main window: upar header, neeche tanks ki table. */
public class MainWindow extends JFrame {
    private static final Color BLUE = new Color(0x0B4F8A);
    private static final Color LIGHT_BLUE = new Color(0xEAF3FB);
    private static final Color TEXT = new Color(0x17324D);
    private static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    private static final Font BOLD = BODY.deriveFont(Font.BOLD);

    private final TankTableModel tankModel = new TankTableModel();
    private final JLabel connectionLabel = new JLabel("Disconnected");
    private final ServerConnection server = new ServerConnection();
    private final JTable table = new JTable(tankModel);
    private final DefaultListModel<String> alerts = new DefaultListModel<>();
    private final DefaultListModel<String> history = new DefaultListModel<>();
    private final JLabel[] cards = new JLabel[4];
    private List<TankRow> tanks = new ArrayList<>();
    private boolean busy;
    private boolean updating; // true while show() rebuilds the table, so the history list is not cleared

    public MainWindow() {
        super("AquaGuard - IOBM");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(720, 420));
        setSize(960, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        JPanel top = new JPanel(new BorderLayout());
        top.add(createHeader(), BorderLayout.NORTH);
        top.add(createCards(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JTabbedPane side = new JTabbedPane();
        side.addTab("Alerts", new JScrollPane(new JList<>(alerts)));
        side.addTab("History", new JScrollPane(new JList<>(history)));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, createTablePanel(), side);
        split.setResizeWeight(0.7);
        add(split, BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!updating) history.clear();
        });
        new javax.swing.Timer(1000, e -> refresh()).start();
        refresh();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BLUE);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JLabel title = new JLabel("AquaGuard - Smart Water Monitoring System for IoBM");
        title.setFont(BODY.deriveFont(Font.BOLD, 22f));
        title.setForeground(Color.WHITE);
        connectionLabel.setFont(BOLD);
        connectionLabel.setForeground(Color.WHITE);

        header.add(title, BorderLayout.WEST);
        JButton reconnect = new JButton("Reconnect");
        reconnect.addActionListener(e -> refresh());
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.add(connectionLabel);
        right.add(reconnect);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel createTablePanel() {
        table.setFont(BODY);
        table.setForeground(TEXT);
        table.setRowHeight(32);
        table.getColumnModel().getColumn(4).setCellRenderer(new WaterCellRenderer());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xBBD9F2));
        table.setGridColor(new Color(0xD5E3EF));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(BOLD);
        table.getTableHeader().setBackground(LIGHT_BLUE);
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setReorderingAllowed(false);

        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createCards() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 0));
        row.setBackground(Color.WHITE);
        row.setBorder(BorderFactory.createEmptyBorder(16, 24, 0, 24));
        String[] names = {"Total tanks", "Low tanks", "Full tanks", "Alerts"};
        for (int i = 0; i < 4; i++) {
            cards[i] = new JLabel("-");
            cards[i].setFont(BODY.deriveFont(Font.BOLD, 26f));
            cards[i].setForeground(BLUE);
            JPanel card = new JPanel(new BorderLayout());
            card.setBackground(LIGHT_BLUE);
            card.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            card.add(new JLabel(names[i]), BorderLayout.NORTH);
            card.add(cards[i], BorderLayout.CENTER);
            row.add(card);
        }
        return row;
    }

    private JPanel createButtons() {
        JButton refill = new JButton("Refill");
        JButton transfer = new JButton("Transfer");
        JButton report = new JButton("Report");
        refill.addActionListener(e -> {
            if (tanks.isEmpty()) info("Wait for the tanks to load from the server.");
            else run(Dialogs.refill(this, tanks, table.getSelectedRow()));
        });
        transfer.addActionListener(e -> {
            if (tanks.size() < 2) info("You need at least 2 tanks to transfer.");
            else run(Dialogs.transfer(this, tanks, table.getSelectedRow()));
        });
        report.addActionListener(e -> run("REPORT"));
        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.add(refill);
        panel.add(transfer);
        panel.add(report);
        return panel;
    }

    /** Button wali command background mein bhejta hai. */
    private void run(String command) {
        if (command == null) return;
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return server.send(command);
            }

            @Override
            protected void done() {
                try {
                    List<String> lines = get();
                    if (command.equals("REPORT")) Dialogs.report(MainWindow.this, lines);
                    else info(lines.isEmpty() ? "Done." : lines.get(0).replaceFirst("^MSG\\|", ""));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    info(e.getCause() instanceof IOException
                            ? "Could not reach the server. Check the result before trying again." : e.getCause().getMessage());
                }
            }
        }.execute();
    }

    /** Ek waqt mein sirf ek refresh chalta hai (busy flag). */
    private void refresh() {
        if (busy) return;
        busy = true;
        int row = table.getSelectedRow();
        String selected = row < 0 ? null : tankModel.getTank(row).getId();
        new SwingWorker<Void, Void>() {
            private final List<TankRow> newTanks = new ArrayList<>();
            private final List<String> newAlerts = new ArrayList<>();
            private final List<String> newHistory = new ArrayList<>();

            @Override
            protected Void doInBackground() throws Exception {
                for (String line : server.send("LIST")) {
                    String[] p = line.split("\\|");
                    newTanks.add(new TankRow(p[1], p[2],
                            Double.parseDouble(p[3]), Double.parseDouble(p[4])));
                }
                for (String line : server.send("ALERTS")) {
                    String[] p = line.split("\\|", 6);
                    newAlerts.add(p[2] + "  " + p[3] + "  " + p[4] + ": " + p[5]);
                }
                if (selected != null) {
                    for (String line : server.send("HISTORY " + selected)) {
                        String[] p = line.split("\\|");
                        newHistory.add(p[1] + "  " + p[2] + " L  (" + p[3] + ")");
                    }
                    Collections.reverse(newHistory);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    show(newTanks, newAlerts, newHistory, selected);
                    connectionLabel.setText("Connected");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    connectionLabel.setText(e.getCause() instanceof IOException
                            ? "Disconnected" : "Server reply error");
                } finally {
                    busy = false;
                }
            }
        }.execute();
    }

    private void show(List<TankRow> newTanks, List<String> newAlerts,
            List<String> newHistory, String selected) {
        updating = true;
        int row = table.getSelectedRow();
        String current = row < 0 ? null : tankModel.getTank(row).getId();
        tanks = newTanks;
        tankModel.setTanks(tanks);
        for (int i = 0; i < tanks.size(); i++) {
            if (tanks.get(i).getId().equals(current)) table.setRowSelectionInterval(i, i);
        }
        updating = false;
        fill(alerts, newAlerts);
        if (current != null && current.equals(selected)) fill(history, newHistory);
        cards[0].setText(String.valueOf(tanks.size()));
        cards[1].setText(String.valueOf(tanks.stream().filter(t -> t.getStatus().equals("Low")).count()));
        cards[2].setText(String.valueOf(tanks.stream().filter(t -> t.getStatus().equals("Full")).count()));
        cards[3].setText(String.valueOf(newAlerts.size()));
    }

    /** List sirf tab badalta hai jab data badla ho, taake scroll na hile. */
    private void fill(DefaultListModel<String> model, List<String> items) {
        if (Collections.list(model.elements()).equals(items)) return;
        model.clear();
        items.forEach(model::addElement);
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message);
    }
}
