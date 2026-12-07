# SSD Assumptions and Notes

These notes describe the final submission. SSD assumptions are grouped by contributor and use case.

The SSDs assume an already-authorized actor. The console selects a staff, professional, or patient session and enforces role and record-access restrictions; login and identity verification are outside the application.

## Sia

### Record Consultation

[View SSD PNG](SSDs/RecordConsultation.png)

- We assume healthcare professionals must select an existing appointment before recording a consultation.
- We assume the system checks whether the healthcare professional is authorized to access the selected appointment.
- We assume invalid consultation details can be corrected and submitted again.
- The selected appointment supplies the patient and clinical-record context; the actor does not enter a clinicalRecordID.
- Unauthorized access returns an error before consultation entry. Rejected details are not saved.
- Iteration III uses additionalInformation for free-text notes; payment and prescription tracking are excluded.

### Manage Healthcare Professional

[View SSD PNG](SSDs/ManageHealthcareProfessional.png)

- We assume administrative staff are responsible for registering and updating healthcare professional information.
- We assume registering and updating healthcare professionals can be handled within one use case, and administrative staff can choose which action to perform.
- We assume medical specialties and clinic locations already exist in the system and can be assigned to healthcare professionals.

### Request Follow-Up Appointment

[View SSD PNG](SSDs/RequestFollowUp.png)

- We assume healthcare professionals request follow-up appointments through an existing consultation.
- We assume submitting a follow-up request does not automatically schedule an appointment.
- We assume the system validates follow-up requirements and allows invalid requests to be corrected.

## Huzaifa

Modelling assumptions for the four SSDs below.

### Shared Assumptions

- The requester's identity and role are already known; login is outside these SSDs.
- Each attempt submits all necessary inputs in one system operation.
- Failed validation returns an error without creating or modifying the patient/appointment record. Activity logging can still occur.
- After a failure, the requester can correct the information and retry, or stop.

### Book Appointment

[View SSD PNG](SSDs/BookAppointment.png)

- The requester supplies the patient, professional, clinic, service, requested date/time, and referral when required in one request.
- Selecting these details happens before the illustrated request; no separate search/select operations are shown.
- The system checks patient existence and authorization during booking, so these can produce failure responses.

### Register Patient

[View SSD PNG](SSDs/RegisterPatient.png)

- The administrative staff member already has permission to register patients.
- The system generates the unique patientID and returns it after successful registration.
- Successful registration creates the patient and associated clinical record. Rejected input creates neither.
- Personal and available insurance information are submitted together.
- First name, last name, date of birth, and phone number are required. The date of birth must be valid and not in the future; the phone number must contain digits only. Insurance is optional, but both its number and type are required when supplied.

### Cancel Appointment

[View SSD PNG](SSDs/CancelAppointment.png)

- The requester already knows which appointment to cancel and supplies its appointmentID.
- Finding/selecting the appointment happens before the illustrated request.
- The system checks that the appointment exists and the requester is allowed to cancel it.

### Reschedule Appointment

[View SSD PNG](SSDs/RescheduleAppointment.png)

- Rescheduling changes only the date/time of the existing appointment.
- The patient, professional, clinic, and service remain the same.
- The requester supplies the appointmentID and proposed new date/time together.
- A failed request preserves the original date/time.
- Only confirmed appointments without an arrival or consultation may be rescheduled. Successful rescheduling preserves the appointment ID and confirmed status, rechecks conflicts and resource availability, and moves resource reservations to the new interval.

### Established Requirements (Not Assumptions)

- Patients or administrative staff can request, cancel, and reschedule appointments.
- Booking checks availability, scheduling constraints, and any required referral, then automatically confirms successful bookings.
- referralID may be omitted when the service does not require a referral.
- Insurance information is recorded when available.
- Cancellation changes the appointment status to cancelled.
- Access is restricted by role, and relevant activity is recorded.

## Maëlys

### Manage Professional Schedule

[View SSD PNG](SSDs/ManageProfessionalSchedule.png)

- We assume the modifications made to a healthcare professional schedule are Add and Delete (modify is Delete, then Add).
- We assume the system is the one validating the addition of a new schedule.
- We assume Making Availability is the same as Manage Professional Schedule.
- We assume recurring availability is stored as separate dated entries for professionals and resources, not as a recurrence pattern.

### Create Referral

[View SSD PNG](SSDs/CreateReferral.png)

- professionalID identifies the referring professional from the authenticated session.
- We assume the healthcare professional knows the patientID.
- referredTarget identifies exactly one existing medical speciality or healthcare professional; both variants use the same SSD.
- Success returns the referralID, patientID, referredTarget, and approved status, consistent with the fully dressed use case.
- Invalid input creates no referral and may be corrected and retried. Access denial ends the workflow.

## Export Appointments

[View SSD PNG](SSDs/ExportAppointmentSSD.png)

Requirements from the Iteration III handout, iCal Integration (page 3):

