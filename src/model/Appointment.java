package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Appointment {
    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private String id;
    private String patientId;
    private String doctorId;
    private LocalDateTime startTime;
    private int durationMinutes;
    private AppointmentStatus status;
    private String notes;

    public Appointment(String id, String patientId, String doctorId, LocalDateTime startTime,
                       int durationMinutes, AppointmentStatus status, String notes) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.startTime = startTime;
        this.durationMinutes = durationMinutes;
        this.status = status;
        this.notes = notes == null ? "" : notes;
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public LocalDateTime getEndTime() {
        return startTime.plusMinutes(durationMinutes);
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean overlapsWith(LocalDateTime otherStart, int otherDuration) {
        if (this.status == AppointmentStatus.CANCELED) {
            return false;
        }
        LocalDateTime otherEnd = otherStart.plusMinutes(otherDuration);
        return this.startTime.isBefore(otherEnd) && otherStart.isBefore(this.getEndTime());
    }

    public String toFileLine() {
        return escape(id) + ";" + escape(patientId) + ";" + escape(doctorId) + ";" +
               startTime.toLocalDate() + ";" + startTime.toLocalTime().withSecond(0).withNano(0) + ";" + status.name();
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace(";", ",").replace("|", "/").replace("\n", " ");
    }
}
