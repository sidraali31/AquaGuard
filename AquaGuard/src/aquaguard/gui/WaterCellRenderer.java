package aquaguard.gui;

import java.awt.Color;
import java.awt.Component;
import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/** "Water %" column mein rangeen progress bar banata hai. */
public class WaterCellRenderer implements TableCellRenderer {
    private final JProgressBar bar = new JProgressBar(0, 100);

    public WaterCellRenderer() {
        bar.setStringPainted(true);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean selected, boolean focus, int row, int column) {
        double percent = (Double) value;
        bar.setValue((int) percent);
        bar.setString(Math.round(percent) + "%");
        if (percent < 20) bar.setForeground(new Color(0xE57373));
        else if (percent >= 95) bar.setForeground(new Color(0xF6D743));
        else bar.setForeground(new Color(0x81C784));
        bar.setBackground(Color.WHITE);
        return bar;
    }
}
