import storage.FileStorageManager;
import model.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class LegacyMigrationSmokeTest {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    public static void main(String[] args)throws Exception{
        Path data=Paths.get("data"); Files.createDirectories(data);
        Files.write(data.resolve("users.txt"), Arrays.asList("ADM-1|ADMIN|admin|pw|Administrator|0100", "DOC-1|DOCTOR|doc|pw|Doctor|0101|DEP-1|Cardiology"), StandardCharsets.UTF_8);
        Files.write(data.resolve("departments.txt"), Arrays.asList("DEP-1|Cardiology|Heart care"), StandardCharsets.UTF_8);
        Files.write(data.resolve("appointments.txt"), Arrays.asList("APT-1|PAT-1|DOC-1|2027-01-10 10:00|45|SCHEDULED|follow up"), StandardCharsets.UTF_8);
        Files.write(data.resolve("medical_records.txt"), Arrays.asList("REC-1|PAT-1|DOC-1|2027-01-10|cough|viral infection"), StandardCharsets.UTF_8);
        FileStorageManager fm=new FileStorageManager();
        check(fm.loadUsers().size()==2,"legacy users loaded");
        check(fm.loadDepartments().size()==1,"legacy departments loaded");
        Appointment a=fm.loadAppointments().get(0);
        check(a.getDurationMinutes()==45 && "follow up".equals(a.getNotes()),"appointment extension retained");
        check(fm.loadMedicalRecords().size()==1,"legacy records loaded");
        for(String f:new String[]{"users.txt","departments.txt","appointments.txt","medical_records.txt"})
            for(String row:Files.readAllLines(data.resolve(f))) check(!row.contains("|"),"legacy delimiter remains in "+f);
        check(Files.readAllLines(data.resolve("users.txt")).get(0).split(";",-1).length==8,"migrated user schema");
        System.out.println("PASS: Legacy pipe-delimited files migrate to official semicolon schemas.");
    }
}
