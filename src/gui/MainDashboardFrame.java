package gui;

import model.*;
import service.HospitalService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public class MainDashboardFrame extends JFrame {
    private final HospitalService service;
    private final User currentUser;

    // Admin Tab Components
    private DefaultTableModel usersModel;
    private DefaultTableModel deptModel;
    private JComboBox<Doctor> cmbAssignDoctor;
    private JComboBox<Department> cmbAssignDept;

    // Appointments Tab Components
    private DefaultTableModel apptModel;
    private JComboBox<Patient> cmbApptPatient;
    private JComboBox<Doctor> cmbApptDoctor;
    private JTextField txtApptDateTime;
    private JTextField txtApptDuration;
    private JComboBox<AppointmentStatus> cmbApptStatus;
    private JTextField txtApptNotes;

    // Medical Records Tab Components
    private DefaultTableModel recordModel;
    private JComboBox<Patient> cmbRecPatient;
    private JTextField txtRecDate;
    private JTextField txtRecSymptoms;
    private JTextField txtRecDiagnosis;

    // Reports Tab Components
    private DefaultTableModel reportApptModel;
    private DefaultTableModel reportPatientModel;
    private DefaultTableModel reportDoctorModel;
    private JTextField txtReportDate;
    private JComboBox<String> cmbReportDoctor;
    private JComboBox<String> cmbReportStatus;
    private JTextField txtReportPatientSearch;

    public MainDashboardFrame(HospitalService service) {
        this.service = service;
        this.currentUser = service.getCurrentUser();

        setTitle("Hospital Management System - " + currentUser.getFullName() + " (" + currentUser.getRole() + ")");
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        initUI();
        installDesignFormsMenu();
        refreshAllData();
    }

    private void installDesignFormsMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu menu = new JMenu("Dedicated Design Forms");
        addFormMenuItem(menu, "Profile", () -> new ProfileFrame(service).setVisible(true));
        if (currentUser.canManageUsersAndDepartments()) {
            addFormMenuItem(menu, "User Management", () -> new UserManagementFrame(service).setVisible(true));
            addFormMenuItem(menu, "Departments", () -> new DepartmentFrame(service).setVisible(true));
            addFormMenuItem(menu, "Assign Doctor", () -> new AssignDoctorFrame(service).setVisible(true));
            addFormMenuItem(menu, "Reports Dashboard", () -> new ReportsDashboardFrame(service).setVisible(true));
        }
        if (currentUser.canManageAppointments()) addFormMenuItem(menu, "Appointments", () -> new AppointmentFrame(service).setVisible(true));
        if (currentUser.canViewMedicalRecords()) {
            addFormMenuItem(menu, "Doctor Consultation / Records", () -> new DoctorConsultationFrame(service).setVisible(true));
            addFormMenuItem(menu, "Medical History", () -> new MedicalHistoryFrame(service).setVisible(true));
        }
        bar.add(menu);
        setJMenuBar(bar);
    }

    private void addFormMenuItem(JMenu menu, String title, Runnable action) {
        JMenuItem item = new JMenuItem(title);
        item.addActionListener(e -> action.run());
        menu.add(item);
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top Bar: Current User Info & Logout
        JPanel topBar = new JPanel(new BorderLayout());
        JLabel infoLabel = new JLabel("Logged in as: " + currentUser.getFullName()
                + " | Role: " + currentUser.getRoleDescription()
                + " | ID: " + currentUser.getId());
        infoLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        topBar.add(infoLabel, BorderLayout.WEST);

        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            service.logout();
            new LoginFrame(service).setVisible(true);
            dispose();
        });
        topBar.add(btnLogout, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        // Role-Based Tabs (Authorization)
        JTabbedPane tabs = new JTabbedPane();

        if (currentUser.canManageUsersAndDepartments()) {
            tabs.addTab("Administration (Users & Departments)", buildAdminPanel());
        }
        tabs.addTab("Appointments", buildAppointmentsPanel());
        if (currentUser.canViewMedicalRecords()) {
            tabs.addTab("Medical Records", buildMedicalRecordsPanel());
        }
        if (currentUser.canViewReports()) {
            tabs.addTab("Reports", buildReportsPanel());
        }
        tabs.addTab("My Profile", buildProfilePanel());

        root.add(tabs, BorderLayout.CENTER);
        add(root);
    }

    // 1) Administrative Module
    private JPanel buildAdminPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 8, 8));

        // Top: User Management
        JPanel userBox = new JPanel(new BorderLayout(5, 5));
        userBox.setBorder(BorderFactory.createTitledBorder("User Management (Add / Update / Delete / Search)"));

        usersModel = new DefaultTableModel(
                new Object[]{"ID", "Username", "Full Name", "Role", "Phone", "Email", "Additional Info"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable usersTable = new JTable(usersModel);
        userBox.add(new JScrollPane(usersTable), BorderLayout.CENTER);

        JPanel userActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtSearchUser = new JTextField(14);
        JButton btnSearchUser = new JButton("Search");
        JButton btnAddUser = new JButton("Add User");
        JButton btnEditUser = new JButton("Edit Selected");
        JButton btnDeleteUser = new JButton("Delete Selected");

        btnSearchUser.addActionListener(e -> refreshUsersTable(txtSearchUser.getText()));
        btnAddUser.addActionListener(e -> showAddUserDialog());
        btnEditUser.addActionListener(e -> {
            int row = usersTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a user first.");
                return;
            }
            String id = usersModel.getValueAt(row, 0).toString();
            showEditUserDialog(id);
        });
        btnDeleteUser.addActionListener(e -> {
            int row = usersTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a user to delete.");
                return;
            }
            String id = usersModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.deleteUser(id);
                refreshAllData();
                showInfo("User deleted successfully.");
            });
        });

        userActions.add(new JLabel("Search:"));
        userActions.add(txtSearchUser);
        userActions.add(btnSearchUser);
        userActions.add(btnAddUser);
        userActions.add(btnEditUser);
        userActions.add(btnDeleteUser);
        userBox.add(userActions, BorderLayout.SOUTH);

        // Bottom: Department Management & Doctor Assignment
        JPanel deptBox = new JPanel(new BorderLayout(5, 5));
        deptBox.setBorder(BorderFactory.createTitledBorder("Department Management & Doctor Assignment"));

        deptModel = new DefaultTableModel(new Object[]{"Dept ID", "Department Name", "Description"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable deptTable = new JTable(deptModel);
        deptBox.add(new JScrollPane(deptTable), BorderLayout.CENTER);

        JPanel deptControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtDeptId = new JTextField(7);
        JTextField txtDeptName = new JTextField(12);
        JTextField txtDeptDesc = new JTextField(14);
        JTextField txtDeptSearch = new JTextField(10);
        JButton btnSearchDept = new JButton("Search Dept");
        JButton btnAddDept = new JButton("Add Dept");
        JButton btnUpdateDept = new JButton("Update Dept");
        JButton btnDeleteDept = new JButton("Delete Dept");

        btnSearchDept.addActionListener(e -> refreshDepartments(txtDeptSearch.getText()));

        btnAddDept.addActionListener(e -> runSafe(() -> {
            service.addDepartment(new Department(txtDeptId.getText().trim(), txtDeptName.getText().trim(), txtDeptDesc.getText().trim()));
            txtDeptId.setText("");
            txtDeptName.setText("");
            txtDeptDesc.setText("");
            refreshAllData();
            showInfo("Department added.");
        }));

        btnUpdateDept.addActionListener(e -> {
            int row = deptTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a department to update.");
                return;
            }
            String id = deptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.updateDepartment(id, txtDeptName.getText().trim(), txtDeptDesc.getText().trim());
                refreshAllData();
                showInfo("Department updated.");
            });
        });

        btnDeleteDept.addActionListener(e -> {
            int row = deptTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a department to delete.");
                return;
            }
            String id = deptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.deleteDepartment(id);
                refreshAllData();
                showInfo("Department deleted.");
            });
        });

        deptControls.add(new JLabel("ID:"));
        deptControls.add(txtDeptId);
        deptControls.add(new JLabel("Name:"));
        deptControls.add(txtDeptName);
        deptControls.add(new JLabel("Desc:"));
        deptControls.add(txtDeptDesc);
        deptControls.add(btnAddDept);
        deptControls.add(btnUpdateDept);
        deptControls.add(btnDeleteDept);
        deptControls.add(new JLabel("Filter:"));
        deptControls.add(txtDeptSearch);
        deptControls.add(btnSearchDept);

        JPanel assignPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cmbAssignDoctor = new JComboBox<>();
        cmbAssignDept = new JComboBox<>();
        JButton btnAssign = new JButton("Assign Doctor to Department");
        btnAssign.addActionListener(e -> runSafe(() -> {
            Doctor d = (Doctor) cmbAssignDoctor.getSelectedItem();
            Department dep = (Department) cmbAssignDept.getSelectedItem();
            if (d != null && dep != null) {
                service.assignDoctorToDepartment(d.getId(), dep.getId());
                refreshAllData();
                showInfo("Doctor assigned to department successfully.");
            }
        }));
        assignPanel.add(new JLabel("Doctor:"));
        assignPanel.add(cmbAssignDoctor);
        assignPanel.add(new JLabel("Department:"));
        assignPanel.add(cmbAssignDept);
        assignPanel.add(btnAssign);

        JPanel deptSouth = new JPanel(new GridLayout(2, 1));
        deptSouth.add(deptControls);
        deptSouth.add(assignPanel);
        deptBox.add(deptSouth, BorderLayout.SOUTH);

        panel.add(userBox);
        panel.add(deptBox);
        return panel;
    }

    // 2) Appointment Management Module
    private JPanel buildAppointmentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        apptModel = new DefaultTableModel(
                new Object[]{"Appt ID", "Patient", "Doctor", "Start Time", "Duration (min)", "Status", "Notes"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable apptTable = new JTable(apptModel);
        panel.add(new JScrollPane(apptTable), BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(2, 6, 6, 6));
        form.setBorder(BorderFactory.createTitledBorder("Book / Update / Cancel Appointment"));

        cmbApptPatient = new JComboBox<>();
        cmbApptDoctor = new JComboBox<>();
        txtApptDateTime = new JTextField(LocalDate.now().plusDays(1).atTime(11, 0).format(Appointment.FORMATTER));
        txtApptDuration = new JTextField("30");
        cmbApptStatus = currentUser.getRole() == Role.PATIENT
                ? new JComboBox<>(new AppointmentStatus[]{AppointmentStatus.SCHEDULED, AppointmentStatus.CANCELED})
                : new JComboBox<>(AppointmentStatus.values());
        txtApptNotes = new JTextField();

        form.add(new JLabel("Patient:"));
        form.add(cmbApptPatient);
        form.add(new JLabel("Doctor:"));
        form.add(cmbApptDoctor);
        form.add(new JLabel("Date & Time (yyyy-MM-dd HH:mm):"));
        form.add(txtApptDateTime);
        form.add(new JLabel("Duration (minutes):"));
        form.add(txtApptDuration);
        form.add(new JLabel("Status:"));
        form.add(cmbApptStatus);
        form.add(new JLabel("Notes:"));
        form.add(txtApptNotes);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBook = new JButton("Book New Appointment");
        JButton btnUpdate = new JButton("Update Selected");
        JButton btnCancel = new JButton("Cancel Selected");

        btnBook.addActionListener(e -> runSafe(() -> {
            Patient p = (Patient) cmbApptPatient.getSelectedItem();
            Doctor d = (Doctor) cmbApptDoctor.getSelectedItem();
            LocalDateTime dt = LocalDateTime.parse(txtApptDateTime.getText().trim(), Appointment.FORMATTER);
            int dur = Integer.parseInt(txtApptDuration.getText().trim());
            service.bookAppointment(p.getId(), d.getId(), dt, dur, txtApptNotes.getText().trim());
            refreshAllData();
            showInfo("Appointment booked successfully.");
        }));

        btnUpdate.addActionListener(e -> {
            int row = apptTable.getSelectedRow();
            if (row < 0) {
                showError("Please select an appointment to update.");
                return;
            }
            String apptId = apptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                Doctor d = (Doctor) cmbApptDoctor.getSelectedItem();
                LocalDateTime dt = LocalDateTime.parse(txtApptDateTime.getText().trim(), Appointment.FORMATTER);
                int dur = Integer.parseInt(txtApptDuration.getText().trim());
                AppointmentStatus st = (AppointmentStatus) cmbApptStatus.getSelectedItem();
                service.updateAppointment(apptId, d.getId(), dt, dur, st, txtApptNotes.getText().trim());
                refreshAllData();
                showInfo("Appointment updated successfully.");
            });
        });

        btnCancel.addActionListener(e -> {
            int row = apptTable.getSelectedRow();
            if (row < 0) {
                showError("Please select an appointment to cancel.");
                return;
            }
            String apptId = apptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.cancelAppointment(apptId);
                refreshAllData();
                showInfo("Appointment canceled.");
            });
        });

        if (currentUser.getRole() == Role.PATIENT) {
            cmbApptPatient.setEnabled(false);
            cmbApptDoctor.setEnabled(false); // Patients can reschedule, but cannot reassign an existing appointment to another doctor.
        }

        buttons.add(btnBook);
        buttons.add(btnUpdate);
        buttons.add(btnCancel);

        JPanel south = new JPanel(new BorderLayout());
        south.add(form, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        return panel;
    }

    // 3) Medical Record Module
    private JPanel buildMedicalRecordsPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        recordModel = new DefaultTableModel(
                new Object[]{"Record ID", "Patient", "Doctor", "Visit Date", "Symptoms", "Diagnosis"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable recTable = new JTable(recordModel);
        panel.add(new JScrollPane(recTable), BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(2, 4, 6, 6));
        form.setBorder(BorderFactory.createTitledBorder("Create / Update Medical Record (Doctors Only)"));

        cmbRecPatient = new JComboBox<>();
        txtRecDate = new JTextField(LocalDate.now().toString());
        txtRecSymptoms = new JTextField();
        txtRecDiagnosis = new JTextField();

        form.add(new JLabel("Patient:"));
        form.add(cmbRecPatient);
        form.add(new JLabel("Visit Date (yyyy-MM-dd):"));
        form.add(txtRecDate);
        form.add(new JLabel("Symptoms:"));
        form.add(txtRecSymptoms);
        form.add(new JLabel("Diagnosis:"));
        form.add(txtRecDiagnosis);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnCreate = new JButton("Create Medical Record");
        JButton btnUpdate = new JButton("Update Selected Record");

        btnCreate.addActionListener(e -> runSafe(() -> {
            Patient p = (Patient) cmbRecPatient.getSelectedItem();
            LocalDate date = LocalDate.parse(txtRecDate.getText().trim());
            service.createMedicalRecord(p.getId(), date, txtRecSymptoms.getText(), txtRecDiagnosis.getText());
            refreshAllData();
            showInfo("Medical record created.");
        }));

        btnUpdate.addActionListener(e -> {
            int row = recTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a medical record to update.");
                return;
            }
            String recId = recordModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                LocalDate date = LocalDate.parse(txtRecDate.getText().trim());
                service.updateMedicalRecord(recId, date, txtRecSymptoms.getText(), txtRecDiagnosis.getText());
                refreshAllData();
                showInfo("Medical record updated.");
            });
        });

        if (!currentUser.canCreateOrEditMedicalRecords()) {
            btnCreate.setEnabled(false);
            btnUpdate.setEnabled(false);
        }

        btns.add(btnCreate);
        btns.add(btnUpdate);

        JPanel south = new JPanel(new BorderLayout());
        south.add(form, BorderLayout.CENTER);
        south.add(btns, BorderLayout.SOUTH);
        panel.add(south, BorderLayout.SOUTH);

        return panel;
    }

    // 4) Reporting Module
    private JPanel buildReportsPanel() {
        JPanel panel = new JPanel(new GridLayout(3, 1, 6, 6));

        // Appointment Reports
        JPanel apptRepPanel = new JPanel(new BorderLayout(4, 4));
        apptRepPanel.setBorder(BorderFactory.createTitledBorder("Appointment Reports (Filter by Date / Doctor / Status)"));
        reportApptModel = new DefaultTableModel(
                new Object[]{"Appt ID", "Patient", "Doctor", "Start Time", "Status"}, 0
        );
        apptRepPanel.add(new JScrollPane(new JTable(reportApptModel)), BorderLayout.CENTER);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        txtReportDate = new JTextField(10);
        cmbReportDoctor = new JComboBox<>();
        cmbReportStatus = new JComboBox<>(new String[]{"ALL", "SCHEDULED", "COMPLETED", "CANCELED"});
        JButton btnGenApptReport = new JButton("Generate Report");
        btnGenApptReport.addActionListener(e -> runSafe(() -> {
            LocalDate d = txtReportDate.getText().trim().isEmpty() ? null : LocalDate.parse(txtReportDate.getText().trim());
            String docItem = (String) cmbReportDoctor.getSelectedItem();
            String docId = (docItem == null || docItem.equals("ALL")) ? null : docItem.split(" - ")[0];
            String stStr = (String) cmbReportStatus.getSelectedItem();
            AppointmentStatus st = (stStr == null || stStr.equals("ALL")) ? null : AppointmentStatus.valueOf(stStr);

            reportApptModel.setRowCount(0);
            for (Appointment a : service.generateAppointmentReport(d, docId, st)) {
                reportApptModel.addRow(new Object[]{
                        a.getId(),
                        service.getUserNameById(a.getPatientId()),
                        service.getUserNameById(a.getDoctorId()),
                        a.getStartTime().format(Appointment.FORMATTER),
                        a.getStatus()
                });
            }
        }));
        filterBar.add(new JLabel("Date (yyyy-MM-dd, optional):"));
        filterBar.add(txtReportDate);
        filterBar.add(new JLabel("Doctor:"));
        filterBar.add(cmbReportDoctor);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(cmbReportStatus);
        filterBar.add(btnGenApptReport);
        apptRepPanel.add(filterBar, BorderLayout.SOUTH);

        // Patient Reports
        JPanel patRepPanel = new JPanel(new BorderLayout(4, 4));
        patRepPanel.setBorder(BorderFactory.createTitledBorder("Patient Reports (View & Search)"));
        reportPatientModel = new DefaultTableModel(new Object[]{"Patient ID", "Full Name", "Phone", "Age", "Blood Type"}, 0);
        patRepPanel.add(new JScrollPane(new JTable(reportPatientModel)), BorderLayout.CENTER);

        JPanel patFilter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        txtReportPatientSearch = new JTextField(16);
        JButton btnPatSearch = new JButton("Search Patients");
        btnPatSearch.addActionListener(e -> refreshPatientReport());
        patFilter.add(new JLabel("Search:"));
        patFilter.add(txtReportPatientSearch);
        patFilter.add(btnPatSearch);
        patRepPanel.add(patFilter, BorderLayout.SOUTH);

        // Doctor Reports
        JPanel docRepPanel = new JPanel(new BorderLayout(4, 4));
        docRepPanel.setBorder(BorderFactory.createTitledBorder("Doctor Reports (Appointments Assigned per Doctor)"));
        reportDoctorModel = new DefaultTableModel(new Object[]{"Doctor ID", "Doctor Name", "Assigned Appointments"}, 0);
        docRepPanel.add(new JScrollPane(new JTable(reportDoctorModel)), BorderLayout.CENTER);

        panel.add(apptRepPanel);
        panel.add(patRepPanel);
        panel.add(docRepPanel);
        return panel;
    }

    // 5) User Module (Own Profile)
    private JPanel buildProfilePanel() {
        JPanel panel = new JPanel(new GridLayout(6, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        JTextField txtId = new JTextField(currentUser.getId());
        txtId.setEditable(false); // ID cannot be updated
        JTextField txtName = new JTextField(currentUser.getFullName());
        JTextField txtPhone = new JTextField(currentUser.getPhone());
        JTextField txtEmail = new JTextField(currentUser.getEmail());
        JPasswordField txtNewPass = new JPasswordField();
        JButton btnSave = new JButton("Save Profile Changes");

        btnSave.addActionListener(e -> runSafe(() -> {
            service.updateOwnProfile(txtName.getText(), txtPhone.getText(), txtEmail.getText(), new String(txtNewPass.getPassword()));
            txtNewPass.setText("");
            showInfo("Your profile has been updated successfully.");
        }));

        panel.add(new JLabel("User ID (Read-Only):"));
        panel.add(txtId);
        panel.add(new JLabel("Full Name:"));
        panel.add(txtName);
        panel.add(new JLabel("Phone Number:"));
        panel.add(txtPhone);
        panel.add(new JLabel("Email:"));
        panel.add(txtEmail);
        panel.add(new JLabel("New Password (leave blank to keep current):"));
        panel.add(txtNewPass);
        panel.add(new JLabel(""));
        panel.add(btnSave);

        return panel;
    }

    // Dialogs for Adding & Editing Users
    private void showAddUserDialog() {
        JDialog dialog = new JDialog(this, "Add New User", true);
        dialog.setSize(440, 390);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridLayout(9, 2, 6, 6));

        JTextField txtId = new JTextField("USR-" + (service.getAllUsers().size() + 1));
        JComboBox<Role> cmbRole = new JComboBox<>(Role.values());
        JTextField txtUser = new JTextField();
        JTextField txtPass = new JTextField("1234");
        JTextField txtName = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtEmail = new JTextField();
        JTextField txtExtra = new JTextField();
        JButton btnSave = new JButton("Save");

        dialog.add(new JLabel("ID:")); dialog.add(txtId);
        dialog.add(new JLabel("Role:")); dialog.add(cmbRole);
        dialog.add(new JLabel("Username:")); dialog.add(txtUser);
        dialog.add(new JLabel("Password:")); dialog.add(txtPass);
        dialog.add(new JLabel("Full Name:")); dialog.add(txtName);
        dialog.add(new JLabel("Phone:")); dialog.add(txtPhone);
        dialog.add(new JLabel("Email:")); dialog.add(txtEmail);
        dialog.add(new JLabel("Specialty / Age / Job Title:")); dialog.add(txtExtra);
        dialog.add(new JLabel("")); dialog.add(btnSave);

        btnSave.addActionListener(e -> runSafe(() -> {
            String id = txtId.getText().trim();
            Role r = (Role) cmbRole.getSelectedItem();
            String u = txtUser.getText().trim();
            String p = txtPass.getText().trim();
            String n = txtName.getText().trim();
            String ph = txtPhone.getText().trim();
            String ex = txtExtra.getText().trim();

            if (id.isEmpty() || u.isEmpty() || p.isEmpty() || n.isEmpty()) {
                throw new IllegalArgumentException("Please fill in all required fields.");
            }

            User created;
            switch (r) {
                case ADMIN:
                    created = new Admin(id, u, p, n, ph, txtEmail.getText().trim());
                    break;
                case DOCTOR:
                    created = new Doctor(id, u, p, n, ph, txtEmail.getText().trim(), "", ex.isEmpty() ? "General" : ex);
                    break;
                case PATIENT:
                    int age = ex.isEmpty() ? 25 : Integer.parseInt(ex);
                    created = new Patient(id, u, p, n, ph, txtEmail.getText().trim(), age, "O+");
                    break;
                default:
                    created = new Employee(id, u, p, n, ph, txtEmail.getText().trim(), ex.isEmpty() ? "Staff" : ex);
                    break;
            }
            service.addUser(created);
            refreshAllData();
            dialog.dispose();
            showInfo("User added successfully.");
        }));

        dialog.setVisible(true);
    }

    private void showEditUserDialog(String id) {
        User target = service.findUserById(id).orElse(null);
        if (target == null) return;

        JDialog dialog = new JDialog(this, "Edit User (" + id + ")", true);
        dialog.setSize(440, 340);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridLayout(7, 2, 6, 6));

        JTextField txtUser = new JTextField(target.getUsername());
        JTextField txtPass = new JTextField("");
        JTextField txtName = new JTextField(target.getFullName());
        JTextField txtPhone = new JTextField(target.getPhone());
        JTextField txtEmail = new JTextField(target.getEmail());
        JTextField txtExtra = new JTextField("");
        JButton btnSave = new JButton("Update");

        if (target instanceof Doctor) txtExtra.setText(((Doctor) target).getSpecialization());
        else if (target instanceof Patient) txtExtra.setText(String.valueOf(((Patient) target).getAge()));
        else if (target instanceof Employee) txtExtra.setText(((Employee) target).getJobTitle());

        dialog.add(new JLabel("Username:")); dialog.add(txtUser);
        dialog.add(new JLabel("New Password (optional):")); dialog.add(txtPass);
        dialog.add(new JLabel("Full Name:")); dialog.add(txtName);
        dialog.add(new JLabel("Phone:")); dialog.add(txtPhone);
        dialog.add(new JLabel("Email:")); dialog.add(txtEmail);
        dialog.add(new JLabel("Specialty / Age / Job Title:")); dialog.add(txtExtra);
        dialog.add(new JLabel("")); dialog.add(btnSave);

        btnSave.addActionListener(e -> runSafe(() -> {
            String extra1 = (target instanceof Patient || target instanceof Employee) ? txtExtra.getText() : null;
            String extra2 = target instanceof Doctor ? txtExtra.getText() : (target instanceof Patient ? "" : null);
            service.updateUser(id, txtUser.getText(), txtPass.getText(), txtName.getText(),
                    txtPhone.getText(), txtEmail.getText(), extra1, extra2);
            refreshAllData();
            dialog.dispose();
            showInfo("User updated successfully.");
        }));

        dialog.setVisible(true);
    }

    private void refreshAllData() {
        if (usersModel != null) refreshUsersTable("");
        if (deptModel != null) refreshDepartments("");
        if (apptModel != null) refreshAppointments();
        if (recordModel != null) refreshMedicalRecords();
        if (currentUser.canViewReports()) {
            refreshDoctorReport();
            refreshPatientReport();
            refreshReportCombos();
        }
        refreshCombos();
    }

    private void refreshUsersTable(String query) {
        usersModel.setRowCount(0);
        for (User u : service.searchUsers(query, null)) {
            String extra = "";
            if (u instanceof Doctor) {
                Doctor d = (Doctor) u;
                extra = "Dept: " + (d.getDepartmentId().isEmpty() ? "Unassigned" : d.getDepartmentId()) + " | " + d.getSpecialization();
            } else if (u instanceof Patient) {
                Patient p = (Patient) u;
                extra = "Age: " + p.getAge() + " | Blood: " + p.getBloodType();
            } else if (u instanceof Employee) {
                extra = ((Employee) u).getJobTitle();
            }
            usersModel.addRow(new Object[]{u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.getPhone(), u.getEmail(), extra});
        }
    }

    private void refreshDepartments(String query) {
        deptModel.setRowCount(0);
        for (Department d : service.searchDepartments(query)) {
            deptModel.addRow(new Object[]{d.getId(), d.getName(), d.getDescription()});
        }
    }

    private void refreshAppointments() {
        apptModel.setRowCount(0);
        for (Appointment a : service.getVisibleAppointments()) {
            apptModel.addRow(new Object[]{
                    a.getId(),
                    service.getUserNameById(a.getPatientId()),
                    service.getUserNameById(a.getDoctorId()),
                    a.getStartTime().format(Appointment.FORMATTER),
                    a.getDurationMinutes(),
                    a.getStatus(),
                    a.getNotes()
            });
        }
    }

    private void refreshMedicalRecords() {
        recordModel.setRowCount(0);
        for (MedicalRecord r : service.getVisibleMedicalRecords()) {
            recordModel.addRow(new Object[]{
                    r.getRecordId(),
                    service.getUserNameById(r.getPatientId()),
                    service.getUserNameById(r.getDoctorId()),
                    r.getVisitDate().toString(),
                    r.getSymptoms(),
                    r.getDiagnosis()
            });
        }
    }

    private void refreshPatientReport() {
        if (reportPatientModel == null) return;
        reportPatientModel.setRowCount(0);
        String q = txtReportPatientSearch == null ? "" : txtReportPatientSearch.getText();
        for (Patient p : service.searchPatientReports(q)) {
            reportPatientModel.addRow(new Object[]{p.getId(), p.getFullName(), p.getPhone(), p.getAge(), p.getBloodType()});
        }
    }

    private void refreshDoctorReport() {
        if (reportDoctorModel == null) return;
        reportDoctorModel.setRowCount(0);
        for (Map.Entry<Doctor, Long> entry : service.generateDoctorAppointmentCounts().entrySet()) {
            reportDoctorModel.addRow(new Object[]{entry.getKey().getId(), entry.getKey().getFullName(), entry.getValue()});
        }
    }

    private void refreshReportCombos() {
        if (cmbReportDoctor == null) return;
        cmbReportDoctor.removeAllItems();
        cmbReportDoctor.addItem("ALL");
        for (Doctor d : service.getDoctors()) {
            cmbReportDoctor.addItem(d.getId() + " - " + d.getFullName());
        }
    }

    private void refreshCombos() {
        if (cmbAssignDoctor != null) {
            cmbAssignDoctor.removeAllItems();
            for (Doctor d : service.getDoctors()) cmbAssignDoctor.addItem(d);
        }
        if (cmbAssignDept != null) {
            cmbAssignDept.removeAllItems();
            for (Department dep : service.getAllDepartments()) cmbAssignDept.addItem(dep);
        }
        if (cmbApptPatient != null) {
            cmbApptPatient.removeAllItems();
            if (currentUser.getRole() == Role.PATIENT) {
                for (Patient p : service.getPatients()) {
                    if (p.getId().equals(currentUser.getId())) cmbApptPatient.addItem(p);
                }
            } else {
                for (Patient p : service.getPatients()) cmbApptPatient.addItem(p);
            }
        }
        if (cmbApptDoctor != null) {
            cmbApptDoctor.removeAllItems();
            for (Doctor d : service.getDoctors()) cmbApptDoctor.addItem(d);
        }
        if (cmbRecPatient != null) {
            cmbRecPatient.removeAllItems();
            for (Patient p : service.getPatients()) cmbRecPatient.addItem(p);
        }
    }

    private void runSafe(Runnable action) {
        try {
            action.run();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Notice", JOptionPane.WARNING_MESSAGE);
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }
}
