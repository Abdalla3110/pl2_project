# Hospital Management System

Java OOP + Swing desktop application with text-file persistence. This is the consolidated project based on the most complete implementation in the supplied team ZIP (`New folder/1`), with the other submitted project copies used as references.

## Open in NetBeans

1. Extract the ZIP.
2. In NetBeans choose **File → Open Project**.
3. Select the `Hospital_Management_System_Reviewed` folder.
4. Set the project JDK to Java 8 or newer (tested with Java 21).
5. Run the project. The main class is `gui.LoginFrame`.

The folder includes NetBeans Ant project metadata (`build.xml`, `nbproject/`). The current integrated Swing screens are created programmatically in Java. They are functional Swing forms, but the integrated screens are **not NetBeans GUI Builder `.form` files**. The original ZIP had separate `.form` files in older, incompatible subprojects; those forms were not copied into this consolidated app because they use different packages and service/model APIs. If the instructor explicitly requires visual GUI Builder editing, those screens still need to be rebuilt/migrated in NetBeans GUI Builder.

## Run on Windows

Double-click `run.bat` (requires a JDK on PATH). Or open the project in NetBeans and press Run.

## Demo accounts

The application seeds demo data on first launch if `data/users.txt` is empty:

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `1234` |
| Employee | `emp` | `1234` |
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

The loader accepts legacy pipe-delimited files from the submitted project copies and automatically rewrites them in the official semicolon format. It also preserves UI-only details in two optional extension files without changing the required schemas:

- `data/user_details.txt` stores patient age/blood type, doctor specialization, and employee job title.
- `data/appointment_details.txt` stores appointment duration and notes.

The `DepartmentID` column is populated for doctors and left blank for other roles. User IDs are immutable in the profile screen.

## Implemented modules

- Login, logout, profile updates (including email; ID remains read-only).
- Admin user CRUD and search.
- Department CRUD and doctor assignment.
- Appointment booking, modification, cancellation, status, and overlap validation. Patients can book for themselves; doctors/employees/admins can book for patients subject to role restrictions.
- Doctor medical-record creation/editing and authorized medical history.
- Admin appointment, patient, and doctor reports.
- Role-based dashboard tabs and service-layer permission checks.

## Build and test

- NetBeans: **Clean and Build**.
- Windows: run `test.bat` to compile and run smoke tests, including patient appointment authorization.
- Manual command-line compile:

```bash
javac -encoding UTF-8 -d out src/model/*.java src/storage/*.java src/service/*.java src/gui/*.java
java -cp out gui.LoginFrame
```

Smoke tests cover official data schemas, email persistence, legacy-format migration, login, and role-specific Swing dashboard construction. GUI smoke tests require a graphical display (or `xvfb-run` on Linux).

## Final submission checks

- Run `test.bat` on Windows, or `./test.sh` on Linux/macOS. The GUI role test needs a graphical display; on headless Linux, `xvfb-run` is used automatically when installed.
- Complete `MANUAL_TEST_CHECKLIST.md` on the team's target machine. Automated smoke tests do not cover every GUI workflow.
- Complete `TEAM_CONTRIBUTIONS_TEMPLATE.md` accurately. It is a preparation record, not evidence of authorship.
- The integrated screens are programmatic Swing forms. If your instructor specifically requires NetBeans GUI Builder Drag & Drop, the screens still need to be rebuilt/migrated into GUI Builder; do not treat this ZIP as containing `.form`-backed integrated screens.

## NetBeans GUI Builder forms

This version includes nine dedicated `.java` / `.form` GUI Builder screens. See `GUI_BUILDER_FORMS_README.md` for how to open the Design tab and an important note about which controls currently route to the existing integrated dashboard.
