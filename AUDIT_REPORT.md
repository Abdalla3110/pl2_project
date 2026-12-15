# Hospital Management System — Review and Fix Report

## Scope and source basis

Reviewed against the supplied official `Project 1: Hospital Management System` requirements and the six-person PL2 task distribution. The original ZIP contained several separate/incomplete project copies (`1`, `2`, `3`, `4`, `HospitalManagementSystem2`, and `HospitalManagment_v2`). The consolidated implementation is based on `1/src` because it contained the integrated model, service layer, storage layer, and all five functional modules in one compileable application. Other folders were used as evidence for separate GUI/module work, not blindly merged because they use different packages and APIs.

## Changes made in this reviewed copy

1. **Official semicolon data formats**
   - Primary `users.txt` now writes exactly 8 columns: `ID;Username;Password;FullName;Role;Phone;Email;DepartmentID`.
   - `departments.txt` writes 3 columns.
   - `appointments.txt` writes exactly 6 columns: `AppID;PatientID;DoctorID;Date;Time;Status`.
   - `medical_records.txt` writes exactly 6 columns.
   - `availability.txt` writes exactly 5 columns: `SlotID;DoctorID;Date;Time;DurationMinutes`.
   - Legacy pipe-delimited files are still readable and are automatically rewritten to the official semicolon format.
   - Optional extension files preserve patient age/blood type, doctor specialization, and appointment duration/notes without adding columns to the official files.

2. **Email field**
   - Added email to the abstract `User` model and all user subclasses.
   - Added email editing to profile and admin add/edit dialogs.
   - Added email to the admin user table.
   - Added basic email format validation and persistence.

3. **Business logic and consistency fixes**
   - Fixed the role-specific user edit argument mapping for patient age/blood type and doctor specialization.
   - Appointment update validates patient/doctor IDs, date/time, status transitions, published-slot rules, and overlapping bookings for both doctor and patient.
   - Deleting a user with linked appointments or medical records is blocked to prevent orphaned records.
   - Medical-record creation/update validates required visit date, symptoms, and diagnosis.
   - Admin-only user and department listing/search service methods now enforce admin authorization.
   - `addUser` now verifies that a doctor's department ID exists, matching `assignDoctorToDepartment`.

4. **Roles and appointment authorization**
   - Three roles only: Admin, Doctor, Patient. The Employee role was removed from the model, storage, seed data, GUI and tests.
   - Only patients create, edit, reschedule, cancel and delete appointments, and only their own. Admin and Doctor get `SecurityException` on every appointment mutation.
   - Doctors are read-only on appointments (they see only appointments booked with them) and have no appointment write path at all.
   - Patients choose the doctor, date and time; booking is rejected for past times, dates outside the current Monday-Sunday week, slots the doctor never published, and slots already taken.
   - Appointments cannot overlap for the same doctor or for the same patient.
   - Status only moves forward: `SCHEDULED -> COMPLETED`, `SCHEDULED -> CANCELED`, `SCHEDULED -> NO_SHOW`; `COMPLETED` and `NO_SHOW` are terminal. Both closings are doctor-only and time-gated (`COMPLETE_AFTER_MINUTES`/`NO_SHOW_AFTER_MINUTES`); a no-show keeps its slot spent like a completion — only `CANCELED` frees a slot.
   - Delete actually removes the appointment from memory and from both appointment files, and appointment IDs stay unique via a max-suffix scan.
   - Canceled appointments no longer block a doctor's time slot.

5. **Doctor weekly availability (new feature)**
   - New `AvailabilitySlot` model and `data/availability.txt` file (`SlotID;DoctorID;Date;Time;DurationMinutes`).
   - Doctors publish and remove only their own slots, only inside the current week, through the **My Availability** tab — their only write operation.
   - Patients can only book published, in-week, future, still-free slots; the picker only lists those, so no dead option is offered, and every block is 30 minutes on a fixed grid (`AvailabilitySlot.SLOT_MINUTES`, day window 08:00–18:00).
   - Seed data publishes slots for the remaining days of the current week, so a fresh install is bookable whenever the current week still has a future slot. On the last day of the week, after the last seeded time, nothing is bookable until the week rolls over.

6. **Doctor's own report**
   - `generateDoctorOwnReport(from, to)` returns only the logged-in doctor's appointments in the date range, including cancelled/completed, sorted by start time. Read-only; other roles get `SecurityException`.

7. **Admin reporting**
   - `generateAppointmentReport(from, to, doctorIdFilter, statusFilter)` now filters by a date range instead of a single date; null bounds mean unbounded. Still admin-only.

8. **Every role profile**
   - My Profile works for Admin, Doctor and Patient; the header label refreshes after a save. Admin editing other users stays in the Administration tab.

9. **GUI cleanup**
   - Removed the "Dedicated Design Forms" menu that opened dead placeholder frames; the eight frames and their `.form` files remain as GUI Builder design assets only.
   - Added selection loading, role-correct buttons, friendly parse-error messages, and the patient slot-picker flow described above.

10. **NetBeans project setup**
   - Added NetBeans Ant project metadata (`build.xml`, `nbproject/`) and set `gui.LoginFrame` as the main class.
   - The project builds with Ant and can be opened as a NetBeans Java project.

## Verification performed

