# Manual Acceptance-Test Checklist

Run these checks on the team's target Windows/NetBeans machine before submission. Use demo data only; do not enter real patient information. Record the tester, date, result, and any defect for each item.

## Login and profiles
- [ ] Admin, Doctor, and Patient can log in with their assigned accounts (`admin`, `dr.ali`, `dr.mona`, `pat1`, `pat2`, password `1234`).
- [ ] `emp` / `1234` is rejected as an invalid login; no Employee role exists anywhere.
- [ ] Invalid username/password is rejected with a clear message.
- [ ] Each role can log out and return to the login screen.
- [ ] Each of the three roles opens **My Profile**, changes full name/phone/email/password, saves, and sees the new name in the top bar immediately; the user ID stays read-only.
- [ ] Profile changes survive closing and reopening the app; a blank password keeps the old one.
- [ ] Each role sees only the dashboard tabs/actions assigned to that role.

## Administration (Admin only)
- [ ] The Add User dialog offers exactly two roles: Patient and Doctor (no Admin, no Employee).
- [ ] Admin adds, edits, searches, lists, and deletes a doctor when no linked records prevent deletion.
- [ ] Admin adds, edits, searches, lists, and deletes a patient when no linked records prevent deletion.
- [ ] Admin adds, edits, searches, lists, and deletes a department.
- [ ] Admin assigns a doctor to a department and verifies the assignment persists.
- [ ] Non-admin users cannot perform admin-only user/department operations.

## Doctor availability (Doctor only)
- [ ] Logged in as `dr.ali`, the **My Availability** tab shows the current week and his published slots; `pat1` and `admin` do not see it.
- [ ] Adding a slot inside the current week shows it in the table immediately and it survives a restart.
- [ ] Adding a slot dated outside the current week, in the past, or duplicated is rejected with a clear message.
- [ ] Removing a free slot works and stays gone after a restart; removing a slot with a booked appointment is rejected with an explanation.
- [ ] `dr.mona` cannot see or change `dr.ali`'s slots; admin/patient calls are rejected.
- [ ] Deleting a doctor removes his published slots from `availability.txt`; orphan rows are never offered.
- [ ] The doctor's time picker lists 08:00, 08:30 … 17:30 only; publishing 10:07 or 18:00 is refused; every block is 30 minutes and screens show start–end, never minutes.
- [ ] A hand-written slot row with duration 0 or 45 loads and books as a 30-minute block.
- [ ] On a fresh install both doctors have seeded slots for the remaining days of this week so `pat1` can book without admin setup; on the week's last day after the last slot, the picker shows the week-end message.
- [ ] A past slot for today never appears in the patient's time list.

## Patient booking
- [ ] Logged in as `pat1`, the doctor combo is enabled.
- [ ] For a date inside the current week, the time combo lists only times doctors published that day.
- [ ] Choosing a published time lists only the doctors who published that slot and are still free.
- [ ] A date outside the current week leaves both lists empty with the current-week message; a date with no slots shows the no-availability message.
- [ ] Booking creates the appointment with the selected doctor and the slot's duration; the taken slot disappears from the lists.
- [ ] Two patients cannot book the same slot.
- [ ] The patient can select an appointment to load it into the form, change the doctor, move date/time, edit notes, and the changes persist after restart.
- [ ] Cancel and Delete work; a deleted appointment stays gone after restart; a cancelled slot can be rebooked.
- [ ] Booking in the past, an unpublished slot, an out-of-week date, or an overlapping time (same doctor or same patient) is rejected.

## Doctor appointments and report
- [ ] `dr.ali`'s Appointments tab shows only his appointments, read-only — no Book/Update/Cancel/Delete buttons.
- [ ] The **My appointments report** panel filters by From/To dates and shows only his appointments in range, including cancelled ones; generating changes nothing.
- [ ] A doctor calling booking/update/cancel/delete directly is rejected; a patient or admin calling the doctor's report is rejected.

## Admin appointments and reports
- [ ] Admin's Appointments view is read-only with From/To date, doctor and status filters.
- [ ] Admin cannot book, edit, cancel or delete appointments (rejected at service level).
- [ ] Reports tab filters appointments by date range, doctor and status; patient search and doctor appointment counts work.

## Doctor closing actions
- [ ] `dr.ali` sees **Mark Completed** and **Mark No-show** on his own scheduled appointments, with a hint label showing the exact allowed times.
- [ ] For an appointment starting 11:00: completing before 11:10 is refused (message names 11:10), allowed at 11:10; no-show refused before 11:15, allowed at 11:15.
- [ ] `dr.mona`, `pat1` and `admin` cannot close `dr.ali`'s appointment; the patient's status combo offers only SCHEDULED/CANCELED.
- [ ] A completed or no-show appointment cannot be cancelled, edited or closed again; a cancelled one cannot be closed.
- [ ] After a no-show the slot stays blocked (Booked? = Yes); after a cancellation it is offered again.
- [ ] The doctor report shows NO_SHOW/COMPLETED rows; admin filters include NO_SHOW.
- [ ] Nothing closes itself — an appointment hours past its start stays SCHEDULED until a doctor acts.

## Cross-window refresh
- [ ] Every role's Appointments tab has a **Refresh** button; after the doctor closes an appointment in one window, Refresh in another shows the new status without restart.

## Medical records
- [ ] Doctor creates a record with visit date, symptoms, and diagnosis.
- [ ] Doctor updates a record created during their consultation.
- [ ] Required fields are validated; blank required fields are rejected.
- [ ] Patient sees only his own records; doctor sees all; admin sees all.
- [ ] Unauthorized user cannot view or edit restricted medical records.

## Persistence (restart the app after each)
- [ ] Added/edited/deleted users stay as left.
- [ ] Added/updated departments and doctor assignments persist.
- [ ] Booked appointments persist with duration and notes; cancelled stay cancelled; deleted stay deleted.
- [ ] Created/edited medical records persist.
- [ ] Published availability slots persist; removed ones stay removed.

## Data files
- [ ] `users.txt` 8 columns, `departments.txt` 3, `appointments.txt` 6, `medical_records.txt` 6, `availability.txt` 5 — semicolon-separated, no pipes.
- [ ] Two appointments created in a row never share an id.

## Evidence to retain
- [ ] Capture screenshots of successful role-specific screens and each major workflow.
- [ ] Keep a short test log listing tester, date, steps, expected result, actual result, and pass/fail.
- [ ] Fix any failed test and rerun the relevant smoke tests and manual checks.
