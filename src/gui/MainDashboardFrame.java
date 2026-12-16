package gui;

import model.*;
import service.HospitalService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public class MainDashboardFrame extends JFrame {
    private final HospitalService service;
    private User currentUser;
    private JLabel infoLabel;

    // Admin Tab Components
    private DefaultTableModel usersModel;
    private DefaultTableModel deptModel;
    private JComboBox<Doctor> cmbAssignDoctor;
    private JComboBox<Department> cmbAssignDept;

    // Appointments Tab Components
    private JTable apptTable;
    private DefaultTableModel apptModel;
    private JComboBox<String> cmbAdminApptDoctor;
    private DefaultTableModel doctorReportModel;
    private JComboBox<Patient> cmbApptPatient;
    private JComboBox<Doctor> cmbApptDoctor;
    private JComboBox<SlotOption> cmbApptTime;
    private DateField dtApptDate;
    private JLabel lblApptSlot;
    private JLabel lblApptSlotMsg;
    private JComboBox<AppointmentStatus> cmbApptStatus;
    private JTextField txtApptNotes;
    private JButton btnApptBook;
    private JButton btnApptCancel;
    private JLabel lblApptCancelHint;
    private Appointment selectedAppt = null;
    private Appointment doctorSelectedAppt = null;
    private JButton btnMarkCompleted;
    private JButton btnMarkNoShow;
    private JLabel lblDoctorCloseHint;
    private String editingApptId = null;

    // Doctor Availability Tab Components
    private JTable availTable;
    private DefaultTableModel availModel;

    // Medical Records Tab Components
    private DefaultTableModel recordModel;
    private JComboBox<Patient> cmbRecPatient;
    private DateField dtRecDate;
    private JTextField txtRecSymptoms;
    private JTextField txtRecDiagnosis;

    // Reports Tab Components
    private DefaultTableModel reportApptModel;
    private DefaultTableModel reportPatientModel;
    private DefaultTableModel reportDoctorModel;
    private DateField dtReportFrom;
    private DateField dtReportTo;
    private JComboBox<String> cmbReportDoctor;
    private JComboBox<String> cmbReportStatus;
    private JTextField txtReportPatientSearch;

    public MainDashboardFrame(HospitalService service) {
        this.service = service;
        service.reloadFromDisk();
        this.currentUser = service.getCurrentUser();

        setTitle("Hospital Management System - " + currentUser.getFullName() + " (" + currentUser.getRole() + ")");
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        initUI();
        refreshAllData();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top Bar: Current User Info & Logout
        JPanel topBar = new JPanel(new BorderLayout());
        infoLabel = new JLabel("Logged in as: " + currentUser.getFullName()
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
        if (currentUser.isDoctor()) {
            tabs.addTab("My Availability", buildAvailabilityPanel());
        }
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
        JScrollPane usersScroll = new JScrollPane(usersTable);
        clearSelectionOnEmptyClick(usersScroll);
        userBox.add(usersScroll, BorderLayout.CENTER);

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
        JScrollPane deptScroll = new JScrollPane(deptTable);
        clearSelectionOnEmptyClick(deptScroll);
        deptBox.add(deptScroll, BorderLayout.CENTER);

        JPanel deptControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField txtDeptId = new JTextField(7);
        txtDeptId.setEditable(false);
        JTextField txtDeptName = new JTextField(12);
        JTextField txtDeptDesc = new JTextField(14);
        JTextField txtDeptSearch = new JTextField(10);
        JButton btnSearchDept = new JButton("Search Dept");
        JButton btnNewDept = new JButton("New");
        JButton btnAddDept = new JButton("Add Dept");
        JButton btnUpdateDept = new JButton("Update Dept");
        JButton btnDeleteDept = new JButton("Delete Dept");

        btnSearchDept.addActionListener(e -> refreshDepartments(txtDeptSearch.getText()));

        deptTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = deptTable.getSelectedRow();
            if (row < 0) {
                txtDeptId.setText("");
                txtDeptName.setText("");
                txtDeptDesc.setText("");
                return;
            }
            txtDeptId.setText(deptModel.getValueAt(row, 0).toString());
            txtDeptName.setText(deptModel.getValueAt(row, 1).toString());
            txtDeptDesc.setText(deptModel.getValueAt(row, 2).toString());
        });

        btnNewDept.addActionListener(e -> {
            txtDeptId.setText(nextDepartmentId());
            txtDeptName.setText("");
            txtDeptDesc.setText("");
            deptTable.clearSelection();
        });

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
        deptControls.add(btnNewDept);

        JPanel assignPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cmbAssignDoctor = new JComboBox<>();
        applyDoctorRenderer(cmbAssignDoctor);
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
                new Object[]{"Appt ID", "Patient", "Doctor", "Start Time", "Ends", "Status", "Notes"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        apptTable = new JTable(apptModel);
        apptTable.setRowHeight(Math.max(18, apptTable.getRowHeight()));
        JScrollPane apptScroll = new JScrollPane(apptTable);
        apptScroll.setMinimumSize(new Dimension(200, apptTable.getRowHeight() * 6 + 30));
        clearSelectionOnEmptyClick(apptScroll);
        panel.add(apptScroll, BorderLayout.CENTER);

        if (currentUser.isPatient()) {
            JPanel south = new JPanel(new BorderLayout());
            south.add(buildPatientAppointmentForm(apptTable), BorderLayout.CENTER);
            panel.add(south, BorderLayout.SOUTH);
        } else if (currentUser.isDoctor()) {
            JPanel south = new JPanel(new BorderLayout());
            south.add(buildDoctorClosePanel(apptTable), BorderLayout.NORTH);
            south.add(buildDoctorReportPanel(apptTable), BorderLayout.CENTER);
            panel.add(south, BorderLayout.SOUTH);
        } else {
            panel.add(buildAdminAppointmentFilter(), BorderLayout.SOUTH);
        }
        return panel;
    }

    private static final class SlotOption {
        final AvailabilitySlot slot;
        SlotOption(AvailabilitySlot slot) { this.slot = slot; }
        @Override public String toString() {
            return slot.getTime() + " - " + slot.getTime().plusMinutes(slot.getDurationMinutes());
        }
    }

    // Patient booking flow: date -> published blocks -> doctors free at that slot
    private JPanel buildPatientAppointmentForm(JTable table) {
        JPanel wrapper = new JPanel(new BorderLayout(4, 4));

        JPanel form = new JPanel(new GridLayout(3, 4, 6, 6));
        form.setBorder(BorderFactory.createTitledBorder("Book / Update / Cancel / Delete Appointment"));

        cmbApptPatient = new JComboBox<>();
        cmbApptPatient.setEnabled(false);
        cmbApptDoctor = new JComboBox<>();
        cmbApptDoctor.setName("apptDoctorCombo");
        applyDoctorRenderer(cmbApptDoctor);
        dtApptDate = new DateField(LocalDate.now());
        cmbApptTime = new JComboBox<>();
        cmbApptTime.setName("apptTimeCombo");
        lblApptSlot = new JLabel("-");
        cmbApptStatus = new JComboBox<>(new AppointmentStatus[]{AppointmentStatus.SCHEDULED, AppointmentStatus.CANCELED});
        cmbApptStatus.setName("apptStatusCombo");
        txtApptNotes = new JTextField();
        lblApptSlotMsg = new JLabel(" ");
        lblApptCancelHint = new JLabel(" ");

        form.add(new JLabel("Patient:"));
        form.add(cmbApptPatient);
        form.add(new JLabel("Doctor:"));
        form.add(cmbApptDoctor);
        form.add(new JLabel("Date:"));
        form.add(dtApptDate);
        form.add(new JLabel("Time:"));
        form.add(cmbApptTime);
        form.add(new JLabel("Slot:"));
        form.add(lblApptSlot);
        form.add(new JLabel("Status:"));
        form.add(cmbApptStatus);
        form.add(new JLabel("Notes:"));
        form.add(txtApptNotes);
        form.add(new JLabel(" "));
        form.add(lblApptSlotMsg);
        form.add(new JLabel(" "));
        form.add(lblApptCancelHint);

        dtApptDate.onChange(this::refreshApptDateCombos);
        cmbApptTime.addActionListener(e -> refreshApptDoctorCombo());
        cmbApptDoctor.addActionListener(e -> updateApptSlotLabel());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            if (row < 0) {
                editingApptId = null;
                selectedAppt = null;
                updateCancelButtonState();
                refreshApptDateCombos();
                return;
            }
            String id = apptModel.getValueAt(row, 0).toString();
            selectedAppt = service.getVisibleAppointments().stream()
                    .filter(a -> a.getId().equals(id)).findFirst().orElse(null);
            updateCancelButtonState();
            loadAppointmentIntoForm(id);
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btnApptBook = new JButton("Book New Appointment");
        JButton btnUpdate = new JButton("Update Selected");
        btnApptCancel = new JButton("Cancel Selected");
        JButton btnDelete = new JButton("Delete Selected");
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> refreshFromDisk());

        btnApptBook.addActionListener(e -> {
            if (!currentUser.isPatient()) { showError("Only a patient can book an appointment."); return; }
            runSafe(() -> {
                Doctor d = (Doctor) cmbApptDoctor.getSelectedItem();
                SlotOption opt = (SlotOption) cmbApptTime.getSelectedItem();
                if (d == null || opt == null) {
                    throw new IllegalStateException("No doctor is available at that date and time. Choose another time.");
                }
                LocalDate date = dtApptDate.getDate();
                service.bookAppointment(currentUser.getId(), d.getId(),
                        LocalDateTime.of(date, opt.slot.getTime()), txtApptNotes.getText().trim());
                editingApptId = null;
                selectedAppt = null;
                refreshAllData();
                dtApptDate.setDate(LocalDate.now());
                cmbApptTime.removeAllItems();
                cmbApptDoctor.removeAllItems();
                lblApptSlot.setText("-");
                lblApptSlotMsg.setText("Appointment booked. Pick a date and time to book another one.");
                btnApptBook.setEnabled(false);
                showInfo("Appointment booked successfully.");
            });
        });

        btnUpdate.addActionListener(e -> {
            if (!currentUser.isPatient()) { showError("Only a patient can change an appointment."); return; }
            int row = table.getSelectedRow();
            if (row < 0) {
                showError("Please select an appointment to update.");
                return;
            }
            String apptId = apptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                Doctor d = (Doctor) cmbApptDoctor.getSelectedItem();
                SlotOption opt = (SlotOption) cmbApptTime.getSelectedItem();
                if (d == null || opt == null) {
                    throw new IllegalStateException("No doctor is available at that date and time. Choose another time.");
                }
                LocalDate date = dtApptDate.getDate();
                AppointmentStatus st = (AppointmentStatus) cmbApptStatus.getSelectedItem();
                service.updateAppointment(apptId, d.getId(), LocalDateTime.of(date, opt.slot.getTime()), st, txtApptNotes.getText().trim());
                refreshAllData();
                reselectAppointment(apptId);
                showInfo("Appointment updated successfully.");
            });
        });

        btnApptCancel.addActionListener(e -> {
            if (!currentUser.isPatient()) { showError("Only a patient can manage appointments."); return; }
            int row = table.getSelectedRow();
            if (row < 0) {
                showError("Please select an appointment to cancel.");
                return;
            }
            String apptId = apptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.cancelAppointment(apptId);
                refreshAllData();
                reselectAppointment(apptId);
                showInfo("Appointment canceled.");
            });
        });

        btnDelete.addActionListener(e -> {
            if (!currentUser.isPatient()) { showError("Only a patient can manage appointments."); return; }
            int row = table.getSelectedRow();
            if (row < 0) {
                showError("Please select an appointment to delete.");
                return;
            }
            String apptId = apptModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.deleteAppointment(apptId);
                editingApptId = null;
                refreshAllData();
                showInfo("Appointment deleted.");
            });
        });

        btnApptBook.setEnabled(false);
        btnApptCancel.setEnabled(false);
        buttons.add(btnApptBook);
        buttons.add(btnUpdate);
        buttons.add(btnApptCancel);
        buttons.add(btnDelete);
        buttons.add(btnRefresh);

        wrapper.add(form, BorderLayout.CENTER);
        wrapper.add(buttons, BorderLayout.SOUTH);
        return wrapper;
    }

    private void loadAppointmentIntoForm(String apptId) {
        Appointment appt = service.getVisibleAppointments().stream()
                .filter(a -> a.getId().equals(apptId))
                .findFirst()
                .orElse(null);
        if (appt == null) return;
        editingApptId = appt.getId();
        dtApptDate.setDate(appt.getStartTime().toLocalDate());
        refreshApptDateCombos();
        for (int i = 0; i < cmbApptTime.getItemCount(); i++) {
            SlotOption o = cmbApptTime.getItemAt(i);
            if (o.slot.getTime().equals(appt.getStartTime().toLocalTime())
                    && o.slot.getDoctorId().equals(appt.getDoctorId())) {
                cmbApptTime.setSelectedIndex(i);
                break;
            }
        }
        refreshApptDoctorCombo();
        for (int i = 0; i < cmbApptDoctor.getItemCount(); i++) {
            Doctor d = cmbApptDoctor.getItemAt(i);
            if (d != null && d.getId().equals(appt.getDoctorId())) {
                cmbApptDoctor.setSelectedIndex(i);
                break;
            }
        }
        cmbApptStatus.setSelectedItem(appt.getStatus() == AppointmentStatus.SCHEDULED
                || appt.getStatus() == AppointmentStatus.CANCELED ? appt.getStatus() : AppointmentStatus.SCHEDULED);
        txtApptNotes.setText(appt.getNotes());
        updateApptSlotLabel();
    }

    private void refreshApptDateCombos() {
        if (cmbApptTime == null || dtApptDate == null) return;
        cmbApptTime.removeAllItems();
        cmbApptDoctor.removeAllItems();
        lblApptSlot.setText("-");
        LocalDate date = dtApptDate.getDate();
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        if (date.isBefore(weekStart) || date.isAfter(weekEnd)) {
            lblApptSlotMsg.setText("Appointments can only be booked inside the current week.");
            btnApptBook.setEnabled(false);
            return;
        }
        List<AvailabilitySlot> open = service.getOpenSlots(date, editingApptId);
        if (open.isEmpty()) {
            lblApptSlotMsg.setText("No doctor has published availability on this date. The current week ends on " + weekEnd + ".");
            btnApptBook.setEnabled(false);
            return;
        }
        java.util.Set<LocalTime> seen = new java.util.HashSet<>();
        for (AvailabilitySlot s : open) {
            if (seen.add(s.getTime())) cmbApptTime.addItem(new SlotOption(s));
        }
        if (cmbApptTime.getItemCount() > 0) cmbApptTime.setSelectedIndex(0);
    }

    private void refreshApptDoctorCombo() {
        if (cmbApptDoctor == null || dtApptDate == null) return;
        cmbApptDoctor.removeAllItems();
        LocalDate date = dtApptDate.getDate();
        SlotOption opt;
        try {
            opt = (SlotOption) cmbApptTime.getSelectedItem();
        } catch (ClassCastException ex) {
            updateApptSlotLabel();
            return;
        }
        LocalTime time = opt == null ? null : opt.slot.getTime();
        if (time == null) {
            lblApptSlotMsg.setText("Pick a date and time first.");
            btnApptBook.setEnabled(false);
            updateApptSlotLabel();
            return;
        }
        List<Doctor> doctors = service.getAvailableDoctors(date, time, editingApptId);
        for (Doctor d : doctors) cmbApptDoctor.addItem(d);
        if (doctors.isEmpty()) {
            lblApptSlotMsg.setText("No doctor is available at that date and time. Choose another time.");
            btnApptBook.setEnabled(false);
        } else {
            lblApptSlotMsg.setText(" ");
            btnApptBook.setEnabled(true);
        }
        updateApptSlotLabel();
    }

    private void updateApptSlotLabel() {
        if (lblApptSlot == null) return;
        SlotOption opt = (SlotOption) cmbApptTime.getSelectedItem();
        lblApptSlot.setText(opt == null ? "-" : opt.toString());
    }

    private void updateCancelButtonState() {
        if (btnApptCancel == null) return;
        boolean canCancel = selectedAppt != null
                && selectedAppt.getStatus() == AppointmentStatus.SCHEDULED
                && selectedAppt.getStartTime().isAfter(LocalDateTime.now());
        btnApptCancel.setEnabled(canCancel);
        if (lblApptCancelHint != null) {
            lblApptCancelHint.setText(selectedAppt != null
                    && selectedAppt.getStatus() == AppointmentStatus.SCHEDULED
                    && !canCancel
                    ? "This appointment has started. Only the doctor can close it." : " ");
        }
    }

    private void refreshFromDisk() {
        service.reloadFromDisk();
        currentUser = service.getCurrentUser();
        refreshAllData();
    }

    private void reselectAppointment(String apptId) {
        for (int i = 0; i < apptModel.getRowCount(); i++) {
            if (apptId.equals(apptModel.getValueAt(i, 0))) {
                apptTable.setRowSelectionInterval(i, i);
                apptTable.scrollRectToVisible(apptTable.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private void applyDoctorRenderer(JComboBox<Doctor> combo) {
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Doctor) {
                    Doctor d = (Doctor) value;
                    setText("Dr. " + d.getFullName() + " - " + service.getDepartmentName(d.getDepartmentId()));
                }
                return this;
            }
        });
    }

    private static <T> void selectComboItem(JComboBox<T> combo, Object value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (value != null && value.equals(combo.getItemAt(i))) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    // Doctor's closing actions on his own appointments
    private JPanel buildDoctorClosePanel(JTable table) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createTitledBorder("Close Appointment"));
        btnMarkCompleted = new JButton("Mark Completed");
        btnMarkNoShow = new JButton("Mark No-show");
        JButton btnRefresh = new JButton("Refresh");
        lblDoctorCloseHint = new JLabel("Select a scheduled appointment.");
        btnMarkCompleted.setEnabled(false);
        btnMarkNoShow.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            doctorSelectedAppt = row < 0 ? null : service.getVisibleAppointments().stream()
                    .filter(a -> a.getId().equals(apptModel.getValueAt(row, 0).toString()))
                    .findFirst().orElse(null);
            updateDoctorCloseState();
        });

        btnMarkCompleted.addActionListener(e -> {
            if (doctorSelectedAppt == null) return;
            String id = doctorSelectedAppt.getId();
            runSafe(() -> {
                service.completeAppointment(id);
                refreshAllData();
                reselectAppointment(id);
                showInfo("Appointment marked completed.");
            });
        });
        btnMarkNoShow.addActionListener(e -> {
            if (doctorSelectedAppt == null) return;
            String id = doctorSelectedAppt.getId();
            runSafe(() -> {
                service.markAppointmentNoShow(id);
                refreshAllData();
                reselectAppointment(id);
                showInfo("Appointment marked no-show.");
            });
        });
        btnRefresh.addActionListener(e -> refreshFromDisk());

        panel.add(btnMarkCompleted);
        panel.add(btnMarkNoShow);
        panel.add(btnRefresh);
        panel.add(lblDoctorCloseHint);
        return panel;
    }

    private void updateDoctorCloseState() {
        if (btnMarkCompleted == null) return;
        Appointment a = doctorSelectedAppt;
        if (a == null) {
            lblDoctorCloseHint.setText("Select a scheduled appointment.");
            btnMarkCompleted.setEnabled(false);
            btnMarkNoShow.setEnabled(false);
            return;
        }
        if (a.getStatus() != AppointmentStatus.SCHEDULED) {
            lblDoctorCloseHint.setText("This appointment is " + a.getStatus() + ".");
            btnMarkCompleted.setEnabled(false);
            btnMarkNoShow.setEnabled(false);
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime completeAt = a.getStartTime().plusMinutes(HospitalService.COMPLETE_AFTER_MINUTES);
        LocalDateTime noShowAt = a.getStartTime().plusMinutes(HospitalService.NO_SHOW_AFTER_MINUTES);
        boolean canComplete = !now.isBefore(completeAt);
        boolean canNoShow = !now.isBefore(noShowAt);
        btnMarkCompleted.setEnabled(canComplete);
        btnMarkNoShow.setEnabled(canNoShow);
        String completeTime = completeAt.toLocalTime().withSecond(0).withNano(0).toString();
        String noShowTime = noShowAt.toLocalTime().withSecond(0).withNano(0).toString();
        if (!canComplete) {
            lblDoctorCloseHint.setText("Can be completed from " + completeTime + " and marked no-show from " + noShowTime + ".");
        } else if (!canNoShow) {
            lblDoctorCloseHint.setText("Can be completed now. No-show from " + noShowTime + ".");
        } else {
            lblDoctorCloseHint.setText("Can be completed or marked no-show.");
        }
    }

    // Doctor's read-only appointments report over a chosen period
    private JPanel buildDoctorReportPanel(JTable table) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("My appointments report"));

        doctorReportModel = new DefaultTableModel(
                new Object[]{"Appt ID", "Patient", "Date", "Time", "Ends", "Status", "Notes"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable docReportTable = new JTable(doctorReportModel);
        JScrollPane docReportScroll = new JScrollPane(docReportTable);
        clearSelectionOnEmptyClick(docReportScroll);
        panel.add(docReportScroll, BorderLayout.CENTER);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        DateField dtFrom = new DateField(LocalDate.now().minusDays(30));
        DateField dtTo = new DateField(LocalDate.now().plusDays(30));
        JButton btnGenerate = new JButton("Generate");
        btnGenerate.addActionListener(e -> runSafe(() -> {
            LocalDate from = dtFrom.getDate();
            LocalDate to = dtTo.getDate();
            doctorReportModel.setRowCount(0);
            for (Appointment a : service.generateDoctorOwnReport(from, to)) {
                doctorReportModel.addRow(new Object[]{
                        a.getId(),
                        service.getUserNameById(a.getPatientId()),
                        a.getStartTime().toLocalDate().toString(),
                        a.getStartTime().toLocalTime().withSecond(0).withNano(0).toString(),
                        a.getStartTime().plusMinutes(a.getDurationMinutes()).toLocalTime().withSecond(0).withNano(0).toString(),
                        a.getStatus(),
                        a.getNotes()
                });
            }
        }));
        bar.add(new JLabel("From:"));
        bar.add(dtFrom);
        bar.add(new JLabel("To:"));
        bar.add(dtTo);
        bar.add(btnGenerate);
        panel.add(bar, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(0, 220));
        return panel;
    }

    // Admin read-only appointment list with date range / doctor / status filters
    private JPanel buildAdminAppointmentFilter() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        DateField dtFrom = new DateField(LocalDate.now().minusDays(30));
        DateField dtTo = new DateField(LocalDate.now());
        cmbAdminApptDoctor = new JComboBox<>();
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"ALL", "SCHEDULED", "COMPLETED", "CANCELED", "NO_SHOW"});
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> refreshFromDisk());
        JButton btnFilter = new JButton("Filter");
        btnFilter.addActionListener(e -> runSafe(() -> {
            LocalDate from = dtFrom.getDate();
            LocalDate to = dtTo.getDate();
            String docItem = (String) cmbAdminApptDoctor.getSelectedItem();
            String docId = (docItem == null || docItem.equals("ALL")) ? null : docItem.split(" - ")[0];
            String stStr = (String) cmbStatus.getSelectedItem();
            AppointmentStatus st = (stStr == null || stStr.equals("ALL")) ? null : AppointmentStatus.valueOf(stStr);
            apptModel.setRowCount(0);
            for (Appointment a : service.generateAppointmentReport(from, to, docId, st)) {
                addAppointmentRow(a);
            }
        }));
        bar.add(new JLabel("From:"));
        bar.add(dtFrom);
        bar.add(new JLabel("To:"));
        bar.add(dtTo);
        bar.add(new JLabel("Doctor:"));
        bar.add(cmbAdminApptDoctor);
        bar.add(new JLabel("Status:"));
        bar.add(cmbStatus);
        bar.add(btnFilter);
        bar.add(btnRefresh);
        refreshAdminApptFilterCombos(cmbAdminApptDoctor);
        return bar;
    }

    private void refreshAdminApptFilterCombos(JComboBox<String> cmbAdminApptDoctor) {
        if (cmbAdminApptDoctor == null) return;
        cmbAdminApptDoctor.removeAllItems();
        cmbAdminApptDoctor.addItem("ALL");
        for (Doctor d : service.getDoctors()) {
            cmbAdminApptDoctor.addItem(d.getId() + " - " + d.getFullName());
        }
    }

    // 2b) Doctor Availability Module
    private JPanel buildAvailabilityPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        JLabel weekLabel = new JLabel("Current week: " + weekStart + " to " + weekEnd
                + ". Slots can only be published inside this week.");
        weekLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        panel.add(weekLabel, BorderLayout.NORTH);

        availModel = new DefaultTableModel(
                new Object[]{"Slot ID", "Date", "Time", "Booked?"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        availTable = new JTable(availModel);
        JScrollPane availScroll = new JScrollPane(availTable);
        clearSelectionOnEmptyClick(availScroll);
        panel.add(availScroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.setBorder(BorderFactory.createTitledBorder("Publish Availability Slot"));
        DateField dtSlotDate = new DateField(LocalDate.now());
        JComboBox<LocalTime> cmbTime = new JComboBox<>();
        for (LocalTime t = AvailabilitySlot.DAY_START;
                !t.plusMinutes(AvailabilitySlot.SLOT_MINUTES).isAfter(AvailabilitySlot.DAY_END);
                t = t.plusMinutes(AvailabilitySlot.SLOT_MINUTES)) {
            cmbTime.addItem(t);
        }
        JButton btnAddSlot = new JButton("Add Slot");
        btnAddSlot.addActionListener(e -> runSafe(() -> {
            LocalDate date = dtSlotDate.getDate();
            LocalTime time = (LocalTime) cmbTime.getSelectedItem();
            service.addAvailabilitySlot(date, time);
            refreshAvailability();
            showInfo("Slot published.");
        }));
        form.add(new JLabel("Date:"));
        form.add(dtSlotDate);
        form.add(new JLabel("Time:"));
        form.add(cmbTime);
        form.add(btnAddSlot);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnUpdateSlot = new JButton("Update Selected");
        JButton btnRemove = new JButton("Remove Selected");
        btnUpdateSlot.setEnabled(false);
        btnRemove.setEnabled(false);

        availTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = availTable.getSelectedRow();
            if (row < 0) {
                btnUpdateSlot.setEnabled(false);
                btnRemove.setEnabled(false);
                return;
            }
            btnUpdateSlot.setEnabled(true);
            btnRemove.setEnabled(true);
            String slotId = availModel.getValueAt(row, 0).toString();
            for (AvailabilitySlot s : service.getMyAvailability()) {
                if (s.getId().equals(slotId)) {
                    dtSlotDate.setDate(s.getDate());
                    for (int i = 0; i < cmbTime.getItemCount(); i++) {
                        if (cmbTime.getItemAt(i).equals(s.getTime())) { cmbTime.setSelectedIndex(i); break; }
                    }
                    break;
                }
            }
        });

        btnUpdateSlot.addActionListener(e -> {
            int row = availTable.getSelectedRow();
            if (row < 0) return;
            String slotId = availModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.updateAvailabilitySlot(slotId, dtSlotDate.getDate(), (LocalTime) cmbTime.getSelectedItem());
                refreshAvailability();
                for (int i = 0; i < availModel.getRowCount(); i++) {
                    if (availModel.getValueAt(i, 0).equals(slotId)) { availTable.setRowSelectionInterval(i, i); break; }
                }
                showInfo("Slot updated.");
            });
        });

        btnRemove.addActionListener(e -> {
            int row = availTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a slot to remove.");
                return;
            }
            String slotId = availModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                service.removeAvailabilitySlot(slotId);
                refreshAvailability();
                showInfo("Slot removed.");
            });
        });
        buttons.add(btnUpdateSlot);
        buttons.add(btnRemove);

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
        recTable.setRowHeight(Math.max(18, recTable.getRowHeight()));
        JScrollPane recordsScroll = new JScrollPane(recTable);
        recordsScroll.setMinimumSize(new Dimension(200, recTable.getRowHeight() * 5 + 30));
        clearSelectionOnEmptyClick(recordsScroll);

        // Patient and admin get a plain read-only table; only the doctor gets the form.
        if (!currentUser.canCreateOrEditMedicalRecords()) {
            panel.add(recordsScroll, BorderLayout.CENTER);
            return panel;
        }

        JPanel form = new JPanel(new GridLayout(2, 4, 6, 6));
        form.setBorder(BorderFactory.createTitledBorder("Create / Update Medical Record"));

        cmbRecPatient = new JComboBox<>();
        dtRecDate = new DateField(LocalDate.now());
        txtRecSymptoms = new JTextField();
        txtRecDiagnosis = new JTextField();

        form.add(new JLabel("Patient:"));
        form.add(cmbRecPatient);
        form.add(new JLabel("Visit Date (yyyy-MM-dd):"));
        form.add(dtRecDate);
        form.add(new JLabel("Symptoms:"));
        form.add(txtRecSymptoms);
        form.add(new JLabel("Diagnosis:"));
        form.add(txtRecDiagnosis);

        recTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = recTable.getSelectedRow();
            recRowSelected = row >= 0;
            if (row < 0) { updateRecButtonsState(); return; }
            String patientName = recordModel.getValueAt(row, 1).toString();
            for (int i = 0; i < cmbRecPatient.getItemCount(); i++) {
                Patient p = cmbRecPatient.getItemAt(i);
                if (p != null && p.getFullName().equals(patientName)) { cmbRecPatient.setSelectedIndex(i); break; }
            }
            String recId = recordModel.getValueAt(row, 0).toString();
            for (MedicalRecord r : service.getVisibleMedicalRecords()) {
                if (r.getRecordId().equals(recId)) {
                    dtRecDate.setDate(r.getVisitDate());
                    break;
                }
            }
            txtRecSymptoms.setText(recordModel.getValueAt(row, 4).toString());
            txtRecDiagnosis.setText(recordModel.getValueAt(row, 5).toString());
            updateRecButtonsState();
        });

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnCreate = new JButton("Create Medical Record");
        btnRecUpdate = new JButton("Update Selected Record");
        btnRecDelete = new JButton("Delete Selected Record");
        btnRecUpdate.setEnabled(false);
        btnRecDelete.setEnabled(false);

        btnCreate.addActionListener(e -> runSafe(() -> {
            Patient p = (Patient) cmbRecPatient.getSelectedItem();
            LocalDate date = dtRecDate.getDate();
            service.createMedicalRecord(p.getId(), date, txtRecSymptoms.getText(), txtRecDiagnosis.getText());
            refreshAllData();
            showInfo("Medical record created.");
        }));

        btnRecUpdate.addActionListener(e -> {
            int row = recTable.getSelectedRow();
            if (row < 0) {
                showError("Please select a medical record to update.");
                return;
            }
            String recId = recordModel.getValueAt(row, 0).toString();
            runSafe(() -> {
                LocalDate date = dtRecDate.getDate();
                service.updateMedicalRecord(recId, date, txtRecSymptoms.getText(), txtRecDiagnosis.getText());
                refreshAllData();
                showInfo("Medical record updated.");
            });
        });

        btnRecDelete.addActionListener(e -> {
            int row = recTable.getSelectedRow();
            if (row < 0) return;
            String recId = recordModel.getValueAt(row, 0).toString();
            int answer = JOptionPane.showConfirmDialog(this,
                    "Delete the selected medical record? This cannot be undone.",
                    "Delete Medical Record", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
            runSafe(() -> {
                service.deleteMedicalRecord(recId);
                refreshAllData();
                dtRecDate.setDate(LocalDate.now());
                txtRecSymptoms.setText("");
                txtRecDiagnosis.setText("");
                btnRecUpdate.setEnabled(false);
                btnRecDelete.setEnabled(false);
                showInfo("Medical record deleted.");
            });
        });

        btns.add(btnCreate);
        btns.add(btnRecUpdate);
        btns.add(btnRecDelete);

        panel.add(form, BorderLayout.NORTH);
        panel.add(recordsScroll, BorderLayout.CENTER);
        panel.add(btns, BorderLayout.SOUTH);
        return panel;
    }

    private boolean recRowSelected = false;
    private JButton btnRecUpdate;
    private JButton btnRecDelete;

    // Clicking empty space below the last row clears the selection so stale
    // rows stop driving forms and buttons. The listener sits on both the table
    // and its viewport, because clicks under the last row land on the viewport.
    private static void clearSelectionOnEmptyClick(JScrollPane scroll) {
        JTable table = (JTable) scroll.getViewport().getView();
        MouseAdapter clear = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (table.rowAtPoint(SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), table)) < 0) {
                    table.clearSelection();
                }
            }
        };
        table.addMouseListener(clear);
        scroll.getViewport().addMouseListener(clear);
    }

    private void updateRecButtonsState() {
        if (btnRecUpdate != null) btnRecUpdate.setEnabled(recRowSelected);
        if (btnRecDelete != null) btnRecDelete.setEnabled(recRowSelected);
    }

    // 4) Reporting Module
    private JPanel buildReportsPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 6, 6));

        // Appointment Reports
        JPanel apptRepPanel = new JPanel(new BorderLayout(4, 4));
        apptRepPanel.setBorder(BorderFactory.createTitledBorder("Appointment Reports (Filter by Date Range / Doctor / Status)"));
        reportApptModel = new DefaultTableModel(
                new Object[]{"Appt ID", "Patient", "Doctor", "Start Time", "Status"}, 0
        );
        JTable apptReportTable = new JTable(reportApptModel);
        JScrollPane apptReportScroll = new JScrollPane(apptReportTable);
        clearSelectionOnEmptyClick(apptReportScroll);
        apptRepPanel.add(apptReportScroll, BorderLayout.CENTER);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        dtReportFrom = new DateField(LocalDate.now().minusDays(30));
        dtReportTo = new DateField(LocalDate.now());
        cmbReportDoctor = new JComboBox<>();
        cmbReportStatus = new JComboBox<>(new String[]{"ALL", "SCHEDULED", "COMPLETED", "CANCELED", "NO_SHOW"});
        JButton btnGenApptReport = new JButton("Generate Report");
        btnGenApptReport.addActionListener(e -> runSafe(() -> {
            LocalDate from = dtReportFrom.getDate();
            LocalDate to = dtReportTo.getDate();
            String docItem = (String) cmbReportDoctor.getSelectedItem();
            String docId = (docItem == null || docItem.equals("ALL")) ? null : docItem.split(" - ")[0];
            String stStr = (String) cmbReportStatus.getSelectedItem();
            AppointmentStatus st = (stStr == null || stStr.equals("ALL")) ? null : AppointmentStatus.valueOf(stStr);

            reportApptModel.setRowCount(0);
            for (Appointment a : service.generateAppointmentReport(from, to, docId, st)) {
                reportApptModel.addRow(new Object[]{
                        a.getId(),
                        service.getUserNameById(a.getPatientId()),
                        service.getUserNameById(a.getDoctorId()),
                        a.getStartTime().format(Appointment.FORMATTER),
                        a.getStatus()
                });
            }
        }));
        filterBar.add(new JLabel("From:"));
        filterBar.add(dtReportFrom);
        filterBar.add(new JLabel("To:"));
        filterBar.add(dtReportTo);
        filterBar.add(new JLabel("Doctor:"));
        filterBar.add(cmbReportDoctor);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(cmbReportStatus);
        filterBar.add(btnGenApptReport);
        apptRepPanel.add(filterBar, BorderLayout.SOUTH);

        // Doctor Reports
        JPanel docRepPanel = new JPanel(new BorderLayout(4, 4));
        docRepPanel.setBorder(BorderFactory.createTitledBorder("Doctor Reports (Appointments Assigned per Doctor)"));
        reportDoctorModel = new DefaultTableModel(new Object[]{"Doctor ID", "Doctor Name", "Assigned Appointments"}, 0);
        JTable docSummaryTable = new JTable(reportDoctorModel);
        JScrollPane docSummaryScroll = new JScrollPane(docSummaryTable);
        clearSelectionOnEmptyClick(docSummaryScroll);
        docRepPanel.add(docSummaryScroll, BorderLayout.CENTER);

        panel.add(apptRepPanel);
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
            updateHeaderLabel();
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

    private void updateHeaderLabel() {
        if (infoLabel != null) {
            infoLabel.setText("Logged in as: " + currentUser.getFullName()
                    + " | Role: " + currentUser.getRoleDescription()
                    + " | ID: " + currentUser.getId());
        }
    }

    // Dialogs for Adding & Editing Users
    private void showAddUserDialog() {
        JDialog dialog = new JDialog(this, "Add New User", true);
        dialog.setSize(460, 430);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridLayout(10, 2, 6, 6));

        JTextField txtId = new JTextField("USR-" + (service.getAllUsers().size() + 1));
        txtId.setEditable(false);
        JComboBox<Role> cmbRole = new JComboBox<>(new Role[]{Role.PATIENT, Role.DOCTOR});
        JTextField txtUser = new JTextField();
        JTextField txtPass = new JTextField("1234");
        JTextField txtName = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtEmail = new JTextField();
        JTextField txtExtra1 = new JTextField();
        JTextField txtExtra2 = new JTextField();
        JButton btnSave = new JButton("Save");

        dialog.add(new JLabel("ID:")); dialog.add(txtId);
        dialog.add(new JLabel("Role:")); dialog.add(cmbRole);
        dialog.add(new JLabel("Username:")); dialog.add(txtUser);
        dialog.add(new JLabel("Password:")); dialog.add(txtPass);
        dialog.add(new JLabel("Full Name:")); dialog.add(txtName);
        dialog.add(new JLabel("Phone:")); dialog.add(txtPhone);
        dialog.add(new JLabel("Email:")); dialog.add(txtEmail);
        JLabel lblExtra2 = new JLabel("Specialization (doctor only):");
        dialog.add(new JLabel("Age / Department ID:")); dialog.add(txtExtra1);
        dialog.add(lblExtra2); dialog.add(txtExtra2);
        dialog.add(new JLabel("")); dialog.add(btnSave);
        txtExtra2.setEnabled(false);

        cmbRole.addActionListener(e -> {
            boolean doctor = cmbRole.getSelectedItem() == Role.DOCTOR;
            lblExtra2.setText(doctor ? "Specialization:" : "Specialization (doctor only):");
            txtExtra2.setEnabled(doctor);
        });

        btnSave.addActionListener(e -> runSafe(() -> {
            String id = txtId.getText().trim();
            Role r = (Role) cmbRole.getSelectedItem();
            String u = txtUser.getText().trim();
            String p = txtPass.getText().trim();
            String n = txtName.getText().trim();
            String ph = txtPhone.getText().trim();
            String ex1 = txtExtra1.getText().trim();
            String ex2 = txtExtra2.getText().trim();

            if (id.isEmpty() || u.isEmpty() || p.isEmpty() || n.isEmpty()) {
                throw new IllegalArgumentException("Please fill in all required fields.");
            }

            User created;
            if (r == Role.DOCTOR) {
                created = new Doctor(id, u, p, n, ph, txtEmail.getText().trim(), ex1, ex2.isEmpty() ? "General" : ex2);
            } else if (r == Role.PATIENT) {
                int age = ex1.isEmpty() ? 25 : Integer.parseInt(ex1);
                created = new Patient(id, u, p, n, ph, txtEmail.getText().trim(), age, ex2.isEmpty() ? "Unknown" : ex2);
            } else {
                throw new IllegalArgumentException("Unsupported role: " + r);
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
        dialog.setSize(460, 380);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridLayout(9, 2, 6, 6));

        JTextField txtUser = new JTextField(target.getUsername());
        JTextField txtPass = new JTextField("");
        JTextField txtName = new JTextField(target.getFullName());
        JTextField txtPhone = new JTextField(target.getPhone());
        JTextField txtEmail = new JTextField(target.getEmail());
        JTextField txtExtra1 = new JTextField("");
        JTextField txtExtra2 = new JTextField("");
        JButton btnSave = new JButton("Update");

        // Doctor gets a department select; patient keeps the age field. No blood type anywhere.
        JComboBox<Department> cmbDept = null;
        if (target instanceof Doctor) {
            cmbDept = new JComboBox<>();
            cmbDept.addItem(null);
            for (Department dep : service.getAllDepartments()) cmbDept.addItem(dep);
            String deptId = ((Doctor) target).getDepartmentId();
            for (int i = 0; i < cmbDept.getItemCount(); i++) {
                Department dep = cmbDept.getItemAt(i);
                if (dep != null && dep.getId().equals(deptId)) { cmbDept.setSelectedIndex(i); break; }
            }
            txtExtra2.setText(((Doctor) target).getSpecialization());
        } else if (target instanceof Patient) {
            txtExtra1.setText(String.valueOf(((Patient) target).getAge()));
            txtExtra2.setEnabled(false);
        }

        dialog.add(new JLabel("Username:")); dialog.add(txtUser);
        dialog.add(new JLabel("New Password (optional):")); dialog.add(txtPass);
        dialog.add(new JLabel("Full Name:")); dialog.add(txtName);
        dialog.add(new JLabel("Phone:")); dialog.add(txtPhone);
        dialog.add(new JLabel("Email:")); dialog.add(txtEmail);
        if (cmbDept != null) {
            dialog.add(new JLabel("Department:")); dialog.add(cmbDept);
        } else {
            dialog.add(new JLabel("Age:")); dialog.add(txtExtra1);
        }
        JLabel lblExtra2Edit = new JLabel(cmbDept != null ? "Specialization:" : "Specialization (doctor only):");
        dialog.add(lblExtra2Edit); dialog.add(txtExtra2);
        dialog.add(new JLabel("")); dialog.add(btnSave);

        final JComboBox<Department> deptComboFinal = cmbDept;
        btnSave.addActionListener(e -> runSafe(() -> {
            String ex1 = deptComboFinal != null
                    ? (deptComboFinal.getSelectedItem() == null ? "" : ((Department) deptComboFinal.getSelectedItem()).getId())
                    : txtExtra1.getText();
            service.updateUser(id, txtUser.getText(), txtPass.getText(), txtName.getText(),
                    txtPhone.getText(), txtEmail.getText(), ex1, txtExtra2.getText());
            refreshAllData();
            dialog.dispose();
            showInfo("User updated successfully.");
        }));

        dialog.setVisible(true);
    }

    private void addAppointmentRow(Appointment a) {
        apptModel.addRow(new Object[]{
                a.getId(),
                service.getUserNameById(a.getPatientId()),
                service.getUserNameById(a.getDoctorId()),
                a.getStartTime().format(Appointment.FORMATTER),
                a.getStartTime().plusMinutes(a.getDurationMinutes()).toLocalTime().withSecond(0).withNano(0),
                a.getStatus(),
                a.getNotes()
        });
    }

    private void refreshAllData() {
        if (usersModel != null) refreshUsersTable("");
        if (deptModel != null) refreshDepartments("");
        if (apptModel != null) refreshAppointments();
        if (currentUser.isPatient() && dtApptDate != null) {
            refreshApptDateCombos();
        }
        if (availModel != null) refreshAvailability();
        if (cmbAdminApptDoctor != null) refreshAdminApptFilterCombos(cmbAdminApptDoctor);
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
                extra = "Dept: " + service.getDepartmentName(d.getDepartmentId());
            } else if (u instanceof Patient) {
                Patient p = (Patient) u;
                extra = "Age: " + p.getAge();
            }
            usersModel.addRow(new Object[]{u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.getPhone(), u.getEmail(), extra});
        }
    }

    private String nextDepartmentId() {
        int max = 0;
        for (Department d : service.getAllDepartments()) {
            String[] parts = d.getId().split("-");
            if (parts.length == 2) try { max = Math.max(max, Integer.parseInt(parts[1])); } catch (NumberFormatException ignored) {}
        }
        return "DEP-" + (max + 1);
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
            addAppointmentRow(a);
        }
    }

    private void refreshAvailability() {
        if (availModel == null) return;
        availModel.setRowCount(0);
        List<Appointment> visible = service.getVisibleAppointments();
        for (AvailabilitySlot s : service.getMyAvailability()) {
            boolean booked = visible.stream().anyMatch(a ->
                    a.getStatus() != AppointmentStatus.CANCELED
                            && a.getDoctorId().equals(s.getDoctorId())
                            && a.overlapsWith(s.getStartDateTime(), s.getDurationMinutes()));
            availModel.addRow(new Object[]{
                    s.getId(),
                    s.getDate().toString(),
                    s.getTime().withSecond(0).withNano(0) + " - "
                            + s.getTime().plusMinutes(s.getDurationMinutes()).withSecond(0).withNano(0),
                    booked ? "Yes" : "No"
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
            reportPatientModel.addRow(new Object[]{p.getId(), p.getFullName(), p.getPhone(), p.getAge()});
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
            for (Patient p : service.getPatients()) {
                if (p.getId().equals(currentUser.getId())) cmbApptPatient.addItem(p);
            }
        }
        if (cmbRecPatient != null) {
            cmbRecPatient.removeAllItems();
            for (Patient p : service.getPatients()) cmbRecPatient.addItem(p);
        }
    }

    private void runSafe(Runnable action) {
        try {
            action.run();
        } catch (NumberFormatException ex) {
            showError("Enter a whole number for the age or the duration.");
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
