# SSD Assumptions and Notes

Assumptions and notes are grouped by contributor and SSD.

Note that all SSD assume that the actor is already logged in.

## Sia

### Record Consultation

[View SSD PNG](SSDs/RecordConsultation.png)

- We assume healthcare professionals must select an existing appointment before recording a consultation.
- We assume the system checks whether the healthcare professional is authorized to access the selected appointment.
- We assume invalid consultation details can be corrected and submitted again.
- The selected appointment supplies the patient and clinical-record context; the actor does not enter a clinicalRecordID.
- Unauthorized access returns an error before consultation entry. Rejected details are not saved.
- Iteration III uses additionalInformation for free-text notes; payment and prescription tracking are excluded.

### Issue Prescription (excluded from Iteration III)

Historical Iteration I notes; prescription tracking is excluded from the current scope.

- We assume healthcare professionals can start a prescription from an existing consultation.
- We assume medications are added individually, and the prescription is only issued once the healthcare professional finishes adding medications.
- We assume the system validates medication details before adding them to the prescription.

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

Draft modelling assumptions for the four SSDs below.

### Shared Assumptions

- The requester's identity and role are already known; login is outside these SSDs.
- Each attempt submits all necessary inputs in one system operation.
- Failed validation returns an error without creating or modifying the patient/appointment record. Activity logging can still occur.
- After a failure, the requester can correct the information and retry, or stop.

### Book Appointment

[View SSD PNG](https://github.com/zaifnatra/SOEN342/blob/c4b0b74dd05a6b7e21ca1e9fd9a6000beb3aa345/artifacts/SSDs/BookAppointment.png)

- The requester supplies the patient, professional, clinic, service, requested date/time, and referral when required in one request.
- Selecting these details happens before the illustrated request; no separate search/select operations are shown.
- The system checks patient existence and authorization during booking, so these can produce failure responses.

### Register Patient

[View SSD PNG](SSDs/RegisterPatient.png)

- The administrative staff member already has permission to register patients.
- The system generates the unique patientID and returns it after successful registration.
- Successful registration creates the patient and associated clinical record. Rejected input creates neither.
- Personal and available insurance information are submitted together.
- Exact required personal fields and validation rules still need team agreement.

### Cancel Appointment

[View SSD PNG](https://github.com/zaifnatra/SOEN342/blob/c4b0b74dd05a6b7e21ca1e9fd9a6000beb3aa345/artifacts/SSDs/CancelAppointment.png)

- The requester already knows which appointment to cancel and supplies its appointmentID.
- Finding/selecting the appointment happens before the illustrated request.
- The system checks that the appointment exists and the requester is allowed to cancel it.

### Reschedule Appointment

[View SSD PNG](https://github.com/zaifnatra/SOEN342/blob/c4b0b74dd05a6b7e21ca1e9fd9a6000beb3aa345/artifacts/SSDs/RescheduleAppointment.png)

- Rescheduling changes only the date/time of the existing appointment.
- The patient, professional, clinic, and service remain the same.
- The requester supplies the appointmentID and proposed new date/time together.
- A failed request preserves the original date/time.
- We have not specified whether rescheduling changes the appointment's status.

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

## Iteration III — Export Appointments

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

## Iteration II domain model

- We assume professional and specialty waitlist entries may include a date range.
- We assume DateRangeWaitlistEntry requires only a date range, without a professional or specialty.

## Iteration II PoC editing assumptions (historical)

- Referral creation is not exposed in the Iteration II PoC menu. Test booking with
  General consultation; specialist consultations still require a referral and cannot
  be booked through this menu without one. Referral classes remain in the code skeleton.
- The PoC assumes a successful workflow: callers do not use setters to change published
  availability or a referral target already used in a booking. Lock flags are omitted;
  setters validate their inputs but do not recheck existing bookings or schedule conflicts.

## Iteration II PoC CSV assumptions (historical)

- Import asks only for a filename within `data/`, defaulting to `availability.csv`
  (Main Clinic) on Enter. `availability-second-clinic.csv` provides Second Clinic data.
  Users can add other availability CSVs to `data/` and enter their filenames.
- Import creates the professionals, specialties, clinics and schedules referenced by the
  availability rows. An omitted `Clinic` column means Main Clinic.
- The PoC imports availability only. The handout's booked-appointment and waiting-list
  tables are additional examples, not implemented import formats. Patients are registered
  and appointments are booked through the menu; waitlist implementation is deferred.
- Session data starts empty. Import is explicit, and export saves availability only,
  including booked intervals, without saving patients, referrals or appointment records.

## Iteration III console and calendar export assumptions

- Identity is already authenticated outside the PoC. The demo session selector chooses an existing staff member, professional, or patient; it is not a login mechanism. Menu access is checked by role, patient actions are limited to their own records, and consultation access requires a treating relationship.
- SQLite preserves patients, clinical records, professionals, specialties, clinics, schedules, availability, appointments, referrals, consultations, follow-ups, waitlists, staff, resources, arrivals and activity logs between runs. Existing databases are migrated without resetting their records.
- Professionals can have multiple specialties. Referral and waitlist matching accepts any assigned specialty. CSV lists multiple specialties separated by semicolons within the Specialty field.
- Each availability belongs to exactly one professional schedule or resource. Professional intervals are individual appointment slots; a resource interval can cover several consecutive appointments. Booking and rescheduling check every required resource and reject overlaps.
- Professional and specialty waitlist requests may omit dates. Date-range requests require both dates. The console searches matching availability first and creates the request only when no matching free slot exists. Priority is 1 (urgent), 2, or 3 (normal), then entry order.
- Cancellation checks eligible waitlisted patients. Staff contact candidates and use normal booking after acceptance; the PoC sends no notifications and does not hold an offered slot. Waitlist entries managed by staff retain the staff association. Appointments do not store a staff reference.
- Registration creates a patient and their clinical record together. Each appointment can have one consultation, recorded only once its scheduled start time has been reached in Montreal time. Observations are required; diagnoses, treatment, follow-up requirements and additional notes can be blank. Follow-up requests update the consultation and are booked separately.
- Arrival can only be registered on the appointment date, using Montreal time. An appointment with an arrival or consultation cannot be cancelled or rescheduled. Availability with appointment history cannot be deleted. An active resource reservation prevents deletion of its availability. Specialty changes that invalidate an existing appointment referral are rejected.
- Prescription and payment tracking are excluded. Additional information is stored as free text. Staff actions and record access are logged without copying clinical notes into the log.
- Calendar export selects one professional, patient, or referral kind (`ProfessionalReferral` or `SpecialityReferral`). It reads persisted confirmed appointments; an omitted start date means today. Appointment dates use `America/Montreal`, and exported times use UTC.
- Exports include appointment identifiers, times, professional type/specialties and clinic location. Professional exports use a neutral title; other exports name the treating professional. Patient names, contact details, insurance, diagnoses and referral reasons are excluded.
- No matching appointments leaves the output file untouched. Overwrites require confirmation, and custom output folders must exist. Calendar files are snapshots for manual import, not synchronization or database backups.
- Automated tests parse and validate the calendars. Import checks in Apple Calendar, Google Calendar and Outlook remain manual validation.
