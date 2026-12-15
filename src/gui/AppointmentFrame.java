package gui;

import service.HospitalService;
import javax.swing.*;
import java.awt.*;
import javax.swing.table.DefaultTableModel;

/** NetBeans GUI Builder form. Functional hospital operations remain in MainDashboardFrame. */
public class AppointmentFrame extends JFrame {

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lbl1;
    private javax.swing.JTextField field1;
    private javax.swing.JLabel lbl2;
    private javax.swing.JTextField field2;
    private javax.swing.JLabel lbl3;
    private javax.swing.JTextField field3;
    private javax.swing.JLabel lbl4;
    private javax.swing.JTextField field4;
    private javax.swing.JLabel lbl5;
    private javax.swing.JTextField field5;
    private javax.swing.JLabel lbl6;
    private javax.swing.JTextField field6;
    private javax.swing.JLabel lbl7;
    private javax.swing.JTextField field7;
    private javax.swing.JTable dataTable;
    private javax.swing.JButton btnOpenModule;
    private javax.swing.JButton btnClose;
    // End of variables declaration//GEN-END:variables

    private final HospitalService service;

    public AppointmentFrame(HospitalService service) {
        this.service = service;
        initComponents();
        setSize(850, 570);
        setLocationRelativeTo(null);
        dataTable.setModel(new DefaultTableModel(new String[] {"Select", "Details", "Status"}, 0));
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblTitle = new javax.swing.JLabel();
        lblTitle.setText("Appointment Management");
        lblDescription = new javax.swing.JLabel();
        lblDescription.setText("Book, update, cancel and track patient appointments.");
        lbl1 = new javax.swing.JLabel();
        lbl1.setText("Appointment ID");
        field1 = new javax.swing.JTextField();
        lbl2 = new javax.swing.JLabel();
        lbl2.setText("Patient");
        field2 = new javax.swing.JTextField();
        lbl3 = new javax.swing.JLabel();
        lbl3.setText("Doctor");
        field3 = new javax.swing.JTextField();
        lbl4 = new javax.swing.JLabel();
        lbl4.setText("Date (yyyy-MM-dd)");
        field4 = new javax.swing.JTextField();
        lbl5 = new javax.swing.JLabel();
        lbl5.setText("Time (HH:mm)");
        field5 = new javax.swing.JTextField();
        lbl6 = new javax.swing.JLabel();
        lbl6.setText("Duration (minutes)");
        field6 = new javax.swing.JTextField();
        lbl7 = new javax.swing.JLabel();
        lbl7.setText("Status");
        field7 = new javax.swing.JTextField();
        dataTable = new javax.swing.JTable();
        btnOpenModule = new javax.swing.JButton();
        btnOpenModule.setText("Open functional module");
        btnClose = new javax.swing.JButton();
        btnClose.setText("Close");
        getContentPane().setLayout(null);
        lblTitle.setBounds(25, 15, 760, 32);
        getContentPane().add(lblTitle);
        lblDescription.setBounds(27, 52, 790, 25);
        getContentPane().add(lblDescription);
        lbl1.setBounds(28, 95, 145, 25);
        getContentPane().add(lbl1);
        field1.setBounds(175, 95, 230, 25);
        getContentPane().add(field1);
        lbl2.setBounds(28, 131, 145, 25);
        getContentPane().add(lbl2);
        field2.setBounds(175, 131, 230, 25);
        getContentPane().add(field2);
        lbl3.setBounds(28, 167, 145, 25);
        getContentPane().add(lbl3);
        field3.setBounds(175, 167, 230, 25);
        getContentPane().add(field3);
        lbl4.setBounds(28, 203, 145, 25);
        getContentPane().add(lbl4);
        field4.setBounds(175, 203, 230, 25);
        getContentPane().add(field4);
        lbl5.setBounds(28, 239, 145, 25);
        getContentPane().add(lbl5);
        field5.setBounds(175, 239, 230, 25);
        getContentPane().add(field5);
        lbl6.setBounds(28, 275, 145, 25);
        getContentPane().add(lbl6);
        field6.setBounds(175, 275, 230, 25);
        getContentPane().add(field6);
        lbl7.setBounds(28, 311, 145, 25);
        getContentPane().add(lbl7);
        field7.setBounds(175, 311, 230, 25);
        getContentPane().add(field7);
        dataTable.setBounds(430, 95, 385, 300);
        getContentPane().add(dataTable);
        btnOpenModule.setBounds(28, 355, 210, 32);
        getContentPane().add(btnOpenModule);
        btnClose.setBounds(250, 355, 100, 32);
        getContentPane().add(btnClose);
        btnOpenModule.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenModuleActionPerformed(evt);
            }
        });
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });
        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Hospital Management System - Appointment Management");
    }
    // </editor-fold>//GEN-END:initComponents

    private void btnOpenModuleActionPerformed(java.awt.event.ActionEvent evt) {
        if (service.getCurrentUser() == null) {
            JOptionPane.showMessageDialog(this, "Please log in first.");
            return;
        }
        new MainDashboardFrame(service).setVisible(true);
        dispose();
    }

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {
        dispose();
    }
}
