# Manual Acceptance-Test Checklist

Run these checks on the team's target Windows/NetBeans machine before submission. Use demo data only; do not enter real patient information. Record the tester, date, result, and any defect for each item.

## Login and profiles
- [ ] Admin, Employee, Doctor, and Patient can log in with their assigned accounts.
- [ ] Invalid username/password is rejected with a clear message.
- [ ] Each role can log out and return to the login screen.
- [ ] A user can update permitted profile fields; the user ID remains unchanged.
- [ ] Each role sees only the dashboard tabs/actions assigned to that role.

## Administration
- [ ] Admin adds, edits, searches, lists, and deletes an employee.
- [ ] Admin adds, edits, searches, lists, and deletes a doctor when no linked records prevent deletion.
- [ ] Admin adds, edits, searches, lists, and deletes a patient when no linked records prevent deletion.
- [ ] Admin adds, edits, searches, lists, and deletes a department.
- [ ] Admin assigns a doctor to a department and verifies the assignment persists.
- [ ] Non-admin users cannot perform admin-only user/department operations.

## Appointments
- [ ] Authorized user books an appointment using valid patient/doctor IDs and date/time.
- [ ] Appointment can be modified and cancelled by an authorized user.
- [ ] Appointment status can be changed to the supported statuses.
- [ ] A second appointment for the same doctor at an overlapping time is rejected.
- [ ] A non-overlapping appointment is accepted.
- [ ] Doctor cannot edit another doctor's appointment or change its assigned doctor.

## Medical records
- [ ] Doctor creates a record with visit date, symptoms, and diagnosis.
- [ ] Doctor updates a record created during their consultation.
- [ ] Required fields are validated; blank required fields are rejected.
- [ ] Authorized user can view the patient's medical history.
- [ ] Unauthorized user cannot view or edit restricted medical records.

## Reports and persistence
- [ ] Admin generates appointment reports by date, doctor, and status.
- [ ] Admin searches/views patient records.
- [ ] Admin generates doctor appointment-count reports.
- [ ] Create/update records, close the app, reopen it, and confirm the data remains.
- [ ] Confirm primary data files use the documented UTF-8 semicolon-separated schemas.

## Evidence to retain
- [ ] Capture screenshots of successful role-specific screens and each major workflow.
- [ ] Keep a short test log listing tester, date, steps, expected result, actual result, and pass/fail.
- [ ] Fix any failed test and rerun the relevant smoke tests and manual checks.
