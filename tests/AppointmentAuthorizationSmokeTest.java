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

    private static Appointment bookAnyOpenSlot(HospitalService s, String patientId, String notes) {
        LocalDate today = LocalDate.now();
        LocalDate weekEnd = today.with(DayOfWeek.MONDAY).plusDays(6);
        for (LocalDate d = today; !d.isAfter(weekEnd); d = d.plusDays(1)) {
            for (AvailabilitySlot slot : s.getOpenSlots(d, null)) {
                try {
                    s.bookAppointment(patientId, slot.getDoctorId(), slot.getStartDateTime(), notes);
                    return s.getVisibleAppointments().stream()
                            .filter(a -> a.getNotes().equals(notes))
                            .reduce((f, s2) -> s2)
                            .orElseThrow(() -> new AssertionError("booked appointment not found"));
                } catch (RuntimeException ignored) { }
            }
        }
        throw new AssertionError("No bookable slot found inside the current week.");
    }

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

    public static void main(String[] args) throws Exception {
        HospitalService service = new HospitalService();
        LocalDateTime base = latestFutureTime();
        LocalDate date = base.toLocalDate();
        LocalTime t1 = base.toLocalTime();

        // Both doctors publish the same slot so patient-overlap can be tested.
        // test-run/data persists between runs, so step back until both accept it.
        LocalDateTime cand = base;
        while (true) {
            boolean aliOk = false, monaOk = false;
            service.login("dr.ali", "1234");
            try { service.addAvailabilitySlot(cand.toLocalDate(), cand.toLocalTime()); aliOk = true; } catch (Exception ignored) { }
            service.logout();
            service.login("dr.mona", "1234");
            try { service.addAvailabilitySlot(cand.toLocalDate(), cand.toLocalTime()); monaOk = true; } catch (Exception ignored) { }
            service.logout();
            if (aliOk && monaOk) break;
            cand = cand.minusMinutes(30);
        }
        date = cand.toLocalDate();
        t1 = cand.toLocalTime();

        service.login("dr.ali", "1234");
        expect(SecurityException.class, "doctor booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", base, "no"));
        service.logout();
        service.login("admin", "1234");
        expect(SecurityException.class, "admin booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", base, "no"));
        service.logout();

        service.login("pat2", "1234");
        service.bookAppointment("PAT-2", "DOC-1", base, "Patient self-booking");
        Appointment booked = service.getVisibleAppointments().stream()
                .filter(a -> a.getStartTime().equals(base)).findFirst()
                .orElseThrow(() -> new AssertionError("Patient self-booking was not saved."));
        check(booked.getDurationMinutes() == AvailabilitySlot.SLOT_MINUTES, "duration must come from the slot");

        // Same patient, same time, different doctor -> patient overlap rejected.
        expect(IllegalArgumentException.class, "patient double-booking",
                () -> service.bookAppointment("PAT-2", "DOC-2", base, "overlap"));
        expect(SecurityException.class, "patient booking for someone else",
                () -> service.bookAppointment("PAT-1", "DOC-1", base.plusDays(1), "no"));
        expect(IllegalArgumentException.class, "past booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", LocalDateTime.now().minusDays(1), "no"));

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
        LocalDate outside = LocalDate.now().with(DayOfWeek.MONDAY).plusDays(7);
        expect(IllegalStateException.class, "outside week",
                () -> service.bookAppointment("PAT-2", "DOC-1", LocalDateTime.of(outside, LocalTime.of(10, 0)), "no"));

        // Patient can change the doctor on his own appointment.
        service.updateAppointment(booked.getId(), "DOC-2", booked.getStartTime(),
                AppointmentStatus.SCHEDULED, booked.getNotes());
        Appointment moved = service.getVisibleAppointments().stream()
                .filter(a -> a.getId().equals(booked.getId())).findFirst().orElseThrow(NoSuchElementException::new);
        check(moved.getDoctorId().equals("DOC-2"), "doctor change failed");

        // Patient can no longer close an appointment.
        expect(SecurityException.class, "patient complete",
                () -> service.updateAppointment(booked.getId(), "DOC-2", moved.getStartTime(),
                        AppointmentStatus.COMPLETED, ""));
        expect(SecurityException.class, "patient no-show",
                () -> service.updateAppointment(booked.getId(), "DOC-2", moved.getStartTime(),
                        AppointmentStatus.NO_SHOW, ""));

        // Hand-write appointments at controlled times to test the closing thresholds.
        java.nio.file.Path f = java.nio.file.Paths.get("data", "appointments.txt");
        List<String> rows = new ArrayList<>(java.nio.file.Files.readAllLines(f));
        LocalDateTime now = LocalDateTime.now();
        String[][] seeds = {
            {"APT-T1", "minus9"}, {"APT-T2", "minus11"}, {"APT-T3", "minus14"}, {"APT-T4", "minus15"}
        };
        int[] offsets = {-9, -11, -14, -15};
        for (int i = 0; i < seeds.length; i++) {
            LocalDateTime st = now.plusMinutes(offsets[i]);
            rows.add(seeds[i][0] + ";PAT-2;DOC-1;" + st.toLocalDate() + ";" + st.toLocalTime() + ";SCHEDULED");
        }
        java.nio.file.Files.write(f, rows);
        service.reloadFromDisk();

        service.login("dr.ali", "1234");
        expect(IllegalStateException.class, "complete too early",
                () -> service.completeAppointment("APT-T1"));
        service.completeAppointment("APT-T2");
        expect(IllegalStateException.class, "complete twice",
                () -> service.completeAppointment("APT-T2"));
        expect(IllegalStateException.class, "no-show after complete",
                () -> service.markAppointmentNoShow("APT-T2"));
        expect(IllegalStateException.class, "no-show too early",
                () -> service.markAppointmentNoShow("APT-T3"));
        service.markAppointmentNoShow("APT-T4");
        expect(IllegalStateException.class, "complete after no-show",
                () -> service.completeAppointment("APT-T4"));
        service.logout();

        // Other roles cannot close.
        service.login("dr.mona", "1234");
        expect(SecurityException.class, "other doctor close",
                () -> service.completeAppointment("APT-T1"));
        service.logout();
        service.login("pat2", "1234");
        expect(SecurityException.class, "patient close",
                () -> service.completeAppointment("APT-T1"));
        expect(SecurityException.class, "patient no-show",
                () -> service.markAppointmentNoShow("APT-T1"));
        expect(IllegalStateException.class, "cancel completed",
                () -> service.cancelAppointment("APT-T2"));
        service.logout();
        service.login("admin", "1234");
        expect(SecurityException.class, "admin close",
                () -> service.completeAppointment("APT-T1"));
        service.logout();

        // Cancel window: future appointment cancellable, started one is not.
        service.login("pat2", "1234");
        rows = new ArrayList<>(java.nio.file.Files.readAllLines(f));
        LocalDateTime fut = now.plusMinutes(2);
        LocalDateTime past = now.minusMinutes(1);
        rows.add("APT-T5;PAT-2;DOC-2;" + fut.toLocalDate() + ";" + fut.toLocalTime() + ";SCHEDULED");
        rows.add("APT-T6;PAT-2;DOC-2;" + past.toLocalDate() + ";" + past.toLocalTime() + ";SCHEDULED");
        java.nio.file.Files.write(f, rows);
        service.reloadFromDisk();
        service.login("pat2", "1234");
        service.cancelAppointment("APT-T5");
        expect(IllegalStateException.class, "cancel after start",
                () -> service.cancelAppointment("APT-T6"));
        expect(IllegalStateException.class, "cancel via update after start",
                () -> service.updateAppointment("APT-T6", "DOC-2", past, AppointmentStatus.CANCELED, ""));

        // Clean up hand-written rows.
        service.login("pat2", "1234");
        for (String id : new String[]{"APT-T1","APT-T2","APT-T3","APT-T4","APT-T5","APT-T6"}) {
            try { service.deleteAppointment(id); } catch (Exception ignored) { }
        }
        service.deleteAppointment(booked.getId());

        HospitalService reloaded = new HospitalService();
        reloaded.login("pat2", "1234");
        check(reloaded.getVisibleAppointments().stream().noneMatch(a -> a.getId().equals(booked.getId())),
                "deleted appointment came back after reload");

        // A seeded/leftover COMPLETED visit cannot be closed or cancelled by anyone.
        // (Only present when the data dir was freshly seeded with the closed demo visit.)
        reloaded.login("dr.ali", "1234");
        Appointment seededClosed = reloaded.getVisibleAppointments().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).findFirst().orElse(null);
        if (seededClosed != null) {
            String closedId = seededClosed.getId();
            expect(SecurityException.class, "close completed appointment",
                    () -> reloaded.updateAppointment(closedId, seededClosed.getDoctorId(), seededClosed.getStartTime(),
                            AppointmentStatus.COMPLETED, ""));
            reloaded.login("pat2", "1234");
            expect(IllegalStateException.class, "cancel completed appointment",
                    () -> reloaded.cancelAppointment(closedId));
            reloaded.login("dr.ali", "1234");
        }

        System.out.println("PASS: Patient-only booking, slot rules, overlap rules, closing thresholds, cancel window, delete persistence.");
    }
}
