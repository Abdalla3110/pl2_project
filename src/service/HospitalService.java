package service;

import model.*;
import storage.FileStorageManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class HospitalService {
    private final FileStorageManager storage;
    private final List<User> users;
    private final List<Department> departments;
    private final List<Appointment> appointments;
    private final List<MedicalRecord> medicalRecords;
    private User currentUser;

    public HospitalService() {
        this.storage = new FileStorageManager();
        this.users = new ArrayList<>(storage.loadUsers());
        this.departments = new ArrayList<>(storage.loadDepartments());
        this.appointments = new ArrayList<>(storage.loadAppointments());
        this.medicalRecords = new ArrayList<>(storage.loadMedicalRecords());

        if (users.isEmpty()) {
            seedInitialData();
        }
    }

    private void seedInitialData() {
        Department d1 = new Department("DEP-1", "Internal Medicine", "General internal medicine and diagnostics");
        Department d2 = new Department("DEP-2", "Cardiology", "Heart and cardiovascular care");
        departments.add(d1);
        departments.add(d2);

        users.add(new Admin("USR-1", "admin", "1234", "Ahmed Mahmoud", "01000000001"));
        users.add(new Employee("USR-2", "emp", "1234", "Sara Hassan", "01000000002", "Receptionist"));
        users.add(new Doctor("DOC-1", "dr.ali", "1234", "Ali Ibrahim", "01000000003", "DEP-1", "Internal Medicine"));
        users.add(new Doctor("DOC-2", "dr.mona", "1234", "Mona Samir", "01000000004", "DEP-2", "Cardiology"));
        users.add(new Patient("PAT-1", "pat1", "1234", "Kareem Adel", "01000000005", 28, "O+"));
        users.add(new Patient("PAT-2", "pat2", "1234", "Nourhan Khaled", "01000000006", 34, "A+"));

        appointments.add(new Appointment(
                "APT-1", "PAT-1", "DOC-1",
                LocalDate.now().atTime(10, 0), 30,
                AppointmentStatus.SCHEDULED, "Routine checkup"
        ));

        medicalRecords.add(new MedicalRecord(
                "REC-1", "PAT-1", "DOC-1",
                LocalDate.now().minusDays(5),
                "Mild stomach pain and acidity",
                "Gastritis"
        ));

        persistAll();
    }

    private void persistAll() {
        storage.saveUsers(users);
        storage.saveDepartments(departments);
        storage.saveAppointments(appointments);
        storage.saveMedicalRecords(medicalRecords);
    }

    // --- User Module ---
    public User login(String username, String password) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username.trim()) && u.getPassword().equals(password)) {
                currentUser = u;
                return u;
            }
        }
        return null;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void updateOwnProfile(String fullName, String phone, String password) { updateOwnProfile(fullName, phone, currentUser == null ? "" : currentUser.getEmail(), password); }

    public void updateOwnProfile(String fullName, String phone, String email, String password) {
        if (currentUser == null) throw new IllegalStateException("You must log in first.");
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        validateEmail(email);
        currentUser.setFullName(fullName.trim());
        currentUser.setPhone(phone == null ? "" : phone.trim());
        currentUser.setEmail(email);
        if (password != null && !password.trim().isEmpty()) {
            currentUser.setPassword(password.trim());
        }
        storage.saveUsers(users);
    }

    // --- Administrative Module: Users ---
    private void requireAdmin() {
        if (currentUser == null || !currentUser.canManageUsersAndDepartments()) {
            throw new SecurityException("Access Denied: Admin privileges required.");
        }
    }

    public List<User> getAllUsers() {
        requireAdmin();
        return Collections.unmodifiableList(users);
    }

    public List<User> searchUsers(String query, Role roleFilter) {
        requireAdmin();
        String q = query == null ? "" : query.trim().toLowerCase();
        return users.stream()
                .filter(u -> roleFilter == null || u.getRole() == roleFilter)
                .filter(u -> q.isEmpty() ||
                        u.getId().toLowerCase().contains(q) ||
                        u.getFullName().toLowerCase().contains(q) ||
                        u.getUsername().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public void addUser(User newUser) {
        requireAdmin();
        if (newUser == null || isBlank(newUser.getId()) || isBlank(newUser.getUsername()) ||
                isBlank(newUser.getPassword()) || isBlank(newUser.getFullName())) {
            throw new IllegalArgumentException("ID, username, password and full name are required.");
        }
        validateEmail(newUser.getEmail());
        for (User u : users) {
            if (u.getId().equalsIgnoreCase(newUser.getId())) {
                throw new IllegalArgumentException("User ID already exists.");
            }
            if (u.getUsername().equalsIgnoreCase(newUser.getUsername())) {
                throw new IllegalArgumentException("Username is already taken.");
            }
        }
        users.add(newUser);
        storage.saveUsers(users);
    }

    public void updateUser(String id, String username, String password, String fullName, String phone, String extra1, String extra2) {
        updateUser(id, username, password, fullName, phone, null, extra1, extra2);
    }

    public void updateUser(String id, String username, String password, String fullName, String phone, String email, String extra1, String extra2) {
        requireAdmin();
        User target = findUserById(id).orElseThrow(() -> new NoSuchElementException("User not found."));

        for (User u : users) {
            if (!u.getId().equals(id) && u.getUsername().equalsIgnoreCase(username)) {
                throw new IllegalArgumentException("Username is already used by another account.");
            }
        }

        if (isBlank(username) || isBlank(fullName)) throw new IllegalArgumentException("Username and full name are required.");
        if (email != null) validateEmail(email);
        target.setUsername(username.trim());
        if (password != null && !password.trim().isEmpty()) {
            target.setPassword(password.trim());
        }
        target.setFullName(fullName.trim());
        target.setPhone(phone == null ? "" : phone.trim());
        if (email != null) target.setEmail(email.trim());

        if (target instanceof Doctor) {
            Doctor d = (Doctor) target;
            if (extra1 != null) d.setDepartmentId(extra1.trim());
            if (extra2 != null && !extra2.trim().isEmpty()) d.setSpecialization(extra2.trim());
        } else if (target instanceof Patient) {
            Patient p = (Patient) target;
            if (extra1 != null && !extra1.trim().isEmpty()) p.setAge(Integer.parseInt(extra1.trim()));
            if (extra2 != null && !extra2.trim().isEmpty()) p.setBloodType(extra2.trim());
        } else if (target instanceof Employee) {
            Employee e = (Employee) target;
            if (extra1 != null && !extra1.trim().isEmpty()) e.setJobTitle(extra1.trim());
        }

        storage.saveUsers(users);
    }

    public void deleteUser(String id) {
        requireAdmin();
        if (currentUser != null && currentUser.getId().equals(id)) {
            throw new IllegalArgumentException("You cannot delete your currently logged-in account.");
        }
        if (appointments.stream().anyMatch(a -> a.getPatientId().equals(id) || a.getDoctorId().equals(id))
                || medicalRecords.stream().anyMatch(r -> r.getPatientId().equals(id) || r.getDoctorId().equals(id))) {
            throw new IllegalStateException("Cannot delete this user because appointments or medical records are linked to the account.");
        }
        boolean removed = users.removeIf(u -> u.getId().equals(id));
        if (!removed) throw new NoSuchElementException("User not found.");
        storage.saveUsers(users);
    }

    // --- Administrative Module: Departments & Doctor Assignment ---
    public List<Department> getAllDepartments() {
        requireAdmin();
        return Collections.unmodifiableList(departments);
    }

    public List<Department> searchDepartments(String query) {
        requireAdmin();
        String q = query == null ? "" : query.trim().toLowerCase();
        return departments.stream()
                .filter(d -> q.isEmpty() ||
                        d.getId().toLowerCase().contains(q) ||
                        d.getName().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public void addDepartment(Department dept) {
        requireAdmin();
        if (departments.stream().anyMatch(d -> d.getId().equalsIgnoreCase(dept.getId()))) {
            throw new IllegalArgumentException("Department ID already exists.");
        }
        departments.add(dept);
        storage.saveDepartments(departments);
    }

    public void updateDepartment(String id, String name, String description) {
        requireAdmin();
        Department d = departments.stream()
                .filter(item -> item.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Department not found."));
        d.setName(name.trim());
        d.setDescription(description == null ? "" : description.trim());
        storage.saveDepartments(departments);
    }

    public void deleteDepartment(String id) {
        requireAdmin();
        boolean removed = departments.removeIf(d -> d.getId().equals(id));
        if (!removed) throw new NoSuchElementException("Department not found.");
        for (User u : users) {
            if (u instanceof Doctor && id.equals(((Doctor) u).getDepartmentId())) {
                ((Doctor) u).setDepartmentId("");
            }
        }
        persistAll();
    }

    public void assignDoctorToDepartment(String doctorId, String departmentId) {
        requireAdmin();
        User u = findUserById(doctorId).orElseThrow(() -> new NoSuchElementException("Doctor not found."));
        if (!(u instanceof Doctor)) {
            throw new IllegalArgumentException("Selected user is not a doctor.");
        }
        boolean deptExists = departmentId.isEmpty() || departments.stream().anyMatch(d -> d.getId().equals(departmentId));
        if (!deptExists) {
            throw new NoSuchElementException("Selected department does not exist.");
        }
        ((Doctor) u).setDepartmentId(departmentId);
        storage.saveUsers(users);
    }

    // --- Appointment Management Module ---
    public List<Appointment> getVisibleAppointments() {
        if (currentUser == null) return Collections.emptyList();
        if (currentUser.getRole() == Role.DOCTOR) {
            return appointments.stream()
                    .filter(a -> a.getDoctorId().equals(currentUser.getId()))
                    .collect(Collectors.toList());
        }
        if (currentUser.getRole() == Role.PATIENT) {
            return appointments.stream()
                    .filter(a -> a.getPatientId().equals(currentUser.getId()))
                    .collect(Collectors.toList());
        }
        return Collections.unmodifiableList(appointments);
    }

    public void bookAppointment(String patientId, String doctorId, LocalDateTime startTime, int durationMinutes, String notes) {
        if (currentUser == null || !currentUser.canManageAppointments()) {
            throw new SecurityException("Access Denied: You are not authorized to book appointments.");
        }
        if (currentUser.getRole() == Role.PATIENT && !currentUser.getId().equals(patientId)) {
            throw new SecurityException("Patients can only book appointments for themselves.");
        }
        validatePatientAndDoctor(patientId, doctorId);
        if (durationMinutes <= 0) throw new IllegalArgumentException("Duration must be greater than zero.");

        for (Appointment existing : appointments) {
            if (existing.getStatus() != AppointmentStatus.CANCELED
                    && existing.getDoctorId().equals(doctorId)
                    && existing.overlapsWith(startTime, durationMinutes)) {
                throw new IllegalArgumentException("Booking conflict: The doctor already has an overlapping appointment.");
            }
        }

        String id = "APT-" + (appointments.size() + 1) + "-" + (System.currentTimeMillis() % 1000);
        appointments.add(new Appointment(id, patientId, doctorId, startTime, durationMinutes, AppointmentStatus.SCHEDULED, notes));
        storage.saveAppointments(appointments);
    }

    public void updateAppointment(String appointmentId, String doctorId, LocalDateTime newStartTime,
                                  int durationMinutes, AppointmentStatus newStatus, String notes) {
        if (currentUser == null || !currentUser.canManageAppointments()) {
            throw new SecurityException("Access Denied: You are not authorized to update appointments.");
        }
        Appointment target = appointments.stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appointment not found."));

        if (currentUser.getRole() == Role.DOCTOR && !target.getDoctorId().equals(currentUser.getId())) {
            throw new SecurityException("Doctors can only update their own appointments.");
        }
        if (currentUser.getRole() == Role.DOCTOR && !target.getDoctorId().equals(doctorId)) {
            throw new SecurityException("Doctors cannot reassign appointments to another doctor.");
        }
        if (currentUser.getRole() == Role.PATIENT) {
            if (!target.getPatientId().equals(currentUser.getId())) {
                throw new SecurityException("Patients can only update their own appointments.");
            }
            if (newStatus != AppointmentStatus.SCHEDULED && newStatus != AppointmentStatus.CANCELED) {
                throw new SecurityException("Patients may only keep an appointment scheduled or cancel it.");
            }
            if (!target.getDoctorId().equals(doctorId)) {
                throw new SecurityException("Patients cannot change the doctor assigned to an appointment.");
            }
        }

        validatePatientAndDoctor(target.getPatientId(), doctorId);
        if (durationMinutes <= 0) throw new IllegalArgumentException("Duration must be greater than zero.");
        if (newStartTime == null || newStatus == null) throw new IllegalArgumentException("Appointment date, time and status are required.");
        if (newStatus != AppointmentStatus.CANCELED) {
            for (Appointment existing : appointments) {
                if (!existing.getId().equals(appointmentId)
                        && existing.getStatus() != AppointmentStatus.CANCELED
                        && existing.getDoctorId().equals(doctorId)
                        && existing.overlapsWith(newStartTime, durationMinutes)) {
                    throw new IllegalArgumentException("Update conflict: The doctor has another appointment at this time.");
                }
            }
        }

        target.setDoctorId(doctorId);
        target.setStartTime(newStartTime);
        target.setDurationMinutes(durationMinutes);
        target.setStatus(newStatus);
        target.setNotes(notes == null ? "" : notes);
        storage.saveAppointments(appointments);
    }

    public void cancelAppointment(String appointmentId) {
        Appointment target = appointments.stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appointment not found."));
        updateAppointment(appointmentId, target.getDoctorId(), target.getStartTime(),
                target.getDurationMinutes(), AppointmentStatus.CANCELED, target.getNotes());
    }

    // --- Medical Record Module ---
    public List<MedicalRecord> getVisibleMedicalRecords() {
        if (currentUser == null || !currentUser.canViewMedicalRecords()) {
            throw new SecurityException("Access Denied: You are not authorized to view medical records.");
        }
        if (currentUser.getRole() == Role.PATIENT) {
            return medicalRecords.stream()
                    .filter(r -> r.getPatientId().equals(currentUser.getId()))
                    .collect(Collectors.toList());
        }
        return Collections.unmodifiableList(medicalRecords);
    }

    public void createMedicalRecord(String patientId, LocalDate visitDate, String symptoms, String diagnosis) {
        if (currentUser == null || !currentUser.canCreateOrEditMedicalRecords()) {
            throw new SecurityException("Access Denied: Only doctors can create medical records.");
        }
        if (findUserById(patientId).filter(u -> u instanceof Patient).isEmpty()) {
            throw new NoSuchElementException("Patient not found.");
        }
        if (visitDate == null || symptoms == null || symptoms.trim().isEmpty() || diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new IllegalArgumentException("Symptoms and diagnosis are required.");
        }

        String id = "REC-" + (medicalRecords.size() + 1) + "-" + (System.currentTimeMillis() % 1000);
        medicalRecords.add(new MedicalRecord(id, patientId, currentUser.getId(), visitDate, symptoms.trim(), diagnosis.trim()));
        storage.saveMedicalRecords(medicalRecords);
    }

    public void updateMedicalRecord(String recordId, LocalDate visitDate, String symptoms, String diagnosis) {
        if (currentUser == null || !currentUser.canCreateOrEditMedicalRecords()) {
            throw new SecurityException("Access Denied: Only doctors can update medical records.");
        }
        MedicalRecord target = medicalRecords.stream()
                .filter(r -> r.getRecordId().equals(recordId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Medical record not found."));

        if (!target.getDoctorId().equals(currentUser.getId())) {
            throw new SecurityException("Doctors can only edit medical records they created during their consultations.");
        }

        if (visitDate == null || symptoms == null || symptoms.trim().isEmpty() || diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new IllegalArgumentException("Visit date, symptoms and diagnosis are required.");
        }
        target.setVisitDate(visitDate);
        target.setSymptoms(symptoms.trim());
        target.setDiagnosis(diagnosis.trim());
        storage.saveMedicalRecords(medicalRecords);
    }

    // --- Reporting Module ---
    public List<Appointment> generateAppointmentReport(LocalDate dateFilter, String doctorIdFilter, AppointmentStatus statusFilter) {
        requireAdmin();
        return appointments.stream()
                .filter(a -> dateFilter == null || a.getStartTime().toLocalDate().equals(dateFilter))
                .filter(a -> doctorIdFilter == null || doctorIdFilter.isEmpty() || a.getDoctorId().equals(doctorIdFilter))
                .filter(a -> statusFilter == null || a.getStatus() == statusFilter)
                .collect(Collectors.toList());
    }

    public List<Patient> searchPatientReports(String query) {
        requireAdmin();
        String q = query == null ? "" : query.trim().toLowerCase();
        return users.stream()
                .filter(u -> u instanceof Patient)
                .map(u -> (Patient) u)
                .filter(p -> q.isEmpty() ||
                        p.getId().toLowerCase().contains(q) ||
                        p.getFullName().toLowerCase().contains(q) ||
                        p.getPhone().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public Map<Doctor, Long> generateDoctorAppointmentCounts() {
        requireAdmin();
        Map<Doctor, Long> report = new LinkedHashMap<>();
        for (User u : users) {
            if (u instanceof Doctor) {
                Doctor doc = (Doctor) u;
                long count = appointments.stream()
                        .filter(a -> a.getDoctorId().equals(doc.getId()))
                        .count();
                report.put(doc, count);
            }
        }
        return report;
    }

    // --- Helpers ---
    public Optional<User> findUserById(String id) {
        return users.stream().filter(u -> u.getId().equals(id)).findFirst();
    }

    public String getUserNameById(String id) {
        return findUserById(id).map(User::getFullName).orElse(id);
    }

    public List<Doctor> getDoctors() {
        return users.stream().filter(u -> u instanceof Doctor).map(u -> (Doctor) u).collect(Collectors.toList());
    }

    public List<Patient> getPatients() {
        return users.stream().filter(u -> u instanceof Patient).map(u -> (Patient) u).collect(Collectors.toList());
    }

    private static boolean isBlank(String value) { return value == null || value.trim().isEmpty(); }

    private static void validateEmail(String email) {
        if (email != null && !email.trim().isEmpty() && !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
    }

    private void validatePatientAndDoctor(String patientId, String doctorId) {
        if (findUserById(patientId).filter(u -> u instanceof Patient).isEmpty()) {
            throw new NoSuchElementException("Selected patient is invalid.");
        }
        if (findUserById(doctorId).filter(u -> u instanceof Doctor).isEmpty()) {
            throw new NoSuchElementException("Selected doctor is invalid.");
        }
    }
}
