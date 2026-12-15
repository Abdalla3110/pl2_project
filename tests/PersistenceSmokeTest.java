import model.*;
import service.HospitalService;
import java.time.*;
import java.util.*;

public class PersistenceSmokeTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    private static LocalDate weekEnd() {
        return LocalDate.now().with(DayOfWeek.MONDAY).plusDays(6);
    }

    // Book the first open slot that succeeds; returns the new appointment.
    private static Appointment bookFirstOpen(HospitalService s, String patientId, String notes) {
        LocalDate today = LocalDate.now();
        for (LocalDate d = today; !d.isAfter(weekEnd()); d = d.plusDays(1)) {
            for (AvailabilitySlot slot : s.getOpenSlots(d, null)) {
                try {
                    s.bookAppointment(patientId, slot.getDoctorId(), slot.getStartDateTime(), notes);
                    return s.getVisibleAppointments().stream()
                            .filter(a -> a.getNotes().equals(notes))
                            .reduce((first, second) -> second)
                            .orElseThrow(() -> new AssertionError("booked appointment not found"));
                } catch (RuntimeException ignored) {
                    // slot blocked by an overlap for this patient; try the next one
                }
            }
        }
        throw new AssertionError("No bookable slot found inside the current week.");
    }

    public static void main(String[] args) {
        HospitalService service = new HospitalService();

        // Admin edits a user.
        service.login("admin", "1234");
        service.updateUser("PAT-2", "pat2", "1234", "Nourhan Khaled Updated", "01000000006",
                "", "30", "B+");
        service.logout();

        // Patient books three appointments: one kept, one cancelled, one deleted.
        service.login("pat2", "1234");
        Appointment kept = bookFirstOpen(service, "PAT-2", "persist-kept");
        Appointment cancelled = bookFirstOpen(service, "PAT-2", "persist-cancelled");
        Appointment deleted = bookFirstOpen(service, "PAT-2", "persist-deleted");
        check(kept.getDurationMinutes() > 0, "booked appointment has no duration");
        service.cancelAppointment(cancelled.getId());
        service.deleteAppointment(deleted.getId());
        service.logout();

        // Fresh service on the same data directory must see every change.
        HospitalService reloaded = new HospitalService();
        reloaded.login("admin", "1234");
        User pat2 = reloaded.findUserById("PAT-2").orElseThrow(() -> new AssertionError("PAT-2 missing"));
        check("Nourhan Khaled Updated".equals(pat2.getFullName()), "user edit not persisted");
        check(pat2 instanceof Patient && ((Patient) pat2).getBloodType().equals("B+"),
                "patient blood type not persisted");
        service = reloaded;
        service.logout();
        service.login("pat2", "1234");

        List<Appointment> visible = service.getVisibleAppointments();
        Appointment keptAfter = visible.stream()
                .filter(a -> a.getId().equals(kept.getId())).findFirst()
                .orElseThrow(() -> new AssertionError("booked appointment lost after reload"));
        check("persist-kept".equals(keptAfter.getNotes()), "appointment notes not persisted");
        check(keptAfter.getDurationMinutes() == kept.getDurationMinutes(), "appointment duration changed");
        Appointment cancelledAfter = visible.stream()
                .filter(a -> a.getId().equals(cancelled.getId())).findFirst()
                .orElseThrow(() -> new AssertionError("cancelled appointment lost after reload"));
        check(cancelledAfter.getStatus() == AppointmentStatus.CANCELED, "cancel not persisted");
        check(visible.stream().noneMatch(a -> a.getId().equals(deleted.getId())),
                "deleted appointment came back after reload");

        System.out.println("PASS: User edit, booking, cancellation and deletion all survive a restart.");
    }
}