- Administrative staff select a professional, a patient, or a referral type. `criteriaType` identifies that category and `selection` identifies the chosen value.
- An omitted startDate defaults to today. Export matching booked appointments on or after that date, excluding cancelled appointments.
- Produce an `.ics` file. Exclude RAMQ numbers, insurance information, diagnoses, and other confidential medical details from every export.
- Also exclude patient names when exporting a professional's calendar. The feature exports a file for later import; it does not directly send data to a calendar service.

Existing SSD choices retained and clarified:

- No matching appointments produces a dedicated response instead of a successful-file confirmation.
- Invalid export inputs or file-creation failure produce a failure response with a reason.
- The actor is already authenticated and authorized; login is outside the SSD.

## Waitlist domain model

- We assume professional and specialty waitlist entries may include a date range.
- We assume DateRangeWaitlistEntry requires only a date range, without a professional or specialty.

## Console and persistence

- The console starts in the administrative staff session. Staff, professionals, and patients have separate menus and record-access restrictions. Switching sessions selects an already-authorized actor for the demonstration; it is not authentication.
- Professionals can create referrals, record consultations for their assigned appointments, request follow-ups, and view clinical records for patients they treat. Patients can access only their own bookings and information. Calendar export is available to staff.
- Application records are stored in SQLite at `data/clinic.db` and retained across restarts. CSV import is explicit and is not needed to reload saved records.
- Patients, referrals, appointments, consultations, follow-ups, waitlists, arrivals, resource reservations, and activity logs are persisted. Activity logs record actor, action, and record identifiers rather than clinical notes.
- Booking, cancellation, and rescheduling use mapper operations to validate constraints and save related changes transactionally. Failed changes preserve the original booking. Professional updates cannot invalidate referrals used by existing bookings; availability with appointment history cannot be deleted.
- Cancellation checks eligible waitlisted patients for staff to contact by phone. Booking or rescheduling into a matching slot marks applicable waitlist requests as booked. Staff can remove requests or change their priority.
- Payment, invoice, and prescription tracking are excluded. Consultation `additionalInformation` stores free-text notes for additional details.

## Scheduling and clinical workflow details

- Professionals can have multiple specialties. Referral and waitlist matching accepts any assigned specialty. CSV lists multiple specialties separated by semicolons within the Specialty field.
- Each availability belongs to exactly one professional schedule or resource. Professional intervals are individual appointment slots; a resource interval can cover several consecutive appointments. Booking and rescheduling check every required resource and reject overlaps.
- Professional and specialty waitlist requests may omit dates. Date-range requests require both dates. The console searches matching availability first and creates the request only when no matching free slot exists. Priority is 1 (urgent), 2, or 3 (normal), then entry order.
- Registration creates a patient and their clinical record together. Each appointment can have one consultation, recorded only once its scheduled start time has been reached in Montreal time. Observations are required; diagnoses, treatment, follow-up requirements and additional notes can be blank. Follow-up requests update the consultation and are booked separately.
- Arrival can only be registered on the appointment date, using Montreal time. An appointment with an arrival or consultation cannot be cancelled or rescheduled. Availability with appointment history cannot be deleted. An active resource reservation prevents deletion of its availability. Specialty changes that invalidate an existing appointment referral are rejected.
- Staff contact eligible waitlist candidates and use normal booking after acceptance; the application sends no notifications and does not hold an offered slot. Waitlist entries managed by staff retain the staff association. Appointments do not store a staff reference.

## Availability CSV

- Import asks for a filename within `data/`, defaulting to `availability.csv` (Main Clinic) on Enter. `availability-second-clinic.csv` provides Second Clinic data.
- Import creates the professionals, specialties, clinics, and schedules referenced by the availability rows. An omitted `Clinic` column means Main Clinic.
- CSV import/export covers professional availability only, including booked intervals on export. It does not import or export patients, referrals, appointment records, or waitlist requests; those records are managed through the console and saved in SQLite.
- Import adds validated availability to the existing database. Restarting does not clear saved data, and importing the same availability again skips duplicates.

## Calendar export behaviour and validation

- Staff select exactly one professional, patient, or referral kind (`ProfessionalReferral` or `SpecialityReferral`). Referrals can be created through the professional menu.
- Export reads persisted bookings as well as bookings made in the current session. Only confirmed appointments on or after the selected start date are included; cancelled appointments are excluded.
- Appointment dates/times and the default start date use `America/Montreal`. Start-date filtering includes that entire date and later dates. Output times are UTC.
- Every export includes the appointment identifier, times, professional type and specialties, and clinic address. Professional calendars use `Appointment` as the event title; patient and referral-type exports name the treating professional in the title. Patient names, contact and insurance information, diagnoses, and referral reasons are omitted in every mode.
- No matches produces a message and leaves the output file untouched. The console confirms overwrites. Custom output folders must already exist and be writable.
- Calendar export creates a local `.ics` file for manual import into a calendar application. It does not synchronize online calendars or restore application data. Cancellation does not update previously exported files or imported events.
- Appointment IDs are persisted and used in calendar UIDs, so re-exporting the same appointment preserves its identity across application restarts.
- Imports into Apple Calendar, Google Calendar, and Outlook remain unverified. Automated parsing and console tests do not replace these application-level checks.
