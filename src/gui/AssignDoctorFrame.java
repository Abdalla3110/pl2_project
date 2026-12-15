package gui;

import service.HospitalService;
import javax.swing.*;
import java.awt.*;
import javax.swing.table.DefaultTableModel;

/** NetBeans GUI Builder form. Functional hospital operations remain in MainDashboardFrame. */
public class AssignDoctorFrame extends JFrame {

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lbl1;
    private javax.swing.JTextField field1;
    private javax.swing.JLabel lbl2;
    private javax.swing.JTextField field2;
    private javax.swing.JTable dataTable;
    private javax.swing.JButton btnOpenModule;
    private javax.swing.JButton btnClose;
    // End of variables declaration//GEN-END:variables

    private final HospitalService service;

    public AssignDoctorFrame(HospitalService service) {
        this.service = service;
        initComponents();
        setSize(850, 570);
        setLocationRelativeTo(null);
        dataTable.setModel(new DefaultTableModel(new String[] {"Select", "Details", "Status"}, 0));
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblTitle = new javax.swing.JLabel();
        lblTitle.setText("Assign Doctor");
        lblDescription = new javax.swing.JLabel();
        lblDescription.setText("Choose a doctor and a department to manage doctor assignment.");
        lbl1 = new javax.swing.JLabel();
        lbl1.setText("Doctor");
        field1 = new javax.swing.JTextField();
        lbl2 = new javax.swing.JLabel();
        lbl2.setText("Department");
        field2 = new javax.swing.JTextField();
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
        dataTable.setBounds(430, 95, 385, 300);
        getContentPane().add(dataTable);
        btnOpenModule.setBounds(28, 260, 210, 32);
        getContentPane().add(btnOpenModule);
        btnClose.setBounds(250, 260, 100, 32);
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
        setTitle("Hospital Management System - Assign Doctor");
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
