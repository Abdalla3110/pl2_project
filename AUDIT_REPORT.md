# Hospital Management System — Review and Fix Report

## Scope and source basis

Reviewed against the supplied official `Project 1: Hospital Management System` requirements and the six-person PL2 task distribution. The original ZIP contained several separate/incomplete project copies (`1`, `2`, `3`, `4`, `HospitalManagementSystem2`, and `HospitalManagment_v2`). The consolidated implementation is based on `1/src` because it contained the integrated model, service layer, storage layer, and all five functional modules in one compileable application. Other folders were used as evidence for separate GUI/module work, not blindly merged because they use different packages and APIs.

## Changes made in this reviewed copy

1. **Official semicolon data formats**
   - Primary `users.txt` now writes exactly 8 columns: `ID;Username;Password;FullName;Role;Phone;Email;DepartmentID`.
   - `departments.txt` writes 3 columns.
   - `appointments.txt` writes exactly 6 columns: `AppID;PatientID;DoctorID;Date;Time;Status`.
   - `medical_records.txt` writes exactly 6 columns.
   - Legacy pipe-delimited files are still readable and are automatically rewritten to the official semicolon format.
   - Optional extension files preserve patient age/blood type, doctor specialization, employee job title, and appointment duration/notes without adding columns to the official files.

2. **Email field**
   - Added email to the abstract `User` model and all user subclasses.
   - Added email editing to profile and admin add/edit dialogs.
   - Added email to the admin user table.
   - Added basic email format validation and persistence.

3. **Business logic and consistency fixes**
   - Fixed the role-specific user edit argument mapping for patient age and employee job title.
   - Appointment update now validates patient/doctor IDs, duration, date/time, status, and overlapping bookings.
   - Doctors cannot edit another doctor's appointment or reassign their own appointment to another doctor.
   - Deleting a user with linked appointments or medical records is blocked to prevent orphaned records.
   - Medical-record creation/update validates required visit date, symptoms, and diagnosis.
   - Admin-only user and department listing/search service methods now enforce admin authorization.

4. **Appointment authorization correction**\n   - Patients can book appointments for themselves.\n   - Patients cannot book for another patient, change the assigned doctor, or mark an appointment completed. They can reschedule their own appointment with the same doctor or cancel it.\n   - Doctors can book on behalf of patients and can only modify their own doctor's appointments. Admins and employees retain authorized appointment management.\n   - Canceled appointments no longer block a doctor's time slot.\n\n5. **NetBeans project setup**
   - Added NetBeans Ant project metadata (`build.xml`, `nbproject/`) and set `gui.LoginFrame` as the main class.
   - The project builds with Ant and can be opened as a NetBeans Java project.

## Verification performed

Environment: OpenJDK 21, Apache Ant 1.10.15, Linux virtual display (`xvfb-run`).

- `javac` compilation: **PASS**.
- NetBeans Ant `ant clean jar`: **BUILD SUCCESSFUL**.
- `AppointmentAuthorizationSmokeTest`: **PASS** — patient self-booking, restrictions on other patients/status, cancellation, canceled-slot reuse, and doctor booking.\n- `DataFormatSmokeTest`: **PASS** — verifies email persistence and exact primary-file column counts.
- `LegacyMigrationSmokeTest`: **PASS** — verifies pipe-delimited source files load and migrate to semicolon files.
- `GuiRoleSmokeTest`: **PASS** — instantiates login/dashboard Swing windows for Admin, Employee, Doctor, and Patient; checks the role-specific tab visibility and common tabs.

The GUI smoke test drives the actual Swing login and logout buttons for Admin, Employee, Doctor, and Patient in a virtual graphical display, then verifies the role-specific dashboard tabs. It is not a full human usability test of every module button and workflow on the team's Windows/NetBeans installation.

## Remaining limitations / items that cannot be certified from the supplied ZIP

1. **NetBeans GUI Builder Drag & Drop:** The project now includes `.form` metadata for the dedicated screens, but those dedicated frames are still layout scaffolds that route users to the integrated dashboard; the dashboard's actual CRUD/workflow controls remain programmatic Swing. The official grading sheet explicitly requires a GUI; the team's task-distribution document specifies NetBeans Swing Drag & Drop. The `.form` files can be opened in Design view, but their controls are not yet independently wired to CRUD operations. If the instructor expects every assigned frame to perform its own operations directly, that wiring and manual acceptance test remain.
2. **Individual contribution proof:** The ZIP contains no Git history, commit authorship, or student-name mapping. It is possible to identify files that correspond to the six assigned work areas, but it is not possible to prove which person wrote or understands each part. Each member should be asked to explain and demonstrate their assigned code during evaluation.
3. **Manual acceptance testing:** The automated test verifies role login and dashboard tabs, but not every GUI button interaction, all date/time edge cases, or a complete multi-user acceptance test on the team's target Windows/NetBeans installation.
4. **Educational security:** Passwords remain plain text because the project uses simple text-file storage as specified. Do not use real patient information or deploy this as a production hospital system.

## Evidence of the six assigned work areas in the submitted ZIP

| Planned member | Files/features found in the ZIP | Assessment |
|---|---|---|
| 1 — Login, profile, FileManager | `4/src/hospitalmanagment/LoginFrame.java`, `ProfileFrame.java`, matching `.form` files, `User.java`, `FileManager.java`; integrated replacement in `1/src/gui/LoginFrame.java`, `MainDashboardFrame.java`, `1/src/storage/FileStorageManager.java` | Work area represented; original branch is separate from integrated app. |
| 2 — Admin user management | `2/src/hospitalmanagment/service/UserService.java`, `UserFactory.java`, `model/User.java` and related role classes; integrated admin CRUD in `1/src/gui/MainDashboardFrame.java` and `1/src/service/HospitalService.java` | Work area represented. |
| 3 — Departments and doctor assignment | `2/src/hospitalmanagment/ui/DepartmentFrame.java`, `AssignDoctorFrame.java` and `.form` files; `DepartmentManager.java`, `DoctorAssignmentService.java` | Work area represented, with GUI Builder assets in a separate branch. |
| 4 — Appointment management | `2/src/hospitalmanagment/service/AppointmentService.java`, `ui/AppointmentFrame.java`, appointment model; integrated in `1/src/model/Appointment.java`, `HospitalService.java`, `MainDashboardFrame.java` | Work area represented. |
| 5 — Medical records | `HospitalManagementSystem2/src/hospitalmanagment/service/MedicalRecordManager.java`, `DoctorConsultationFrame.java` and `.form`, `MedicalHistoryFrame.java` and `.form` | Work area represented in a separate project copy; integrated equivalent exists in project `1`. |
| 6 — Reports/statistics | No separate report-only source folder/class was identifiable in the supplied copies; reporting exists in integrated `1/src/gui/MainDashboardFrame.java` and `1/src/service/HospitalService.java` | Reporting feature exists, but a distinct member-six contribution cannot be independently verified. |

## Overall verdict

The consolidated project now compiles, builds as a NetBeans Ant project, persists the required official text schemas, includes Email, and passes the included data/migration/role-dashboard smoke tests. It is substantially more consistent than the original collection of project copies.

**Do not claim that the NetBeans GUI Builder Drag & Drop requirement or each student's individual contribution has been fully verified.** Those are the two main submission risks, along with the need for a manual end-to-end acceptance test on the team's own machine.
