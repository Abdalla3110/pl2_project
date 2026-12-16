import model.*;
import service.HospitalService;
import java.time.*;
import java.util.*;

public class AvailabilitySmokeTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static void expect(Class<? extends Exception> type, String msg, Runnable r) {
        try { r.run(); }
        catch (Exception e) {
            if (type.isInstance(e)) return;
            throw new AssertionError(msg + " -> wrong exception: " + e);
        }
        throw new AssertionError(msg + " -> no exception thrown");
    }

    private static LocalDate weekEnd() {
        return LocalDate.now().with(DayOfWeek.MONDAY).plusDays(6);
    }

    // Latest future grid time inside the publishable day window and the current week.
    private static LocalDateTime latestFutureTime() {
        LocalDate today = LocalDate.now();
        for (LocalDate d = weekEnd(); !d.isBefore(today); d = d.minusDays(1)) {
            for (LocalTime t = AvailabilitySlot.DAY_END.minusMinutes(AvailabilitySlot.SLOT_MINUTES);
                    !t.isBefore(AvailabilitySlot.DAY_START); t = t.minusMinutes(AvailabilitySlot.SLOT_MINUTES)) {
                LocalDateTime dt = LocalDateTime.of(d, t);
                if (dt.isAfter(LocalDateTime.now().plusMinutes(30))) return dt;
            }
        }
        throw new AssertionError("No future time left inside the current week.");
    }

    public static void main(String[] args) throws Exception {
        HospitalService service = new HospitalService();
        service.login("dr.ali", "1234");

        // Seeded data: every slot inside the current week, APT-1 on a published block,
        // and one seeded COMPLETED visit on a published past block.
        LocalDate weekStart = LocalDate.now().with(DayOfWeek.MONDAY);
        for (AvailabilitySlot s : service.getMyAvailability()) {
            check(!s.getDate().isBefore(weekStart) && !s.getDate().isAfter(weekEnd()),
                    "seeded slot outside current week: " + s.getDate());
        }
        // Seeded data (fresh installs only): APT-1 on a published block and one
        // COMPLETED visit on a published past block. Skipped when data/ predates the seed.
        Appointment seededAppt = service.getVisibleAppointments().stream()
                .filter(a -> a.getId().equals("APT-1")).findFirst().orElse(null);
        if (seededAppt != null) {
            check(service.getMyAvailability().stream().anyMatch(s -> s.getStartDateTime().equals(seededAppt.getStartTime())),
                    "APT-1 is not on a published block");
        }
        Appointment seededClosed = service.getVisibleAppointments().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED
                        && service.getUserNameById(a.getPatientId()).contains("Nourhan"))
                .findFirst().orElse(null);
        if (seededClosed != null) {
            check(service.getMyAvailability().stream().anyMatch(s -> s.getStartDateTime().equals(seededClosed.getStartTime())),
                    "seeded COMPLETED visit is not on a published block");
            check(seededClosed.getStartTime().isBefore(LocalDateTime.now()),
                    "seeded COMPLETED visit is not in the past");
        }

        // Pick the latest future time this week that dr.ali has not already published.
        LocalDateTime candidate = latestFutureTime();
        boolean taken = true;
        while (taken) {
            taken = false;
            for (AvailabilitySlot s : service.getMyAvailability()) {
                if (s.getDate().equals(candidate.toLocalDate()) && s.getTime().equals(candidate.toLocalTime())) {
                    taken = true;
                    break;
                }
            }
            if (taken) {
                candidate = candidate.minusMinutes(AvailabilitySlot.SLOT_MINUTES);
                if (!candidate.isAfter(LocalDateTime.now().plusMinutes(30))) {
                    throw new AssertionError("No unpublished future time left inside the current week.");
                }
            }
        }
        final LocalDateTime slotTime = candidate;
        LocalDate slotDate = slotTime.toLocalDate();
        LocalTime slotClock = slotTime.toLocalTime();

        // Doctor publishes a slot inside the current week.
        service.addAvailabilitySlot(slotDate, slotClock);
        AvailabilitySlot mine = service.getMyAvailability().stream()
                .filter(s -> s.getDate().equals(slotDate) && s.getTime().equals(slotClock))
                .findFirst().orElseThrow(() -> new AssertionError("Published slot not listed."));

        // It survives a reload.
        HospitalService reloaded = new HospitalService();
        reloaded.login("dr.ali", "1234");
        check(reloaded.getMyAvailability().stream().anyMatch(s -> s.getId().equals(mine.getId())),
                "availability slot lost after reload");

        // Duplicate rejected.
        expect(IllegalArgumentException.class, "duplicate slot",
                () -> service.addAvailabilitySlot(slotDate, slotClock));
        // Outside current week rejected.
        expect(IllegalArgumentException.class, "slot outside week",
                () -> service.addAvailabilitySlot(weekEnd().plusDays(1), LocalTime.of(10, 0)));
        // Past slot rejected.
        expect(IllegalArgumentException.class, "past slot",
                () -> service.addAvailabilitySlot(LocalDate.now(), LocalTime.of(0, 0)));
        // Off-grid time rejected.
        expect(IllegalArgumentException.class, "off-grid slot",
                () -> service.addAvailabilitySlot(slotDate, LocalTime.of(10, 7)));

        // Other roles cannot add or remove slots.
        service.logout();
        service.login("pat1", "1234");
        expect(SecurityException.class, "patient add slot",
                () -> service.addAvailabilitySlot(slotDate, slotClock));
        expect(SecurityException.class, "patient list slots",
                () -> service.getMyAvailability());
        service.logout();
        service.login("admin", "1234");
        expect(SecurityException.class, "admin add slot",
                () -> service.addAvailabilitySlot(slotDate, slotClock));
        expect(SecurityException.class, "admin remove slot",
                () -> service.removeAvailabilitySlot(mine.getId()));
        service.logout();

        // Another doctor cannot remove dr.ali's slot.
        service.login("dr.mona", "1234");
        expect(SecurityException.class, "other doctor remove",
                () -> service.removeAvailabilitySlot(mine.getId()));
        service.logout();

        // Patient sees the slot as open, books it, and it disappears from open slots.
        service.login("pat1", "1234");
        check(service.getOpenSlots(slotDate, null).stream().anyMatch(s -> s.getId().equals(mine.getId())),
                "published slot not open for booking");
        service.bookAppointment("PAT-1", "DOC-1", slotTime, "availability test");
        check(service.getOpenSlots(slotDate, null).stream().noneMatch(s -> s.getId().equals(mine.getId())),
                "booked slot still open");
        check(service.getAvailableDoctors(slotDate, slotClock, null).stream().noneMatch(d -> d.getId().equals("DOC-1")),
                "booked doctor still listed as available");

        // A second patient cannot take the same slot.
        service.logout();
        service.login("pat2", "1234");
        expect(IllegalStateException.class, "slot taken by another patient",
                () -> service.bookAppointment("PAT-2", "DOC-1", slotTime, "double booking"));

        // Booking a slot that was never published is rejected.
        LocalDateTime unpublished = null;
        for (int off = 7; off < 24 * 60; off += 2) {
            LocalDateTime c = slotTime.plusMinutes(off);
            if (!c.toLocalDate().equals(slotDate)) break;
            boolean published = service.getOpenSlots(slotDate, null).stream()
                    .anyMatch(s -> s.getTime().equals(c.toLocalTime()));
            if (!published) { unpublished = c; break; }
        }
        check(unpublished != null, "no unpublished time found");
        final LocalDateTime unpublishedFinal = unpublished;
        expect(IllegalStateException.class, "unpublished booking",
                () -> service.bookAppointment("PAT-2", "DOC-1", unpublishedFinal, "no"));

        // Booking outside the current week is rejected.
        expect(IllegalStateException.class, "booking outside week",
                () -> service.bookAppointment("PAT-2", "DOC-1",
                        LocalDateTime.of(weekEnd().plusDays(1), LocalTime.of(10, 0)), "no"));

        // A booked slot cannot be removed by its doctor.
        service.logout();
        service.login("dr.ali", "1234");
        expect(IllegalStateException.class, "remove booked slot",
                () -> service.removeAvailabilitySlot(mine.getId()));

        // Free the slot again so later tests see it open: patient deletes the appointment.
        service.logout();
        service.login("pat1", "1234");
        String apptId = service.getVisibleAppointments().stream()
                .filter(a -> a.getStartTime().equals(slotTime)).findFirst()
                .orElseThrow(NoSuchElementException::new).getId();
        service.deleteAppointment(apptId);
        check(service.getOpenSlots(slotDate, null).stream().anyMatch(s -> s.getId().equals(mine.getId())),
                "slot did not reopen after appointment delete");

        // Removing the now-free slot works and stays gone after reload.
        service.logout();
        service.login("dr.ali", "1234");
        service.removeAvailabilitySlot(mine.getId());
        HospitalService reloaded2 = new HospitalService();
        reloaded2.login("dr.ali", "1234");
        check(reloaded2.getMyAvailability().stream().noneMatch(s -> s.getId().equals(mine.getId())),
                "removed slot came back after reload");

        // --- C5: updateAvailabilitySlot ---
        // Publish a fresh slot, then move it to another free grid time; id survives reload.
        LocalDateTime probe = latestFutureTime();
        while (true) {
            final LocalTime probeTime = probe.toLocalTime();
            final LocalDate probeDate = probe.toLocalDate();
            boolean probeTaken = service.getOpenSlots(probeDate, null).stream()
                    .anyMatch(s -> s.getTime().equals(probeTime));
            if (!probeTaken) break;
            probe = probe.plusMinutes(AvailabilitySlot.SLOT_MINUTES);
            if (probe.toLocalTime().plusMinutes(AvailabilitySlot.SLOT_MINUTES).isAfter(AvailabilitySlot.DAY_END)) {
                probe = LocalDateTime.of(probe.toLocalDate().plusDays(1), AvailabilitySlot.DAY_START);
            }
        }
        final LocalDate moveDate = probe.toLocalDate();
        final LocalTime moveTime = probe.toLocalTime();
        service.addAvailabilitySlot(moveDate, moveTime);
        AvailabilitySlot published = service.getMyAvailability().stream()
                .filter(s -> s.getDate().equals(moveDate) && s.getTime().equals(moveTime))
                .findFirst().orElseThrow(() -> new AssertionError("published slot missing"));
        String moveId = published.getId();

        // Off-grid, past, out-of-week and duplicate moves are refused.
        LocalTime offGridTry = moveTime.plusMinutes(15);
        if (offGridTry.plusMinutes(AvailabilitySlot.SLOT_MINUTES).isAfter(AvailabilitySlot.DAY_END)) offGridTry = moveTime.minusMinutes(15);
        final LocalTime offGrid = offGridTry;
        expect(IllegalArgumentException.class, "off-grid move",
                () -> service.updateAvailabilitySlot(moveId, moveDate, offGrid));
        expect(IllegalArgumentException.class, "past move",
                () -> service.updateAvailabilitySlot(moveId, LocalDate.now().minusDays(1), LocalTime.of(10, 0)));
        LocalDate outWeek = weekEnd().plusDays(1);
        expect(IllegalArgumentException.class, "out-of-week move",
                () -> service.updateAvailabilitySlot(moveId, outWeek, LocalTime.of(10, 0)));
        // Duplicate of another of his own slots.
        AvailabilitySlot other = service.getMyAvailability().stream()
                .filter(s -> !s.getId().equals(moveId)).findFirst()
                .orElseThrow(() -> new AssertionError("no second slot to duplicate"));
        expect(IllegalArgumentException.class, "duplicate move",
                () -> service.updateAvailabilitySlot(moveId, other.getDate(), other.getTime()));

        // Successful move keeps the id and survives reload.
        LocalTime newTime = moveTime.plusMinutes(AvailabilitySlot.SLOT_MINUTES);
        if (newTime.plusMinutes(AvailabilitySlot.SLOT_MINUTES).isAfter(AvailabilitySlot.DAY_END)) {
            newTime = moveTime.minusMinutes(AvailabilitySlot.SLOT_MINUTES);
        }
        service.updateAvailabilitySlot(moveId, moveDate, newTime);
        HospitalService reloaded3 = new HospitalService();
        reloaded3.login("dr.ali", "1234");
        AvailabilitySlot moved = reloaded3.getMyAvailability().stream()
                .filter(s -> s.getId().equals(moveId)).findFirst()
                .orElseThrow(() -> new AssertionError("moved slot missing after reload"));
        check(moved.getTime().equals(newTime) && moved.getDate().equals(moveDate),
                "moved slot has wrong date/time after reload");
        check(reloaded3.getMyAvailability().stream().noneMatch(s -> s.getTime().equals(moveTime) && s.getDate().equals(moveDate)),
                "old slot time still present after move");

        // Another doctor's slot and a patient call are refused.
        String otherDocSlot = reloaded3.getMyAvailability().stream()
                .filter(s -> !s.getDoctorId().equals("DOC-1")).map(AvailabilitySlot::getId).findFirst().orElse(null);
        service.logout();
        service.login("dr.mona", "1234");
        String aliSlotId = moved.getId();
        expect(SecurityException.class, "move another doctor's slot",
                () -> service.updateAvailabilitySlot(aliSlotId, moveDate, moveTime));
        service.logout();
        service.login("pat1", "1234");
        expect(SecurityException.class, "patient move slot",
                () -> service.updateAvailabilitySlot(aliSlotId, moveDate, moveTime));
        service.logout();
        service.login("dr.ali", "1234");
        service.removeAvailabilitySlot(aliSlotId);

        System.out.println("PASS: Weekly doctor availability publish/remove/update, role guards, booking against published slots.");
    }
}
