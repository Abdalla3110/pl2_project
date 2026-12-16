package gui;

import model.User;
import service.HospitalService;
import javax.swing.*;
import java.awt.*;

/** NetBeans GUI Builder login form. */
public class LoginFrame extends JFrame {

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JLabel lblDemo;
    private javax.swing.JButton btnLogin;
    // End of variables declaration//GEN-END:variables

    private final HospitalService service;

    public LoginFrame(HospitalService service) {
        this.service = service;
        initComponents();
        setSize(460, 285);
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(btnLogin);
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        lblTitle = new javax.swing.JLabel();
        lblTitle.setText("Hospital Management System Login");
        lblUsername = new javax.swing.JLabel();
        lblUsername.setText("Username:");
        txtUsername = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        lblPassword.setText("Password:");
        txtPassword = new javax.swing.JPasswordField();
        lblDemo = new javax.swing.JLabel();
        lblDemo.setText("Demo: admin / dr.ali / dr.mona / pat1 / pat2  (password 1234)");
        btnLogin = new javax.swing.JButton();
        btnLogin.setText("Login");
        getContentPane().setLayout(null);
        lblTitle.setBounds(20, 18, 400, 35);
        getContentPane().add(lblTitle);
        lblUsername.setBounds(45, 78, 100, 26);
        getContentPane().add(lblUsername);
        txtUsername.setBounds(145, 78, 235, 26);
        getContentPane().add(txtUsername);
        lblPassword.setBounds(45, 118, 100, 26);
        getContentPane().add(lblPassword);
        txtPassword.setBounds(145, 118, 235, 26);
        getContentPane().add(txtPassword);
        lblDemo.setBounds(20, 158, 410, 22);
        getContentPane().add(lblDemo);
        btnLogin.setBounds(145, 190, 120, 32);
        getContentPane().add(btnLogin);
        btnLogin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoginActionPerformed(evt);
            }
        });
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Hospital Management System - Login");
    }
    // </editor-fold>//GEN-END:initComponents

    private void btnLoginActionPerformed(java.awt.event.ActionEvent evt) {
        User user = service.login(txtUsername.getText(), new String(txtPassword.getPassword()));
        if (user == null) {
            JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        new MainDashboardFrame(service).setVisible(true);
        dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame(new HospitalService()).setVisible(true));
    }
}
