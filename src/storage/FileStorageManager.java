package storage;

import model.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/** Reads legacy pipe-delimited data once and always writes the official semicolon format. */
public class FileStorageManager {
    private static final String DATA_DIR = "data";
    private static final Path USERS_FILE = Paths.get(DATA_DIR, "users.txt");
    private static final Path DEPARTMENTS_FILE = Paths.get(DATA_DIR, "departments.txt");
    private static final Path APPOINTMENTS_FILE = Paths.get(DATA_DIR, "appointments.txt");
    private static final Path RECORDS_FILE = Paths.get(DATA_DIR, "medical_records.txt");
    private static final Path USER_DETAILS_FILE = Paths.get(DATA_DIR, "user_details.txt");
    private static final Path APPOINTMENT_DETAILS_FILE = Paths.get(DATA_DIR, "appointment_details.txt");
    private static final Path AVAILABILITY_FILE = Paths.get(DATA_DIR, "availability.txt");

    public FileStorageManager() {
        try { Files.createDirectories(Paths.get(DATA_DIR)); }
        catch (IOException e) { throw new RuntimeException("Failed to create data directory: " + e.getMessage(), e); }
    }

    private String[] fields(String line) {
        // Existing copies used |. Accept that format for migration, but persist ; thereafter.
        return line.indexOf(';') >= 0 ? line.split(";", -1) : line.split("\\|", -1);
    }

    public List<User> loadUsers() {
        List<User> users = new ArrayList<>(); boolean migrated=false;
        for (String line : readLines(USERS_FILE)) {
            if(line.indexOf('|')>=0) migrated=true;
            try {
                String[] p = fields(line);
                String id, username, password, name, phone, email = "", dept = "";
                Role role;
                if (line.indexOf(';') >= 0) {
                    if (p.length < 8) throw new IllegalArgumentException("Expected 8 user columns");
                    id=p[0]; username=p[1]; password=p[2]; name=p[3]; role=Role.valueOf(p[4].trim().toUpperCase());
                    phone=p[5]; email=p[6]; dept=p[7];
                } else {
                    if (p.length < 6) throw new IllegalArgumentException("Invalid legacy user row");
                    id=p[0]; role=Role.valueOf(p[1].trim().toUpperCase()); username=p[2]; password=p[3]; name=p[4]; phone=p[5];
                    if (role == Role.DOCTOR && p.length > 6) dept=p[6];
                }
                switch (role) {
                    case ADMIN: users.add(new Admin(id,username,password,name,phone,email)); break;
                    case DOCTOR: users.add(new Doctor(id,username,password,name,phone,email,dept,"General")); break;
                    case PATIENT: users.add(new Patient(id,username,password,name,phone,email,0,"Unknown")); break;
                    default: throw new IllegalArgumentException("Unknown role");
                }
            } catch (RuntimeException ex) { System.err.println("Skipping invalid users.txt row: " + ex.getMessage()); }
        }
        // Optional extension file preserves role-specific fields not present in the official users.txt schema.
        Map<String,String[]> details = new HashMap<>();
        for (String row : readLines(USER_DETAILS_FILE)) { String[] d=fields(row); if(d.length>=5) details.put(d[0],d); }
        for (User u : users) {
            String[] d=details.get(u.getId()); if(d==null) continue;
            try {
                if(u instanceof Doctor) ((Doctor)u).setSpecialization(d[3]);
                else if(u instanceof Patient) { ((Patient)u).setAge(Integer.parseInt(d[1])); ((Patient)u).setBloodType(d[2]); }
            } catch(RuntimeException ex) { System.err.println("Ignoring invalid optional user details for " + u.getId()); }
        }
        if(migrated) saveUsers(users);
        return users;
    }

    public void saveUsers(List<User> users) {
        List<String> rows = new ArrayList<>(); List<String> details = new ArrayList<>();
        for (User u : users) {
            rows.add(u.toFileLine());
            String age="", blood="", specialty="", job="";
            if(u instanceof Patient) { age=String.valueOf(((Patient)u).getAge()); blood=((Patient)u).getBloodType(); }
            if(u instanceof Doctor) specialty=((Doctor)u).getSpecialization();
            details.add(clean(u.getId())+";"+age+";"+clean(blood)+";"+clean(specialty)+";"+clean(job));
        }
        writeLines(USERS_FILE, rows); writeLines(USER_DETAILS_FILE, details);
    }

    public List<Department> loadDepartments() {
        List<Department> out = new ArrayList<>(); boolean migrated=false;
        for (String line : readLines(DEPARTMENTS_FILE)) {
            if(line.indexOf('|')>=0) migrated=true;
            try { String[] p=fields(line); if(p.length>=3) out.add(new Department(p[0],p[1],p[2])); }
            catch(RuntimeException ex) { System.err.println("Skipping invalid departments.txt row: " + ex.getMessage()); }
        }
        if(migrated) saveDepartments(out);
        return out;
    }
    public void saveDepartments(List<Department> items) {
        List<String> rows=new ArrayList<>(); for(Department d:items) rows.add(clean(d.getId())+";"+clean(d.getName())+";"+clean(d.getDescription())); writeLines(DEPARTMENTS_FILE,rows);
    }

