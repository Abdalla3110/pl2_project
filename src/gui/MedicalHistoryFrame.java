package gui;

import service.HospitalService;
import javax.swing.*;
import java.awt.*;

/** NetBeans GUI Builder form. Functional hospital operations remain in MainDashboardFrame. */
public class MedicalHistoryFrame extends JFrame {
    private final HospitalService service;
    private JTable dataTable;
    private JButton btnOpenModule;

    public MedicalHistoryFrame(HospitalService service) {
        this.service = service;
        setTitle("Hospital Management System - Medical History");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(850, 570);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        getContentPane().setLayout(null);
        JLabel lblTitle = new JLabel("Medical History");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTitle.setBounds(25, 15, 760, 32);
        getContentPane().add(lblTitle);
        JLabel lblDescription = new JLabel("Search and review a patient’s previous medical records.");
        lblDescription.setBounds(27, 52, 790, 25);
        getContentPane().add(lblDescription);
        int y = 95;
        JLabel lbl1 = new JLabel("Patient ID or name");
        lbl1.setBounds(28, 95, 145, 25);
        getContentPane().add(lbl1);
        JTextField field1 = new JTextField();
        field1.setBounds(175, 95, 230, 25);
        getContentPane().add(field1);
        dataTable = new JTable(new Object[][] {}, new String[] {"Select", "Details", "Status"});
        JScrollPane scroll = new JScrollPane(dataTable);
        scroll.setBounds(430, 95, 385, 300);
        getContentPane().add(scroll);
        btnOpenModule = new JButton("Open functional module");
        btnOpenModule.setBounds(28, 260, 210, 32);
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
        btnClose.setBounds(250, 260, 100, 32);
        btnClose.addActionListener(e -> dispose());
        getContentPane().add(btnClose);
    }
}
