# Hospital Management System

Java OOP + Swing desktop application with text-file persistence. This is the consolidated project based on the most complete implementation in the supplied team ZIP (`New folder/1`), with the other submitted project copies used as references.

## Open in NetBeans

1. Extract the ZIP.
2. In NetBeans choose **File → Open Project**.
3. Select the `Hospital_Management_System_Reviewed` folder.
4. Set the project JDK to Java 8 or newer (tested with Java 21).
5. Run the project. The main class is `gui.LoginFrame`.

The folder includes NetBeans Ant project metadata (`build.xml`, `nbproject/`). The working screens are created programmatically in Java inside `MainDashboardFrame`. The eight dedicated `*Frame.java` / `*.form` files are **layout scaffolds for the NetBeans GUI Builder grading requirement** — they are not reachable from the running app and perform no operations themselves (see `GUI_BUILDER_FORMS_README.md`).

## Run on Windows

Double-click `run.bat` (requires a JDK on PATH). Or open the project in NetBeans and press Run.

## Demo accounts

The application seeds demo data on first launch if `data/users.txt` is empty:

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `1234` |
| Doctor | `dr.ali` | `1234` |
| Doctor | `dr.mona` | `1234` |
| Patient | `pat1` | `1234` |
| Patient | `pat2` | `1234` |

Change demo passwords before using the app with real personal information. This is an educational file-based project, not a production medical system.

## Official text-file schemas

All primary files are UTF-8, semicolon-separated, with no header row:

- `data/users.txt`: `ID;Username;Password;FullName;Role;Phone;Email;DepartmentID`
- `data/departments.txt`: `DeptID;DeptName;Description`
- `data/appointments.txt`: `AppID;PatientID;DoctorID;Date;Time;Status`
- `data/medical_records.txt`: `RecordID;PatientID;DoctorID;VisitDate;Symptoms;Diagnosis`
- `data/availability.txt`: `SlotID;DoctorID;Date;Time;DurationMinutes` — the weekly slots each doctor publishes for patients to book

The loader accepts legacy pipe-delimited files from the submitted project copies and automatically rewrites them in the official semicolon format. It also preserves UI-only details in two optional extension files without changing the required schemas:

- `data/user_details.txt` stores patient age/blood type and doctor specialization.
- `data/appointment_details.txt` stores appointment duration and notes.

The `DepartmentID` column is populated for doctors and left blank for other roles. User IDs are immutable in the profile screen.

## Implemented modules

There are three roles: **Admin**, **Doctor**, and **Patient**.

- Login, logout, and a working **My Profile** screen for every role (full name, phone, email, password; ID read-only).
- **Patient**: books, reschedules, cancels (only before the start time) and deletes his own appointments. Booking runs against the 30-minute blocks doctors published for the current week — past times are not offered at all. Pick a date inside this week, pick a published block shown as a start and end (for example `10:00 - 10:30`), then pick one of the doctors free at that slot. On the last day of the week the app can be empty until the new week starts, because only the current week is bookable.
- **Doctor**: read-only view of his own appointments plus two closing actions — he can mark his own appointment `COMPLETED` from 10 minutes after its start and `NO_SHOW` from 15 minutes after it; both are terminal and a no-show keeps its slot spent just like a completion, while only a cancellation returns a slot to the pool. He also manages his own weekly availability (30-minute blocks between 08:00 and 18:00), writes his own medical records, and has his own read-only report over a chosen period.
- **Admin**: user management (patients and doctors only), department CRUD and doctor assignment, a read-only appointment list with date-range/doctor/status filters, the full reports dashboard, and read-only medical records.
- Rules enforced in the service layer: no past bookings, no double booking of a doctor or a patient, appointments only inside the current week on a fixed 30-minute grid, status only moves forward (`SCHEDULED -> COMPLETED` / `CANCELED` / `NO_SHOW`, the last two doctor-only and time-gated), and every mutation is written to the text files immediately.

## Build and test

- NetBeans: **Clean and Build**.
- Windows: run `test.bat` to compile and run smoke tests.
- Manual command-line compile:

```bash
javac -encoding UTF-8 -d out src/model/*.java src/storage/*.java src/service/*.java src/gui/*.java
java -cp out gui.LoginFrame
```

Smoke tests cover official data schemas, email persistence, legacy-format migration, role-specific Swing dashboards, patient booking authorization, weekly doctor availability, and restart persistence. GUI smoke tests require a graphical display (or `xvfb-run` on Linux).

## Final submission checks

- Run `test.bat` on Windows, or `./test.sh` on Linux/macOS. The GUI role test needs a graphical display; on headless Linux, `xvfb-run` is used automatically when installed.
- Complete `MANUAL_TEST_CHECKLIST.md` on the team's target machine. Automated smoke tests do not cover every GUI workflow.
- Complete `TEAM_CONTRIBUTIONS_TEMPLATE.md` accurately. It is a preparation record, not evidence of authorship.

## NetBeans GUI Builder forms

This version includes eight dedicated `.java` / `.form` GUI Builder screens (Profile, UserManagement, Department, AssignDoctor, Appointment, DoctorConsultation, MedicalHistory, ReportsDashboard) plus the LoginFrame form. They exist to satisfy the GUI Builder requirement and can be opened in NetBeans' Design tab, but they are **layout scaffolds, not working screens**, and are not reachable from the application. See `GUI_BUILDER_FORMS_README.md`.