    public List<Appointment> loadAppointments() {
        List<Appointment> out=new ArrayList<>(); boolean migrated=false;
        for(String line:readLines(APPOINTMENTS_FILE)) try {
            if(line.indexOf('|')>=0) migrated=true;
            String[] p=fields(line);
            if(line.indexOf(';')>=0) {
                if(p.length<6) throw new IllegalArgumentException("Expected 6 appointment columns");
                LocalDate date=LocalDate.parse(p[3]); LocalTime time=LocalTime.parse(p[4]);
                out.add(new Appointment(p[0],p[1],p[2],LocalDateTime.of(date,time),30,AppointmentStatus.valueOf(p[5].toUpperCase()),""));
            } else {
                if(p.length<6) throw new IllegalArgumentException("Invalid legacy appointment row");
                LocalDateTime dt;
                try { dt=LocalDateTime.parse(p[3],Appointment.FORMATTER); } catch(Exception ignored) { dt=LocalDateTime.parse(p[3]); }
                int duration=p.length>4?Integer.parseInt(p[4]):30;
                String status=p.length>5?p[5]:"SCHEDULED"; String notes=p.length>6?p[6]:"";
                out.add(new Appointment(p[0],p[1],p[2],dt,duration,AppointmentStatus.valueOf(status.toUpperCase()),notes));
            }
        } catch(RuntimeException ex) { System.err.println("Skipping invalid appointments.txt row: " + ex.getMessage()); }
        Map<String,String[]> details=new HashMap<>();
        for(String row:readLines(APPOINTMENT_DETAILS_FILE)) { String[] d=fields(row); if(d.length>=3) details.put(d[0],d); }
        for(Appointment a:out) { String[] d=details.get(a.getId()); if(d!=null) try { a.setDurationMinutes(Integer.parseInt(d[1])); a.setNotes(d[2]); } catch(RuntimeException ex) { System.err.println("Ignoring invalid appointment extension for " + a.getId()); } }
        if(migrated) saveAppointments(out);
        return out;
    }
    public void saveAppointments(List<Appointment> items) {
        List<String> rows=new ArrayList<>(), details=new ArrayList<>();
        for(Appointment a:items) {
            rows.add(clean(a.getId())+";"+clean(a.getPatientId())+";"+clean(a.getDoctorId())+";"+a.getStartTime().toLocalDate()+";"+a.getStartTime().toLocalTime().withSecond(0).withNano(0)+";"+a.getStatus().name());
            details.add(clean(a.getId())+";"+a.getDurationMinutes()+";"+clean(a.getNotes()));
        }
        writeLines(APPOINTMENTS_FILE,rows); writeLines(APPOINTMENT_DETAILS_FILE,details);
    }

    public List<AvailabilitySlot> loadAvailability() {
        List<AvailabilitySlot> out=new ArrayList<>();
        for(String line:readLines(AVAILABILITY_FILE)) try {
            String[] p=fields(line);
            if(p.length<5) throw new IllegalArgumentException("Expected 5 availability columns");
            // The stored duration column is legacy data; the grid constant is the only trusted length.
            out.add(new AvailabilitySlot(p[0],p[1],LocalDate.parse(p[2]),LocalTime.parse(p[3]),AvailabilitySlot.SLOT_MINUTES));
        } catch(RuntimeException ex) { System.err.println("Skipping invalid availability.txt row: " + ex.getMessage()); }
        return out;
    }
    public void saveAvailability(List<AvailabilitySlot> slots) {
        List<String> rows=new ArrayList<>(); for(AvailabilitySlot s:slots) rows.add(s.toFileLine()); writeLines(AVAILABILITY_FILE,rows);
    }

    public List<MedicalRecord> loadMedicalRecords() {
        List<MedicalRecord> out=new ArrayList<>(); boolean migrated=false;
        for(String line:readLines(RECORDS_FILE)) try {
            if(line.indexOf('|')>=0) migrated=true;
            String[] p=fields(line); if(p.length>=6) out.add(new MedicalRecord(p[0],p[1],p[2],LocalDate.parse(p[3]),p[4],p[5]));
            else throw new IllegalArgumentException("Expected 6 medical record columns");
        } catch(RuntimeException ex) { System.err.println("Skipping invalid medical_records.txt row: " + ex.getMessage()); }
        if(migrated) saveMedicalRecords(out);
        return out;
    }
    public void saveMedicalRecords(List<MedicalRecord> items) {
        List<String> rows=new ArrayList<>(); for(MedicalRecord r:items) rows.add(clean(r.getRecordId())+";"+clean(r.getPatientId())+";"+clean(r.getDoctorId())+";"+r.getVisitDate()+";"+clean(r.getSymptoms())+";"+clean(r.getDiagnosis())); writeLines(RECORDS_FILE,rows);
    }

    private List<String> readLines(Path path) {
        if(!Files.exists(path)) return Collections.emptyList();
        try { List<String> result=Files.readAllLines(path,StandardCharsets.UTF_8); result.removeIf(s->s.trim().isEmpty()); return result; }
        catch(IOException e) { throw new RuntimeException("Error reading " + path + ": " + e.getMessage(),e); }
    }
    private static String clean(String value) { return value==null?"":value.replace(';',',').replace('|','/').replace('\n',' ').replace('\r',' '); }
    private void writeLines(Path file,List<String> lines) {
        try { Files.write(file,lines,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING); }
        catch(IOException e) { throw new RuntimeException("Error saving file " + file.getFileName() + ": " + e.getMessage(),e); }
    }
}
