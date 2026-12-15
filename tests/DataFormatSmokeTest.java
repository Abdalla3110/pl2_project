import model.*;
import service.HospitalService;
import storage.FileStorageManager;
import java.nio.file.*;
import java.util.*;

public class DataFormatSmokeTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    public static void main(String[] args) throws Exception {
        HospitalService s = new HospitalService();
        check(s.login("admin","1234") != null, "admin login");
        s.addUser(new Patient("PAT-EMAIL","emailuser","pw","Email Patient","0100","patient@example.com",19,"A+"));
        s.logout();
        FileStorageManager fm = new FileStorageManager();
        List<User> users = fm.loadUsers();
        User u = users.stream().filter(x -> x.getId().equals("PAT-EMAIL")).findFirst().orElseThrow(NoSuchElementException::new);
        check("patient@example.com".equals(u.getEmail()), "email round-trip");
        check(u instanceof Patient && ((Patient)u).getAge()==19 && "A+".equals(((Patient)u).getBloodType()), "optional patient details round-trip");
        check(!fm.loadAppointments().isEmpty() && fm.loadAppointments().get(0).getDurationMinutes()==30, "appointment details round-trip");
        for (String file : new String[]{"users.txt","departments.txt","appointments.txt","medical_records.txt"}) {
            Path p=Paths.get("data",file);
            if (Files.exists(p)) for(String line:Files.readAllLines(p)) {
                check(!line.contains("|"), file+" still contains legacy pipe delimiter");
                if (!line.trim().isEmpty()) check(line.contains(";"), file+" not semicolon delimited");
            }
        }
        check(Files.readAllLines(Paths.get("data/users.txt")).stream().filter(x->!x.trim().isEmpty()).allMatch(x->x.split(";",-1).length==8), "users schema must have 8 columns");
        check(Files.readAllLines(Paths.get("data/departments.txt")).stream().filter(x->!x.trim().isEmpty()).allMatch(x->x.split(";",-1).length==3), "department schema must have 3 columns");
        check(Files.readAllLines(Paths.get("data/appointments.txt")).stream().filter(x->!x.trim().isEmpty()).allMatch(x->x.split(";",-1).length==6), "appointment schema must have 6 columns");
        check(Files.readAllLines(Paths.get("data/medical_records.txt")).stream().filter(x->!x.trim().isEmpty()).allMatch(x->x.split(";",-1).length==6), "medical record schema must have 6 columns");
        check(Files.readAllLines(Paths.get("data/users.txt")).stream().noneMatch(x->x.toUpperCase().contains("EMPLOYEE")), "no EMPLOYEE row may be written");
        Path avail = Paths.get("data/availability.txt");
        check(Files.exists(avail), "availability.txt must exist");
        check(Files.readAllLines(avail).stream().filter(x->!x.trim().isEmpty()).allMatch(x->x.split(";",-1).length==5), "availability schema must have 5 columns");
        check(AppointmentStatus.valueOf("NO_SHOW") == AppointmentStatus.NO_SHOW, "NO_SHOW status must round-trip by name");
        System.out.println("PASS: Email persistence and official semicolon-delimited schemas.");
    }
}
