package com.octaaware.main;

import com.octaaware.component.Header;
import com.octaaware.component.Menu;
import com.octaaware.event.EventFormClosed;
import com.octaaware.form.AddFuelLogForm;
import com.octaaware.form.CompatibilityForm;
import com.octaaware.form.DashboardForm;
import com.octaaware.form.FuelStationsForm;
import com.octaaware.form.MyVehicleForm;
import com.octaaware.form.SettingsForm;
import com.octaaware.model.User;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;

public class Main extends JFrame {

    private Point initialClick;
    private CardLayout cardLayout;
    private JPanel contentPanel;
    private DashboardForm dashboardForm;
    private final User user;

    public Main(User user) {
        this.user = user;
        init();
    }

    private void init() {
        setUndecorated(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(0xF5, 0xF5, 0xF5));
        setLayout(new BorderLayout());

        Menu menu = new Menu();
        menu.showUserProfile(user);
        add(menu, BorderLayout.WEST);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setOpaque(false);

        Header header = new Header();
        header.setOpaque(true);
        header.setParentFrame(this); // Set parent frame for close/minimize buttons
        mainPanel.add(header, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setOpaque(false);

        dashboardForm = new DashboardForm();
        EventFormClosed formClosedListener = () -> {
            cardLayout.show(contentPanel, "Dashboard");
            dashboardForm.loadDashboardData();
        };
        AddFuelLogForm addFuelLogForm = new AddFuelLogForm(formClosedListener);
        FuelStationsForm fuelStationsForm = new FuelStationsForm();
        MyVehicleForm myVehicleForm = new MyVehicleForm();
        CompatibilityForm compatibilityForm = new CompatibilityForm();
        SettingsForm settingsForm = new SettingsForm();

        contentPanel.add(dashboardForm, "Dashboard");
        contentPanel.add(addFuelLogForm, "Add Fuel Log");
        contentPanel.add(fuelStationsForm, "Fuel Stations");
        contentPanel.add(myVehicleForm, "My Vehicle");
        contentPanel.add(compatibilityForm, "Compatibility");
        contentPanel.add(settingsForm, "Settings");

        cardLayout.show(contentPanel, "Dashboard");

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        menu.addEventMenuSelected(index -> {
            switch (index) {
                case 1 -> {
                    dashboardForm.loadDashboardData();
                    cardLayout.show(contentPanel, "Dashboard");
                }
                case 2 -> cardLayout.show(contentPanel, "Add Fuel Log");
                case 3 -> cardLayout.show(contentPanel, "Fuel Stations");
                case 5 -> cardLayout.show(contentPanel, "My Vehicle");
                case 6 -> cardLayout.show(contentPanel, "Compatibility");
                case 8 -> cardLayout.show(contentPanel, "Settings");
                default -> {
                }
            }
        });

        addDragCapability();
    }

    private void addDragCapability() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                initialClick = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (initialClick != null) {
                    int thisX = getLocation().x;
                    int thisY = getLocation().y;
                    int xMoved = e.getX() - initialClick.x;
                    int yMoved = e.getY() - initialClick.y;
                    int x = thisX + xMoved;
                    int y = thisY + yMoved;
                    setLocation(x, y);
                }
            }
        };

        getContentPane().addMouseListener(adapter);
        getContentPane().addMouseMotionListener(adapter);
    }
}
