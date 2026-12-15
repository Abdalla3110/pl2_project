package gui;

import service.HospitalService;
import javax.swing.*;
import java.awt.*;

/** NetBeans GUI Builder form. Functional hospital operations remain in MainDashboardFrame. */
public class DoctorConsultationFrame extends JFrame {
    private final HospitalService service;
    private JTable dataTable;
    private JButton btnOpenModule;

    public DoctorConsultationFrame(HospitalService service) {
        this.service = service;
        setTitle("Hospital Management System - Doctor Consultation");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(850, 570);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        getContentPane().setLayout(null);
        JLabel lblTitle = new JLabel("Doctor Consultation");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTitle.setBounds(25, 15, 760, 32);
        getContentPane().add(lblTitle);
        JLabel lblDescription = new JLabel("Doctors can create and update consultation notes and diagnoses.");
        lblDescription.setBounds(27, 52, 790, 25);
        getContentPane().add(lblDescription);
        int y = 95;
        JLabel lbl1 = new JLabel("Record ID");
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
        JLabel lbl3 = new JLabel("Visit date");
        lbl3.setBounds(28, 167, 145, 25);
        getContentPane().add(lbl3);
        JTextField field3 = new JTextField();
        field3.setBounds(175, 167, 230, 25);
        getContentPane().add(field3);
        JLabel lbl4 = new JLabel("Symptoms");
        lbl4.setBounds(28, 203, 145, 25);
        getContentPane().add(lbl4);
        JTextField field4 = new JTextField();
        field4.setBounds(175, 203, 230, 25);
        getContentPane().add(field4);
        JLabel lbl5 = new JLabel("Diagnosis");
        lbl5.setBounds(28, 239, 145, 25);
        getContentPane().add(lbl5);
        JTextField field5 = new JTextField();
        field5.setBounds(175, 239, 230, 25);
        getContentPane().add(field5);
        dataTable = new JTable(new Object[][] {}, new String[] {"Select", "Details", "Status"});
        JScrollPane scroll = new JScrollPane(dataTable);
        scroll.setBounds(430, 95, 385, 300);
        getContentPane().add(scroll);
        btnOpenModule = new JButton("Open functional module");
        btnOpenModule.setBounds(28, 283, 210, 32);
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
        btnClose.setBounds(250, 283, 100, 32);
        btnClose.addActionListener(e -> dispose());
        getContentPane().add(btnClose);
    }
}
