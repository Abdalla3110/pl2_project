package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class AvailabilitySlot {
    // Every slot, and therefore every appointment, is this long.
    // Change this one number and the grid, the generated slots and the appointment length all follow.
    public static final int SLOT_MINUTES = 30;

    // The publishable window of a day. A block must start inside it and end inside it.
    public static final LocalTime DAY_START = LocalTime.of(8, 0);
    public static final LocalTime DAY_END = LocalTime.of(18, 0);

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
