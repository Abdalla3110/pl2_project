package gui;

import service.HospitalService;
import javax.swing.*;
import java.awt.*;

/** NetBeans GUI Builder form. Functional hospital operations remain in MainDashboardFrame. */
public class AppointmentFrame extends JFrame {
    private final HospitalService service;
    private JTable dataTable;
    private JButton btnOpenModule;

    public AppointmentFrame(HospitalService service) {
        this.service = service;
        setTitle("Hospital Management System - Appointment Management");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(850, 570);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        getContentPane().setLayout(null);
        JLabel lblTitle = new JLabel("Appointment Management");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTitle.setBounds(25, 15, 760, 32);
        getContentPane().add(lblTitle);
        JLabel lblDescription = new JLabel("Book, update, cancel and track patient appointments.");
        lblDescription.setBounds(27, 52, 790, 25);
        getContentPane().add(lblDescription);
        int y = 95;
        JLabel lbl1 = new JLabel("Appointment ID");
        lbl1.setBounds(28, 95, 145, 25);
        getContentPane().add(lbl1);
        JTextField field1 = new JTextField();
        field1.setBounds(175, 95, 230, 25);
        getContentPane().add(field1);
        JLabel lbl2 = new JLabel("Patient");
        lbl2.setBounds(28, 131, 145, 25);
        getContentPane().add(lbl2);
        JTextField field2 = new JTextField();
        field2.setBounds(175, 131, 230, 25);
        getContentPane().add(field2);
        JLabel lbl3 = new JLabel("Doctor");
        lbl3.setBounds(28, 167, 145, 25);
        getContentPane().add(lbl3);
        JTextField field3 = new JTextField();
        field3.setBounds(175, 167, 230, 25);
        getContentPane().add(field3);
        JLabel lbl4 = new JLabel("Date (yyyy-MM-dd)");
        lbl4.setBounds(28, 203, 145, 25);
        getContentPane().add(lbl4);
        JTextField field4 = new JTextField();
        field4.setBounds(175, 203, 230, 25);
        getContentPane().add(field4);
        JLabel lbl5 = new JLabel("Time (HH:mm)");
        lbl5.setBounds(28, 239, 145, 25);
        getContentPane().add(lbl5);
        JTextField field5 = new JTextField();
        field5.setBounds(175, 239, 230, 25);
        getContentPane().add(field5);
        JLabel lbl6 = new JLabel("Duration (minutes)");
        lbl6.setBounds(28, 275, 145, 25);
        getContentPane().add(lbl6);
        JTextField field6 = new JTextField();
        field6.setBounds(175, 275, 230, 25);
        getContentPane().add(field6);
        JLabel lbl7 = new JLabel("Status");
        lbl7.setBounds(28, 311, 145, 25);
        getContentPane().add(lbl7);
        JTextField field7 = new JTextField();
        field7.setBounds(175, 311, 230, 25);
        getContentPane().add(field7);
        dataTable = new JTable(new Object[][] {}, new String[] {"Select", "Details", "Status"});
        JScrollPane scroll = new JScrollPane(dataTable);
        scroll.setBounds(430, 95, 385, 300);
        getContentPane().add(scroll);
        btnOpenModule = new JButton("Open functional module");
        btnOpenModule.setBounds(28, 355, 210, 32);
        btnOpenModule.addActionListener(e -> {
            if (service.getCurrentUser() == null) {
                JOptionPane.showMessageDialog(this, "Please log in first.");
                return;
            }
            new MainDashboardFrame(service).setVisible(true);
            dispose();
        });
        getContentPane().add(btnOpenModule);
        JButton btnClose = new JButton("Close");
        btnClose.setBounds(250, 355, 100, 32);
        btnClose.addActionListener(e -> dispose());
        getContentPane().add(btnClose);
    }
}
