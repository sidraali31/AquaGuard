package aquaguard.gui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** JTable ko batata hai ke kis cell mein kya dikhana hai. */
public class TankTableModel extends AbstractTableModel {
    private final String[] columns =
            {"Tank ID", "Building", "Capacity (L)", "Level (L)", "Water %", "Status"};
    private List<TankRow> tanks = new ArrayList<>();

    /** Naya data rakhta hai aur table ko refresh karwata hai. */
    public TankRow getTank(int row) { return tanks.get(row); }

    public void setTanks(List<TankRow> newTanks) {
        tanks = new ArrayList<>(newTanks);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() { return tanks.size(); }

    @Override
    public int getColumnCount() { return columns.length; }

    @Override
    public String getColumnName(int column) { return columns[column]; }

    @Override
    public Object getValueAt(int row, int column) {
        TankRow t = tanks.get(row);
        switch (column) {
            case 0: return t.getId();
            case 1: return t.getBuilding();
            case 2: return Math.round(t.getCapacity());
            case 3: return Math.round(t.getLevel());
            case 4: return t.getPercent();
            default: return t.getStatus();
        }
    }
}
