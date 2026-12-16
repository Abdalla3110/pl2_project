import model.*;
import service.HospitalService;
import java.time.*;
import java.util.*;

public class MedicalRecordSmokeTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static void expect(Class<? extends Exception> type, String msg, Runnable r) {
        try { r.run(); }
        catch (Exception e) {
            if (type.isInstance(e)) return;
            throw new AssertionError(msg + " -> wrong exception: " + e);
        }
        throw new AssertionError(msg + " -> no exception thrown");
    }

    public static void main(String[] args) throws Exception {
        HospitalService service = new HospitalService();
        service.login("dr.ali", "1234");

        // Doctor creates and deletes his own record.
        service.createMedicalRecord("PAT-1", LocalDate.now().minusDays(1), "fever", "flu");
        String recId = service.getVisibleMedicalRecords().stream()
                .filter(r -> r.getSymptoms().equals("fever"))
                .map(MedicalRecord::getRecordId).findFirst()
                .orElseThrow(() -> new AssertionError("created record not found"));
        service.deleteMedicalRecord(recId);
        check(service.getVisibleMedicalRecords().stream().noneMatch(r -> r.getRecordId().equals(recId)),
                "deleted record still visible");

        // Another doctor cannot delete it; neither can patient or admin.
        service.createMedicalRecord("PAT-1", LocalDate.now().minusDays(1), "cough", "cold");
        String rec2 = service.getVisibleMedicalRecords().stream()
                .filter(r -> r.getSymptoms().equals("cough"))
                .map(MedicalRecord::getRecordId).findFirst()
                .orElseThrow(() -> new AssertionError("second record not found"));
        service.logout();
        service.login("dr.mona", "1234");
        expect(SecurityException.class, "other doctor delete",
                () -> service.deleteMedicalRecord(rec2));
        service.logout();
        service.login("pat1", "1234");
        expect(SecurityException.class, "patient delete",
                () -> service.deleteMedicalRecord(rec2));
        service.logout();
        service.login("admin", "1234");
        expect(SecurityException.class, "admin delete",
                () -> service.deleteMedicalRecord(rec2));
        service.logout();
        service.login("dr.ali", "1234");
        check(service.getVisibleMedicalRecords().stream().anyMatch(r -> r.getRecordId().equals(rec2)),
                "record vanished after rejected deletes");

        // Create, delete, create -> distinct live ids.
        service.deleteMedicalRecord(rec2);
        service.createMedicalRecord("PAT-1", LocalDate.now().minusDays(2), "headache", "migraine");
        service.createMedicalRecord("PAT-1", LocalDate.now().minusDays(2), "backache", "strain");
        List<String> live = new ArrayList<>();
        for (MedicalRecord r : service.getVisibleMedicalRecords()) {
            if (r.getDoctorId().equals("DOC-1") && (r.getSymptoms().equals("headache") || r.getSymptoms().equals("backache"))) {
                live.add(r.getRecordId());
            }
        }
        check(live.size() == 2 && !live.get(0).equals(live.get(1)), "duplicate record ids after delete+create");
        for (MedicalRecord r : service.getVisibleMedicalRecords()) {
            if (r.getDoctorId().equals("DOC-1") && (r.getSymptoms().equals("headache") || r.getSymptoms().equals("backache"))) {
                service.deleteMedicalRecord(r.getRecordId());
            }
        }

        // Deletion survives reload.
        service.createMedicalRecord("PAT-1", LocalDate.now().minusDays(3), "dizzy", "vertigo");
        String rec3 = service.getVisibleMedicalRecords().stream()
                .filter(r -> r.getSymptoms().equals("dizzy"))
                .map(MedicalRecord::getRecordId).findFirst()
                .orElseThrow(() -> new AssertionError("third record not found"));
        service.deleteMedicalRecord(rec3);
        HospitalService reloaded = new HospitalService();
        reloaded.login("admin", "1234");
        check(reloaded.getVisibleMedicalRecords().stream().noneMatch(r -> r.getRecordId().equals(rec3)),
                "deleted record came back after reload");

        System.out.println("PASS: Doctor-only medical record delete, ownership guard, unique ids, persistence.");
    }
}
