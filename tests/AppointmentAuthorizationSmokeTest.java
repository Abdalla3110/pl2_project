import model.*;
import service.HospitalService;
import java.time.*;
import java.util.*;

public class AppointmentAuthorizationSmokeTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static void expect(Class<? extends Exception> type, String msg, Runnable r) {
        try { r.run(); }
        catch (Exception e) {
            if (type.isInstance(e)) return;
            throw new AssertionError(msg + " -> wrong exception: " + e);
        }
        throw new AssertionError(msg + " -> no exception thrown");
    }

    // Book the first open slot that succeeds for this patient; returns the new appointment.
    private static Appointment bookAnyOpenSlot(HospitalService s, String patientId, String notes) {
        LocalDate today = LocalDate.now();
        LocalDate weekEnd = today.with(DayOfWeek.MONDAY).plusDays(6);
        for (LocalDate d = today; !d.isAfter(weekEnd); d = d.plusDays(1)) {
            for (AvailabilitySlot slot : s.getOpenSlots(d, null)) {
                try {
                    s.bookAppointment(patientId, slot.getDoctorId(), slot.getStartDateTime(), notes);
                    return s.getVisibleAppointments().stream()
                            .filter(a -> a.getNotes().equals(notes))
                            .reduce((first, second) -> second)
                            .orElseThrow(() -> new AssertionError("booked appointment not found"));
                } catch (RuntimeException ignored) {
                    // blocked by an overlap for this patient; try the next slot
                }
            }
        }
        throw new AssertionError("No bookable slot found inside the current week.");
    }

    // Latest future half-hour inside the current week, so seeded slots and APT-1 never collide.
    private static LocalDateTime latestFutureTime() {
        LocalDate today = LocalDate.now();
        LocalDate weekEnd = today.with(DayOfWeek.MONDAY).plusDays(6);
        for (LocalDate d = weekEnd; !d.isBefore(today); d = d.minusDays(1)) {
            for (int minute = 24 * 60 - 30; minute >= 0; minute -= 30) {
                LocalDateTime dt = LocalDateTime.of(d, LocalTime.of(minute / 60, minute % 60));
                if (dt.isAfter(LocalDateTime.now().plusMinutes(30))) return dt;
            }
        }
        throw new AssertionError("No future time left inside the current week.");
    }

    public static void main(String[] args) {
        HospitalService service = new HospitalService();
        LocalDateTime base = latestFutureTime();
        LocalDate date = base.toLocalDate();
        LocalTime t1 = base.toLocalTime();
        LocalTime t2 = base.toLocalTime().plusMinutes(15);

        // Both doctors publish overlapping slots so patient-overlap can be tested.
        service.login("dr.ali", "1234");
        service.addAvailabilitySlot(date, t1, 30);
        service.addAvailabilitySlot(date, t2, 30);
        service.logout();
        service.login("dr.mona", "1234");
        service.addAvailabilitySlot(date, t1, 30);
        service.addAvailabilitySlot(date, t2, 30);
        service.logout();

        // Doctor and admin may not book.
        service.login("dr.ali", "1234");
        expect(SecurityException.class, "doctor booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", base, "no"));
        service.logout();
        service.login("admin", "1234");
        expect(SecurityException.class, "admin booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", base, "no"));
        service.logout();

        // Patient books a real published slot.
        service.login("pat2", "1234");
        service.bookAppointment("PAT-2", "DOC-1", base, "Patient self-booking");
        Appointment booked = service.getVisibleAppointments().stream()
                .filter(a -> a.getStartTime().equals(base)).findFirst()
                .orElseThrow(() -> new AssertionError("Patient self-booking was not saved."));
        check(booked.getDurationMinutes() == 30, "duration must come from the slot");
        check(booked.getNotes().equals("Patient self-booking"), "notes not saved");

        // Same patient overlapping with a different doctor is rejected.
        expect(IllegalArgumentException.class, "patient double-booking",
                () -> service.bookAppointment("PAT-2", "DOC-2", LocalDateTime.of(date, t2), "overlap"));
        // Booking for another patient is rejected.
        expect(SecurityException.class, "patient booking for someone else",
                () -> service.bookAppointment("PAT-1", "DOC-1", base.plusDays(1), "no"));
        // Past date rejected.
        expect(IllegalArgumentException.class, "past booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", LocalDateTime.now().minusDays(1), "no"));
        // Unpublished slot rejected: find a future time this week with no open slot.
        LocalDateTime unpublished = null;
        for (int off = 7; off < 24 * 60; off += 2) {
            LocalDateTime c = base.plusMinutes(off);
            if (!c.toLocalDate().equals(date)) break;
            boolean published = service.getOpenSlots(date, null).stream()
                    .anyMatch(s -> s.getTime().equals(c.toLocalTime()));
            if (!published) { unpublished = c; break; }
        }
        check(unpublished != null, "no unpublished time found inside the week");
        final LocalDateTime unpublishedFinal = unpublished;
        expect(IllegalStateException.class, "unpublished slot",
                () -> service.bookAppointment("PAT-2", "DOC-1", unpublishedFinal, "no"));
        // Outside current week rejected.
        LocalDate outside = LocalDate.now().with(DayOfWeek.MONDAY).plusDays(7);
        expect(IllegalStateException.class, "outside week",
                () -> service.bookAppointment("PAT-2", "DOC-1", LocalDateTime.of(outside, LocalTime.of(10, 0)), "no"));

        // Patient can change the doctor on his own appointment.
        service.updateAppointment(booked.getId(), "DOC-2", booked.getStartTime(),
                AppointmentStatus.SCHEDULED, booked.getNotes());
        Appointment moved = service.getVisibleAppointments().stream()
                .filter(a -> a.getId().equals(booked.getId())).findFirst().orElseThrow();
        check(moved.getDoctorId().equals("DOC-2"), "doctor change failed");

        // SCHEDULED -> COMPLETED allowed; COMPLETED -> SCHEDULED rejected.
        service.updateAppointment(booked.getId(), "DOC-2", moved.getStartTime(),
                AppointmentStatus.COMPLETED, moved.getNotes());
        expect(IllegalStateException.class, "completed -> scheduled",
                () -> service.updateAppointment(booked.getId(), "DOC-2", moved.getStartTime(),
                        AppointmentStatus.SCHEDULED, ""));

        // Cancel a second appointment, then CANCELED -> SCHEDULED rejected.
        Appointment second = bookAnyOpenSlot(service, "PAT-2", "second");
        service.cancelAppointment(second.getId());
        expect(IllegalStateException.class, "canceled -> scheduled",
                () -> service.updateAppointment(second.getId(), "DOC-1", second.getStartTime(),
                        AppointmentStatus.SCHEDULED, ""));
        // Cancelling a non-scheduled appointment is rejected.
        expect(IllegalStateException.class, "cancel completed",
                () -> service.cancelAppointment(booked.getId()));

        // Delete removes it and it stays gone after a reload.
        service.deleteAppointment(booked.getId());
        check(service.getVisibleAppointments().stream().noneMatch(a -> a.getId().equals(booked.getId())),
                "deleted appointment still visible");
        HospitalService reloaded = new HospitalService();
        reloaded.login("pat2", "1234");
        check(reloaded.getVisibleAppointments().stream().noneMatch(a -> a.getId().equals(booked.getId())),
                "deleted appointment came back after reload");
        // Cancelled appointment survives reload as cancelled.
        Appointment secondReloaded = reloaded.getVisibleAppointments().stream()
                .filter(a -> a.getId().equals(second.getId())).findFirst().orElseThrow();
        check(secondReloaded.getStatus() == AppointmentStatus.CANCELED, "cancelled status lost after reload");

        System.out.println("PASS: Patient-only booking, slot rules, overlap rules, status transitions, doctor change, delete persistence.");
    }
}
