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

    public static void main(String[] args) throws Exception {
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

        // Closing statuses survive a restart and are visible to patient and admin.
        java.nio.file.Path f = java.nio.file.Paths.get("data", "appointments.txt");
        List<String> rows = new ArrayList<>(java.nio.file.Files.readAllLines(f));
        LocalDateTime past = LocalDateTime.now().minusMinutes(20);
        rows.add("APT-P1;PAT-2;" + keptAfter.getDoctorId() + ";" + past.toLocalDate() + ";" + past.toLocalTime() + ";SCHEDULED");
        rows.add("APT-P2;PAT-2;" + keptAfter.getDoctorId() + ";" + past.plusMinutes(1).toLocalDate() + ";" + past.plusMinutes(1).toLocalTime() + ";SCHEDULED");
        java.nio.file.Files.write(f, rows);
        HospitalService s2 = new HospitalService();
        s2.login("dr.ali", "1234");
        String docId = keptAfter.getDoctorId();
        if (!"DOC-1".equals(docId)) { s2.logout(); s2.login("dr.mona", "1234"); }
        s2.completeAppointment("APT-P1");
        s2.markAppointmentNoShow("APT-P2");
        s2.logout();

        HospitalService s3 = new HospitalService();
        s3.login("admin", "1234");
        check(s3.getVisibleAppointments().stream().anyMatch(a -> a.getId().equals("APT-P1") && a.getStatus() == AppointmentStatus.COMPLETED),
                "COMPLETED not visible to admin after restart");
        check(s3.getVisibleAppointments().stream().anyMatch(a -> a.getId().equals("APT-P2") && a.getStatus() == AppointmentStatus.NO_SHOW),
                "NO_SHOW not visible to admin after restart");
        s3.logout();
        s3.login("pat2", "1234");
        check(s3.getVisibleAppointments().stream().anyMatch(a -> a.getId().equals("APT-P1") && a.getStatus() == AppointmentStatus.COMPLETED),
                "COMPLETED not visible to patient after restart");
        s3.deleteAppointment("APT-P1");
        s3.deleteAppointment("APT-P2");

        System.out.println("PASS: User edit, booking, cancellation, deletion and closed statuses all survive a restart.");
    }
}
