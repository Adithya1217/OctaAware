package com.octaaware.form;

import com.octaaware.component.Card;
import com.octaaware.db.DatabaseService;
import com.octaaware.model.FuelLog;
import com.octaaware.swing.PanelBorder;
import java.awt.Color;
import java.awt.Dimension;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javax.swing.GroupLayout;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public class DashboardForm extends PanelBorder {

    private final Card cardMileage = new Card();
    private final Card cardCost = new Card();
    private final Card cardCompatibility = new Card();
    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]{"Date", "Liters", "Cost", "KMPL"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public DashboardForm() {
        initComponents();
        loadDashboardData();
    }

    private void initComponents() {
        cardMileage.setGradient(new Color(0x6A, 0x11, 0xCB), new Color(0x25, 0x0C, 0x74));
        cardMileage.setData("Avg. Mileage", "--", "/com/octaaware/icon/mileage.png");

        cardCost.setGradient(new Color(0x1F, 0xDD, 0xFF), new Color(0x0E, 0x4F, 0xFF));
        cardCost.setData("Last Trip Cost", "--", "/com/octaaware/icon/cost.png");

        cardCompatibility.setGradient(new Color(0x43, 0xA0, 0x47), new Color(0x97, 0xD8, 0x54));
        cardCompatibility.setData("Compatibility", "--", "/com/octaaware/icon/compatibility.png");

        JTable table = new JTable(tableModel);
        table.setRowHeight(28);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(0, 200));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);

        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(20)
                    .addComponent(cardMileage, GroupLayout.DEFAULT_SIZE, 0, Short.MAX_VALUE)
                    .addGap(20)
                    .addComponent(cardCost, GroupLayout.DEFAULT_SIZE, 0, Short.MAX_VALUE)
                    .addGap(20)
                    .addComponent(cardCompatibility, GroupLayout.DEFAULT_SIZE, 0, Short.MAX_VALUE)
                    .addGap(20))
                .addGroup(layout.createSequentialGroup()
                    .addGap(20)
                    .addComponent(scrollPane)
                    .addGap(20))
        );

        layout.setVerticalGroup(
            layout.createSequentialGroup()
                .addGap(20)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(cardMileage, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cardCost, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(cardCompatibility, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addGap(20)
                .addComponent(scrollPane, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(20)
        );
    }

    public void loadDashboardData() {
        try {
            Map<String, String> summary = DatabaseService.getInstance().getDashboardSummary();
            updateCards(summary);
            loadRecentLogs();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void updateCards(Map<String, String> summary) {
        String avgMileage = summary.getOrDefault("averageMileage", "0");
        String lastTripCost = summary.getOrDefault("lastTripCost", "₹ 0");
        String compatibility = summary.getOrDefault("compatibility", "Unknown");

        cardMileage.setData("Avg. Mileage", avgMileage + " KMPL", "/com/octaaware/icon/mileage.png");
        cardCost.setData("Last Trip Cost", lastTripCost, "/com/octaaware/icon/cost.png");
        cardCompatibility.setData("Compatibility", compatibility, "/com/octaaware/icon/compatibility.png");
    }

    private void loadRecentLogs() throws SQLException {
        List<FuelLog> logs = DatabaseService.getInstance().getRecentFuelLogs();
        tableModel.setRowCount(0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
        DecimalFormat litersFormat = new DecimalFormat("0.0");
        DecimalFormat kmplFormat = new DecimalFormat("0.0");
        for (FuelLog log : logs) {
            String date = formatter.format(log.getDate());
            String liters = litersFormat.format(log.getLiters());
            String cost = formatCurrency(log.getCost());
            String kmpl = log.getKmpl() > 0 ? kmplFormat.format(log.getKmpl()) : "-";
            tableModel.addRow(new Object[]{date, liters, cost, kmpl});
        }
    }

    private String formatCurrency(double amount) {
        if (amount <= 0) {
            return "\u20B9 0";
        }
        return String.format("\u20B9 %,.0f", amount);
    }
}