Environment: OpenJDK 21, Apache Ant 1.10.15, Windows desktop.

- `javac` compilation: **PASS**.
- NetBeans Ant `ant clean jar`: **BUILD SUCCESSFUL**.
- `DataFormatSmokeTest`: **PASS** — verifies email persistence, exact primary-file column counts, no EMPLOYEE rows, and the 5-column availability schema.
- `LegacyMigrationSmokeTest`: **PASS** — verifies pipe-delimited source files load and migrate to semicolon files, and that unknown roles are skipped.
- `GuiRoleSmokeTest`: **PASS** — instantiates login/dashboard Swing windows for Admin, Doctor and Patient; checks role-specific tabs, the enabled patient doctor combo, and the doctor's read-only appointment view with his report panel.
- `AppointmentAuthorizationSmokeTest`: **PASS** — patient self-booking, doctor/admin booking rejected, patient double-booking, past/unpublished/out-of-week slots, status transitions, doctor change, delete persistence.
- `AvailabilitySmokeTest`: **PASS** — weekly slot publish/remove, role guards, booked-slot protection, booking against published slots.
- `PersistenceSmokeTest`: **PASS** — user edit, booking, cancellation and deletion all survive a service reload.

The GUI smoke test drives the actual Swing login and logout buttons for Admin, Doctor and Patient in a graphical display, then verifies the role-specific dashboard tabs. It is not a full human usability test of every module button and workflow on the team's Windows/NetBeans installation.

## Remaining limitations / items that cannot be certified from the supplied ZIP

1. **NetBeans GUI Builder Drag & Drop:** The project includes `.form` metadata for the dedicated screens, but those dedicated frames are layout scaffolds that are no longer reachable from the app; the dashboard's actual CRUD/workflow controls remain programmatic Swing. The official grading sheet explicitly requires a GUI; the team's task-distribution document specifies NetBeans Swing Drag & Drop. The `.form` files can be opened in Design view, but their controls are not wired to CRUD operations. If the instructor expects every assigned frame to perform its own operations directly, that wiring and manual acceptance test remain.
2. **Individual contribution proof:** The ZIP contains no Git history, commit authorship, or student-name mapping. It is possible to identify files that correspond to the six assigned work areas, but it is not possible to prove which person wrote or understands each part. Each member should be asked to explain and demonstrate their assigned code during evaluation.
3. **Manual acceptance testing:** The automated test verifies role login and dashboard tabs, but not every GUI button interaction, all date/time edge cases, or a complete multi-user acceptance test on the team's target Windows/NetBeans installation.
4. **Educational security:** Passwords remain plain text because the project uses simple text-file storage as specified. Do not use real patient information or deploy this as a production hospital system.

## Evidence of the six assigned work areas in the submitted ZIP

| Planned member | Files/features found in the ZIP | Assessment |
|---|---|---|
| 1 — Login, profile, FileManager | `4/src/hospitalmanagment/LoginFrame.java`, `ProfileFrame.java`, matching `.form` files, `User.java`, `FileManager.java`; integrated replacement in `1/src/gui/LoginFrame.java`, `MainDashboardFrame.java`, `1/src/storage/FileStorageManager.java` | Work area represented; original branch is separate from integrated app. |
| 2 — Admin user management | `2/src/hospitalmanagment/service/UserService.java`, `UserFactory.java`, `model/User.java` and related role classes; integrated admin CRUD in `1/src/gui/MainDashboardFrame.java` and `1/src/service/HospitalService.java` | Work area represented. |
| 3 — Departments and doctor assignment | `2/src/hospitalmanagment/ui/DepartmentFrame.java`, `AssignDoctorFrame.java` and `.form` files; `DepartmentManager.java`, `DoctorAssignmentService.java` | Work area represented, with GUI Builder assets in a separate branch. |
| 4 — Appointment management | `2/src/hospitalmanagment/service/AppointmentService.java`, `ui/AppointmentFrame.java`, appointment model; integrated in `1/src/model/Appointment.java`, `HospitalService.java`, `MainDashboardFrame.java` | Work area represented; patient-owned booking against doctor-published weekly slots. |
| 5 — Medical records | `HospitalManagementSystem2/src/hospitalmanagment/service/MedicalRecordManager.java`, `DoctorConsultationFrame.java` and `.form`, `MedicalHistoryFrame.java` and `.form` | Work area represented in a separate project copy; integrated equivalent exists in project `1`. |
| 6 — Reports/statistics | No separate report-only source folder/class was identifiable in the supplied copies; reporting exists in integrated `1/src/gui/MainDashboardFrame.java` and `1/src/service/HospitalService.java`, plus the doctor's own report | Reporting feature exists, but a distinct member-six contribution cannot be independently verified. |

## Overall verdict

The consolidated project now compiles, builds as a NetBeans Ant project, persists the required official text schemas, includes Email, enforces the three-role permission model with patient-owned appointments booked from doctor-published weekly slots, and passes the included data/migration/role/booking/availability/persistence smoke tests. It is substantially more consistent than the original collection of project copies.

**Do not claim that the NetBeans GUI Builder Drag & Drop requirement or each student's individual contribution has been fully verified.** Those are the two main submission risks, along with the need for a manual end-to-end acceptance test on the team's own machine.
