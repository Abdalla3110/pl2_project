import model.*;
import service.HospitalService;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class AppointmentAuthorizationSmokeTest {
    public static void main(String[] args) {
        HospitalService service = new HospitalService();
        LocalDateTime slot = LocalDate.now().plusDays(30).atTime(14, 0);

        service.login("pat1", "1234");
        service.bookAppointment("PAT-1", "DOC-1", slot, 30, "Patient self-booking");
        Appointment booked = service.getVisibleAppointments().stream()
                .filter(a -> a.getStartTime().equals(slot)).findFirst()
                .orElseThrow(() -> new AssertionError("Patient self-booking was not saved."));

        boolean blockedOtherPatient = false;
        try { service.bookAppointment("PAT-2", "DOC-1", slot.plusHours(1), 30, "Not allowed"); }
        catch (SecurityException expected) { blockedOtherPatient = true; }
        if (!blockedOtherPatient) throw new AssertionError("Patient booked for another patient.");

        boolean blockedComplete = false;
        try { service.updateAppointment(booked.getId(), "DOC-1", slot, 30, AppointmentStatus.COMPLETED, ""); }
        catch (SecurityException expected) { blockedComplete = true; }
        if (!blockedComplete) throw new AssertionError("Patient changed appointment to completed.");

        service.cancelAppointment(booked.getId());
        service.bookAppointment("PAT-1", "DOC-1", slot, 30, "Reuse canceled slot");

        service.logout();
        service.login("dr.ali", "1234");
        service.bookAppointment("PAT-2", "DOC-1", slot.plusHours(2), 30, "Doctor booking for patient");

        System.out.println("PASS: Patient self-booking, patient scope restrictions, cancellation, canceled-slot reuse, and doctor booking.");
    }
}
