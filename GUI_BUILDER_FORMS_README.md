# NetBeans GUI Builder forms

This update adds nine dedicated Swing JFrame screens with matching NetBeans `.form` metadata:

- LoginFrame
- ProfileFrame
- UserManagementFrame
- DepartmentFrame
- AssignDoctorFrame
- AppointmentFrame
- DoctorConsultationFrame
- MedicalHistoryFrame
- ReportsDashboardFrame

## Open the Design view

1. Open this folder in Apache NetBeans using **File → Open Project**.
2. Expand **Source Packages → gui**.
3. Open a matching `.java` form class (for example, `UserManagementFrame.java`).
4. Select the **Design** tab next to **Source**.

The dashboard adds a **Dedicated Design Forms** menu. The menu is role-aware and only shows administrative/report screens to Admins, appointment screens to users allowed to manage appointments, and medical screens to users permitted to view records.

## Important implementation note

The existing `MainDashboardFrame` remains the fully integrated application interface and retains the existing service-layer operations and authorization checks. The new dedicated forms provide separate GUI Builder layouts and a button to open the existing functional module in the dashboard. Their individual text fields/tables are currently presentation/layout scaffolds; they are not separate independent CRUD implementations. This avoids duplicating business logic or weakening authorization. If the instructor expects every dedicated form's own controls to perform operations directly, that additional wiring still needs to be completed and manually accepted in NetBeans.
