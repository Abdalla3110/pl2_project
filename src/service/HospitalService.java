package service;

import model.*;
import storage.FileStorageManager;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

public class HospitalService {
    private final FileStorageManager storage;
    private final List<User> users;
    private final List<Department> departments;
    private final List<Appointment> appointments;
    private final List<MedicalRecord> medicalRecords;
    private final List<AvailabilitySlot> availability;
    private User currentUser;

    public HospitalService() {
        this.storage = new FileStorageManager();
        this.users = new ArrayList<>(storage.loadUsers());
        this.departments = new ArrayList<>(storage.loadDepartments());
        this.appointments = new ArrayList<>(storage.loadAppointments());
        this.medicalRecords = new ArrayList<>(storage.loadMedicalRecords());
        this.availability = new ArrayList<>(storage.loadAvailability());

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
        users.add(new Doctor("DOC-1", "dr.ali", "1234", "Ali Ibrahim", "01000000003", "DEP-1", "Internal Medicine"));
        users.add(new Doctor("DOC-2", "dr.mona", "1234", "Mona Samir", "01000000004", "DEP-2", "Cardiology"));
        users.add(new Patient("PAT-1", "pat1", "1234", "Kareem Adel", "01000000005", 28, "O+"));
        users.add(new Patient("PAT-2", "pat2", "1234", "Nourhan Khaled", "01000000006", 34, "A+"));

        // Seed slots for the remaining days of the current week so a fresh install is bookable.
        LocalTime[] seedTimes = {LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(14, 0), LocalTime.of(16, 0)};
        for (LocalDate d = LocalDate.now(); isInsideCurrentWeek(d); d = d.plusDays(1)) {
            for (String doctorId : new String[]{"DOC-1", "DOC-2"}) {
                for (LocalTime t : seedTimes) {
                    if (LocalDateTime.of(d, t).isAfter(LocalDateTime.now())) {
                        availability.add(new AvailabilitySlot(nextSlotId(), doctorId, d, t, AvailabilitySlot.SLOT_MINUTES));
                    }
                }
            }
        }

        // The demo appointment sits on a published DOC-1 block; none is seeded off-grid.
        AvailabilitySlot demoSlot = null;
        for (AvailabilitySlot s : availability) {
            if (s.getDoctorId().equals("DOC-1")) { demoSlot = s; break; }
        }
        if (demoSlot != null) {
            appointments.add(new Appointment("APT-1", "PAT-1", "DOC-1",
                    demoSlot.getStartDateTime(), demoSlot.getDurationMinutes(),
                    AppointmentStatus.SCHEDULED, "Routine checkup"));
        }

        // One closed visit in the past so the closed statuses are visible from launch.
        LocalDateTime closedAt = LocalDateTime.now().minusMinutes(40);
        LocalDate closedDate = closedAt.toLocalDate();
        LocalTime closedTime = closedAt.toLocalTime().withSecond(0).withNano(0);
        closedTime = closedTime.minusMinutes(closedTime.getMinute() % AvailabilitySlot.SLOT_MINUTES);
        if (isInsideCurrentWeek(closedDate)
                && !closedTime.isBefore(AvailabilitySlot.DAY_START)
                && !isSlotTaken(closedDate, closedTime, "DOC-1")) {
            availability.add(new AvailabilitySlot(nextSlotId(), "DOC-1", closedDate, closedTime, AvailabilitySlot.SLOT_MINUTES));
            appointments.add(new Appointment(nextAppointmentId(), "PAT-2", "DOC-1",
                    LocalDateTime.of(closedDate, closedTime), AvailabilitySlot.SLOT_MINUTES,
                    AppointmentStatus.COMPLETED, "Seeded past visit"));
        }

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
        storage.saveAvailability(availability);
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

    // Re-read every file so a window sees changes another user just saved.
    public void reloadFromDisk() {
        String currentId = currentUser == null ? null : currentUser.getId();
        users.clear(); users.addAll(storage.loadUsers());
        departments.clear(); departments.addAll(storage.loadDepartments());
        appointments.clear(); appointments.addAll(storage.loadAppointments());
        medicalRecords.clear(); medicalRecords.addAll(storage.loadMedicalRecords());
        availability.clear(); availability.addAll(storage.loadAvailability());
        currentUser = currentId == null ? null : findUserById(currentId).orElse(null);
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
        if (newUser instanceof Doctor) {
            String deptId = ((Doctor) newUser).getDepartmentId();
            if (deptId != null && !deptId.trim().isEmpty()
                    && departments.stream().noneMatch(d -> d.getId().equals(deptId.trim()))) {
                throw new NoSuchElementException("Selected department does not exist.");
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
        boolean slotsRemoved = availability.removeIf(s -> s.getDoctorId().equals(id));
        if (slotsRemoved) storage.saveAvailability(availability);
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
        if (currentUser.getRole() == Role.PATIENT) {
            return appointments.stream()
                    .filter(a -> a.getPatientId().equals(currentUser.getId()))
                    .collect(Collectors.toList());
        }
        if (currentUser.getRole() == Role.DOCTOR) {
            return appointments.stream()
                    .filter(a -> a.getDoctorId().equals(currentUser.getId()))
                    .collect(Collectors.toList());
        }
        if (currentUser.getRole() == Role.ADMIN) {
            return Collections.unmodifiableList(appointments);
        }
        return Collections.emptyList();
    }

    public void bookAppointment(String patientId, String doctorId, LocalDateTime startTime, String notes) {
        if (currentUser == null || currentUser.getRole() != Role.PATIENT) {
            throw new SecurityException("Only a patient can book an appointment.");
        }
        if (!currentUser.getId().equals(patientId)) {
            throw new SecurityException("Patients can only book appointments for themselves.");
        }
        validatePatientAndDoctor(patientId, doctorId);
        if (startTime == null) {
            throw new IllegalArgumentException("Appointment date and time are required.");
        }
        if (!startTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time must be in the future.");
        }
        if (!isInsideCurrentWeek(startTime.toLocalDate())) {
            throw new IllegalStateException("Appointments can only be booked inside the current week.");
        }
        AvailabilitySlot slot = findPublishedSlot(doctorId, startTime.toLocalDate(), startTime.toLocalTime())
                .orElseThrow(() -> new IllegalStateException("This doctor has not published that time slot."));
        if (!isInsideCurrentWeek(slot.getDate())) {
            throw new IllegalStateException("Appointments can only be booked inside the current week.");
        }
        if (isSlotOccupied(slot, null)) {
            throw new IllegalStateException("That slot has just been taken. Choose another time.");
        }
        int durationMinutes = slot.getDurationMinutes();

        for (Appointment existing : appointments) {
            if (existing.getStatus() != AppointmentStatus.CANCELED
                    && existing.getDoctorId().equals(doctorId)
                    && existing.overlapsWith(startTime, durationMinutes)) {
                throw new IllegalArgumentException("Booking conflict: The doctor already has an overlapping appointment.");
            }
        }
        for (Appointment existing : appointments) {
            if (existing.getStatus() != AppointmentStatus.CANCELED
                    && existing.getPatientId().equals(patientId)
                    && existing.overlapsWith(startTime, durationMinutes)) {
                throw new IllegalArgumentException("Booking conflict: The patient already has an overlapping appointment.");
            }
        }

        appointments.add(new Appointment(nextAppointmentId(), patientId, doctorId,
                startTime, durationMinutes, AppointmentStatus.SCHEDULED, notes));
        storage.saveAppointments(appointments);
    }

    public void updateAppointment(String appointmentId, String doctorId, LocalDateTime newStartTime,
                                  AppointmentStatus newStatus, String notes) {
        if (currentUser == null || currentUser.getRole() != Role.PATIENT) {
            throw new SecurityException("Only a patient can change an appointment.");
        }
        Appointment target = appointments.stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appointment not found."));
        if (!target.getPatientId().equals(currentUser.getId())) {
            throw new SecurityException("Patients can only update their own appointments.");
        }
        if (target.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException("A completed or cancelled appointment cannot be changed.");
        }
        if (newStartTime == null || newStatus == null) {
            throw new IllegalArgumentException("Appointment date, time and status are required.");
        }
        validatePatientAndDoctor(target.getPatientId(), doctorId);
        if (newStatus == AppointmentStatus.COMPLETED || newStatus == AppointmentStatus.NO_SHOW) {
            throw new SecurityException("Only the doctor can close an appointment.");
        }

        int durationMinutes = target.getDurationMinutes();
        if (newStatus != AppointmentStatus.CANCELED) {
            if (!newStartTime.isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException("Appointment time must be in the future.");
            }
            if (!isInsideCurrentWeek(newStartTime.toLocalDate())) {
                throw new IllegalStateException("Appointments can only be booked inside the current week.");
            }
            AvailabilitySlot slot = findPublishedSlot(doctorId, newStartTime.toLocalDate(), newStartTime.toLocalTime())
                    .orElseThrow(() -> new IllegalStateException("This doctor has not published that time slot."));
            if (!isInsideCurrentWeek(slot.getDate())) {
                throw new IllegalStateException("Appointments can only be booked inside the current week.");
            }
            if (isSlotOccupied(slot, appointmentId)) {
                throw new IllegalStateException("That slot has just been taken. Choose another time.");
            }
            durationMinutes = slot.getDurationMinutes();

            for (Appointment existing : appointments) {
                if (!existing.getId().equals(appointmentId)
                        && existing.getStatus() != AppointmentStatus.CANCELED
                        && existing.getDoctorId().equals(doctorId)
                        && existing.overlapsWith(newStartTime, durationMinutes)) {
                    throw new IllegalArgumentException("Update conflict: The doctor has another appointment at this time.");
                }
            }
            for (Appointment existing : appointments) {
                if (!existing.getId().equals(appointmentId)
                        && existing.getStatus() != AppointmentStatus.CANCELED
                        && existing.getPatientId().equals(target.getPatientId())
                        && existing.overlapsWith(newStartTime, durationMinutes)) {
                    throw new IllegalArgumentException("Update conflict: The patient has another appointment at this time.");
                }
            }
        }

        if (newStatus == AppointmentStatus.CANCELED
                && !LocalDateTime.now().isBefore(target.getStartTime())) {
            throw new IllegalStateException("An appointment can only be cancelled before its start time.");
        }

        target.setDoctorId(doctorId);
        target.setStartTime(newStartTime);
        target.setDurationMinutes(durationMinutes);
        target.setStatus(newStatus);
        target.setNotes(notes == null ? "" : notes);
        storage.saveAppointments(appointments);
    }

    public void cancelAppointment(String appointmentId) {
        if (currentUser == null || currentUser.getRole() != Role.PATIENT) {
            throw new SecurityException("Only a patient can manage appointments.");
        }
        Appointment target = appointments.stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appointment not found."));
        if (!target.getPatientId().equals(currentUser.getId())) {
            throw new SecurityException("Patients can only cancel their own appointments.");
        }
        if (target.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException("Only a scheduled appointment can be cancelled.");
        }
        if (!LocalDateTime.now().isBefore(target.getStartTime())) {
            throw new IllegalStateException("An appointment can only be cancelled before its start time.");
        }
        target.setStatus(AppointmentStatus.CANCELED);
        storage.saveAppointments(appointments);
    }

    // --- Doctor closing actions: the only appointment writes a doctor has ---
    // How long after an appointment's start time the doctor may close it.
    // Change these two numbers only; the checks below read them.
    public static final int COMPLETE_AFTER_MINUTES = 10;
    public static final int NO_SHOW_AFTER_MINUTES = 15;

    public void completeAppointment(String appointmentId) {
        closeOwnAppointment(appointmentId, AppointmentStatus.COMPLETED, COMPLETE_AFTER_MINUTES, "completed");
    }

    public void markAppointmentNoShow(String appointmentId) {
        closeOwnAppointment(appointmentId, AppointmentStatus.NO_SHOW, NO_SHOW_AFTER_MINUTES, "marked no-show");
    }

    private void closeOwnAppointment(String appointmentId, AppointmentStatus targetStatus,
                                     int minutesAfterStart, String action) {
        if (currentUser == null || currentUser.getRole() != Role.DOCTOR) {
            throw new SecurityException("Only the doctor can close an appointment.");
        }
        Appointment target = appointments.stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appointment not found."));
        if (!target.getDoctorId().equals(currentUser.getId())) {
            throw new SecurityException("Doctors can only close their own appointments.");
        }
        if (target.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("This appointment is already completed.");
        }
        if (target.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new IllegalStateException("This appointment is already marked no-show.");
        }
        if (target.getStatus() == AppointmentStatus.CANCELED) {
            throw new IllegalStateException("A cancelled appointment cannot be closed.");
        }
        LocalDateTime earliest = target.getStartTime().plusMinutes(minutesAfterStart);
        if (LocalDateTime.now().isBefore(earliest)) {
            throw new IllegalStateException("This appointment can be " + action + " from "
                    + earliest.toLocalTime().withSecond(0).withNano(0) + ".");
        }
        target.setStatus(targetStatus);
        storage.saveAppointments(appointments);
    }

    public void deleteAppointment(String appointmentId) {
        if (currentUser == null || currentUser.getRole() != Role.PATIENT) {
            throw new SecurityException("Only a patient can manage appointments.");
        }
        Appointment target = appointments.stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Appointment not found."));
        if (!target.getPatientId().equals(currentUser.getId())) {
            throw new SecurityException("Patients can only delete their own appointments.");
        }
        appointments.remove(target);
        storage.saveAppointments(appointments);
    }

    // --- Doctor Availability Module (the only write a doctor has) ---
    public void addAvailabilitySlot(LocalDate date, LocalTime time) {
        if (currentUser == null || currentUser.getRole() != Role.DOCTOR) {
            throw new SecurityException("Only the doctor can manage his own availability.");
        }
        if (date == null || time == null) {
            throw new IllegalArgumentException("Slot date and time are required.");
        }
        if (!isInsideCurrentWeek(date)) {
            throw new IllegalArgumentException("Slots can only be published for the current week.");
        }
        if (!LocalDateTime.of(date, time).isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Slot time must be in the future.");
        }
        if (time.getMinute() % AvailabilitySlot.SLOT_MINUTES != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new IllegalArgumentException("Slots must start on the " + AvailabilitySlot.SLOT_MINUTES + " minute grid, for example 10:00 or 10:30.");
        }
        if (time.isBefore(AvailabilitySlot.DAY_START)
                || time.plusMinutes(AvailabilitySlot.SLOT_MINUTES).isAfter(AvailabilitySlot.DAY_END)) {
            throw new IllegalArgumentException("Slots must be inside " + AvailabilitySlot.DAY_START + " and " + AvailabilitySlot.DAY_END + ".");
        }
        for (AvailabilitySlot s : availability) {
            if (s.getDoctorId().equals(currentUser.getId())
                    && s.getDate().equals(date) && s.getTime().equals(time)) {
                throw new IllegalArgumentException("You have already published that slot.");
            }
        }
        availability.add(new AvailabilitySlot(nextSlotId(), currentUser.getId(), date, time, AvailabilitySlot.SLOT_MINUTES));
        storage.saveAvailability(availability);
    }

    public void removeAvailabilitySlot(String slotId) {
        if (currentUser == null || currentUser.getRole() != Role.DOCTOR) {
            throw new SecurityException("Only the doctor can manage his own availability.");
        }
        AvailabilitySlot target = availability.stream()
                .filter(s -> s.getId().equals(slotId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Availability slot not found."));
        if (!target.getDoctorId().equals(currentUser.getId())) {
            throw new SecurityException("You can only remove your own slots.");
        }
        if (isSlotOccupied(target, null)) {
            throw new IllegalStateException("This slot has a booked appointment. Cancel or delete the appointment first.");
        }
        availability.remove(target);
        storage.saveAvailability(availability);
    }

    public void updateAvailabilitySlot(String slotId, LocalDate date, LocalTime time) {
        if (currentUser == null || currentUser.getRole() != Role.DOCTOR) {
            throw new SecurityException("Only the doctor can manage his own availability.");
        }
        AvailabilitySlot target = availability.stream()
                .filter(s -> s.getId().equals(slotId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Availability slot not found."));
        if (!target.getDoctorId().equals(currentUser.getId())) {
            throw new SecurityException("You can only change your own slots.");
        }
        if (date == null || time == null) {
            throw new IllegalArgumentException("Slot date and time are required.");
        }
        if (!isInsideCurrentWeek(date)) {
            throw new IllegalArgumentException("Slots can only be moved inside the current week.");
        }
        if (!LocalDateTime.of(date, time).isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Slot time must be in the future.");
        }
        if (time.getMinute() % AvailabilitySlot.SLOT_MINUTES != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new IllegalArgumentException("Slots must start on the " + AvailabilitySlot.SLOT_MINUTES + " minute grid, for example 10:00 or 10:30.");
        }
        if (time.isBefore(AvailabilitySlot.DAY_START)
                || time.plusMinutes(AvailabilitySlot.SLOT_MINUTES).isAfter(AvailabilitySlot.DAY_END)) {
            throw new IllegalArgumentException("Slots must be inside " + AvailabilitySlot.DAY_START + " and " + AvailabilitySlot.DAY_END + ".");
        }
        if (isSlotOccupied(target, null)) {
            throw new IllegalStateException("This slot has a booked appointment. Cancel or delete the appointment first.");
        }
        for (AvailabilitySlot s : availability) {
            if (!s.getId().equals(target.getId())
                    && s.getDoctorId().equals(currentUser.getId())
                    && s.getDate().equals(date) && s.getTime().equals(time)) {
                throw new IllegalArgumentException("You have already published that slot.");
            }
        }
        availability.remove(target);
        availability.add(new AvailabilitySlot(target.getId(), currentUser.getId(), date, time, AvailabilitySlot.SLOT_MINUTES));
        storage.saveAvailability(availability);
    }

    public List<AvailabilitySlot> getMyAvailability() {
        if (currentUser == null || currentUser.getRole() != Role.DOCTOR) {
            throw new SecurityException("Only the doctor can manage his own availability.");
        }
        return availability.stream()
                .filter(s -> s.getDoctorId().equals(currentUser.getId()))
                .sorted(Comparator.comparing(AvailabilitySlot::getDate).thenComparing(AvailabilitySlot::getTime))
                .collect(Collectors.toList());
    }

    public List<AvailabilitySlot> getOpenSlots(LocalDate date, String excludeAppointmentId) {
        if (date == null) return Collections.emptyList();
        return availability.stream()
                .filter(s -> s.getDate().equals(date))
                .filter(s -> !isInThePast(s))
                .filter(s -> findUserById(s.getDoctorId()).filter(u -> u instanceof Doctor).isPresent())
                .filter(s -> !isSlotOccupied(s, excludeAppointmentId))
                .sorted(Comparator.comparing(AvailabilitySlot::getTime))
                .collect(Collectors.toList());
    }

    public List<Doctor> getAvailableDoctors(LocalDate date, LocalTime time, String excludeAppointmentId) {
        if (date == null || time == null) return Collections.emptyList();
        Set<String> doctorIds = new LinkedHashSet<>();
        for (AvailabilitySlot s : availability) {
            if (s.getDate().equals(date) && s.getTime().equals(time)
                    && !isInThePast(s) && !isSlotOccupied(s, excludeAppointmentId)) {
                doctorIds.add(s.getDoctorId());
            }
        }
        List<Doctor> result = new ArrayList<>();
        for (String id : doctorIds) {
            findUserById(id).filter(u -> u instanceof Doctor).ifPresent(u -> result.add((Doctor) u));
        }
        result.sort(Comparator.comparing(User::getFullName));
        return result;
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
        if (!findUserById(patientId).filter(u -> u instanceof Patient).isPresent()) {
            throw new NoSuchElementException("Patient not found.");
        }
        if (visitDate == null || symptoms == null || symptoms.trim().isEmpty() || diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new IllegalArgumentException("Symptoms and diagnosis are required.");
        }

        int next = medicalRecords.stream()
                .map(r -> r.getRecordId().split("-"))
                .filter(p -> p.length > 1 && p[1].matches("\\d+"))
                .mapToInt(p -> Integer.parseInt(p[1]))
                .max().orElse(0) + 1;
        String id = "REC-" + next + "-" + (System.currentTimeMillis() % 1000);
        medicalRecords.add(new MedicalRecord(id, patientId, currentUser.getId(), visitDate, symptoms.trim(), diagnosis.trim()));
        storage.saveMedicalRecords(medicalRecords);
    }

    public void deleteMedicalRecord(String recordId) {
        if (currentUser == null || !currentUser.canCreateOrEditMedicalRecords()) {
            throw new SecurityException("Access Denied: Only doctors can delete medical records.");
        }
        MedicalRecord target = medicalRecords.stream()
                .filter(r -> r.getRecordId().equals(recordId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Medical record not found."));
        if (!target.getDoctorId().equals(currentUser.getId())) {
            throw new SecurityException("Doctors can only delete medical records they created during their consultations.");
        }
        medicalRecords.remove(target);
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
    public List<Appointment> generateAppointmentReport(LocalDate from, LocalDate to, String doctorIdFilter, AppointmentStatus statusFilter) {
        requireAdmin();
        return appointments.stream()
                .filter(a -> from == null || !a.getStartTime().toLocalDate().isBefore(from))
                .filter(a -> to == null || !a.getStartTime().toLocalDate().isAfter(to))
                .filter(a -> doctorIdFilter == null || doctorIdFilter.isEmpty() || a.getDoctorId().equals(doctorIdFilter))
                .filter(a -> statusFilter == null || a.getStatus() == statusFilter)
                .collect(Collectors.toList());
    }

    public List<Appointment> generateDoctorOwnReport(LocalDate from, LocalDate to) {
        if (currentUser == null || currentUser.getRole() != Role.DOCTOR) {
            throw new SecurityException("Only a doctor can generate this report.");
        }
        return appointments.stream()
                .filter(a -> a.getDoctorId().equals(currentUser.getId()))
                .filter(a -> from == null || !a.getStartTime().toLocalDate().isBefore(from))
                .filter(a -> to == null || !a.getStartTime().toLocalDate().isAfter(to))
                .sorted(Comparator.comparing(Appointment::getStartTime))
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
    // Department display name for every role; no admin guard needed.
    public String getDepartmentName(String departmentId) {
        if (departmentId == null || departmentId.trim().isEmpty()) return "Unassigned";
        for (Department d : departments) if (d.getId().equals(departmentId)) return d.getName();
        return "Unknown department";
    }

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
        if (!findUserById(patientId).filter(u -> u instanceof Patient).isPresent()) {
            throw new NoSuchElementException("Selected patient is invalid.");
        }
        if (!findUserById(doctorId).filter(u -> u instanceof Doctor).isPresent()) {
            throw new NoSuchElementException("Selected doctor is invalid.");
        }
    }

    // True when a slot with this doctor/date/time is already published.
    private boolean isSlotTaken(LocalDate date, LocalTime time, String doctorId) {
        for (AvailabilitySlot s : availability) {
            if (s.getDoctorId().equals(doctorId) && s.getDate().equals(date) && s.getTime().equals(time)) return true;
        }
        return false;
    }

    private boolean isInThePast(AvailabilitySlot slot) {
        return !slot.getStartDateTime().isAfter(LocalDateTime.now());
    }

    // The current week is the Monday-to-Sunday week that contains today.
    private boolean isInsideCurrentWeek(LocalDate date) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);
        return !date.isBefore(weekStart) && !date.isAfter(weekEnd);
    }

    private Optional<AvailabilitySlot> findPublishedSlot(String doctorId, LocalDate date, LocalTime time) {
        return availability.stream()
                .filter(s -> s.getDoctorId().equals(doctorId)
                        && s.getDate().equals(date)
                        && s.getTime().equals(time))
                .findFirst();
    }

    // A slot is occupied when a non-cancelled appointment overlaps it for the same doctor.
    private boolean isSlotOccupied(AvailabilitySlot slot, String excludeAppointmentId) {
        for (Appointment a : appointments) {
            if (a.getStatus() == AppointmentStatus.CANCELED) continue;
            if (excludeAppointmentId != null && a.getId().equals(excludeAppointmentId)) continue;
            if (a.getDoctorId().equals(slot.getDoctorId())
                    && a.overlapsWith(slot.getStartDateTime(), slot.getDurationMinutes())) {
                return true;
            }
        }
        return false;
    }

    private String nextAppointmentId() {
        int max = 0;
        for (Appointment a : appointments) {
            String[] parts = a.getId().split("-");
            if (parts.length >= 2) {
                try { max = Math.max(max, Integer.parseInt(parts[1])); } catch (NumberFormatException ignored) {}
            }
        }
        return "APT-" + (max + 1);
    }

    private String nextSlotId() {
        int max = 0;
        for (AvailabilitySlot s : availability) {
            String[] parts = s.getId().split("-");
            if (parts.length >= 2) {
                try { max = Math.max(max, Integer.parseInt(parts[1])); } catch (NumberFormatException ignored) {}
            }
        }
        return "SLOT-" + (max + 1);
    }
}
