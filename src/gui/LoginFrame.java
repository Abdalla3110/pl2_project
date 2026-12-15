package gui;

import model.User;
import service.HospitalService;
import javax.swing.*;
import java.awt.*;

/** NetBeans GUI Builder login form. */
public class LoginFrame extends JFrame {
    private final HospitalService service;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;

    public LoginFrame(HospitalService service) {
        this.service = service;
        initComponents();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setTitle("Hospital Management System - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setLayout(null);
        JLabel lblTitle = new JLabel("Hospital Management System Login", SwingConstants.CENTER);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTitle.setBounds(20, 18, 400, 35);
        getContentPane().add(lblTitle);
        JLabel lblUsername = new JLabel("Username:");
        lblUsername.setBounds(45, 78, 100, 26);
        getContentPane().add(lblUsername);
        txtUsername = new JTextField();
        txtUsername.setBounds(145, 78, 235, 26);
        getContentPane().add(txtUsername);
        JLabel lblPassword = new JLabel("Password:");
        lblPassword.setBounds(45, 118, 100, 26);
        getContentPane().add(lblPassword);
        txtPassword = new JPasswordField();
        txtPassword.setBounds(145, 118, 235, 26);
        getContentPane().add(txtPassword);
        JLabel lblDemo = new JLabel("Demo: admin / emp / dr.ali / dr.mona / pat1 / pat2 (password 1234)");
        lblDemo.setFont(new Font("SansSerif", Font.PLAIN, 10));
        lblDemo.setBounds(20, 158, 410, 22);
        getContentPane().add(lblDemo);
        btnLogin = new JButton("Login");
        btnLogin.setBounds(145, 190, 120, 32);
        btnLogin.addActionListener(e -> handleLogin());
        getContentPane().add(btnLogin);
        getRootPane().setDefaultButton(btnLogin);
        setSize(460, 285);
    }

    private void handleLogin() {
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
