package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class AvailabilitySlot {
    private final String id;
    private final String doctorId;
    private final LocalDate date;
    private final LocalTime time;
    private final int durationMinutes;

    public AvailabilitySlot(String id, String doctorId, LocalDate date, LocalTime time, int durationMinutes) {
        this.id = id;
        this.doctorId = doctorId;
        this.date = date;
        this.time = time;
        this.durationMinutes = durationMinutes;
    }

    public String getId() {
        return id;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(date, time);
    }

    public String toFileLine() {
        return escape(id) + ";" + escape(doctorId) + ";" + date + ";" + time.withSecond(0).withNano(0) + ";" + durationMinutes;
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace(";", ",").replace("|", "/").replace("\n", " ").replace("\r", " ");
    }
}
