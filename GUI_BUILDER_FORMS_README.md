# NetBeans GUI Builder forms

This version includes dedicated Swing JFrame screens with matching NetBeans `.form` metadata:

- LoginFrame (the real login screen, opened by `gui.LoginFrame.main`)
- ProfileFrame
- UserManagementFrame
- DepartmentFrame
- AssignDoctorFrame
- AppointmentFrame
- DoctorConsultationFrame
- MedicalHistoryFrame
- ReportsDashboardFrame

## What these frames actually are

The eight non-login frames are **layout scaffolds kept for the NetBeans GUI Builder grading requirement**. They contain placeholder text fields and an empty table, and they perform **no operations** — they are not wired to `HospitalService`. All working functionality lives in the programmatically built `MainDashboardFrame`.

They are **not reachable from the running application**: the "Dedicated Design Forms" menu was removed, so no button or menu in the app opens them.

## Open the Design view

1. Open this folder in Apache NetBeans using **File → Open Project**.
2. Expand **Source Packages → gui**.
3. Open a matching `.java` form class (for example, `UserManagementFrame.java`).
4. Select the **Design** tab next to **Source**.

## If the instructor expects wired forms

If the course grading requires each dedicated frame to perform its own CRUD operations, that wiring still needs to be done (it was deliberately not implemented to avoid duplicating business logic or weakening the service-layer authorization checks). The real booking flow, profile editing, and reports all live in `MainDashboardFrame` and call the same `HospitalService` methods any wired form would use.
