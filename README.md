# SOEN342

SOEN342: Software Requirements and Deployment

- Huzaifa Fareed (40272738)
- Sia Shah (40275251)
- Maëlys Arnaud (40278798)

## Demo video

Watch the [SOEN342 demo on YouTube](https://www.youtube.com/watch?v=ou42mqNCek4).

## Project documents

- [Requirements](artifacts/initial-requirements.md)
- [SSD assumptions](artifacts/assumptions-and-notes.md)
- [Interaction diagrams](artifacts/InteractionDiagrams/README.md)
- [Class diagrams](artifacts/ClassDiagrams/README.md)
- [Team workflow](.github/CONTRIBUTING.md)

## Run the PoC

### First-time setup

Install [JDK 17](https://adoptium.net/temurin/releases/?version=17); Maven downloads automatically on the first run (internet required).

### Start the application

From the project folder, run `bash run.sh` on macOS/Linux or `.\run.bat` on Windows.

Import availability with **1**. Press Enter for `availability.csv`, or enter `availability-second-clinic.csv`. Files must be inside `data/`. Register a fictional patient with **3**, then book with **6**. Each availability interval is one appointment slot. Dates use `YYYY-MM-DD`; times use 24-hour `HH:MM`.

Records are saved automatically in `data/clinic.db` and remain after exit. Existing databases gain the new tables without deleting their records. CSV import/export still covers professional availability only. Build output goes into `target/`.

The supplied `availability.csv` contains the eight sample slots from Iteration II, page 4. Import it once to create the professionals, specialties, clinic and availability. Register patients, book appointments and add waitlist requests through the menus; the handout's patient, booking and waitlist tables are not supported CSV import formats. Iteration III adds persistence, so restarting keeps this data rather than starting empty again.

### Reset the database

Close the app, then run `bash reset-db.sh` on macOS/Linux or `.\reset-db.bat` on Windows from the project folder; **all saved records are deleted**, but CSV files are kept.

## User Guide

For console menu descriptions, step-by-step workflows, input formats, file handling and troubleshooting, refer to the [Console User Guide](USER_GUIDE.md).

## Workflows

The console starts as administrative staff. Choose **Switch role** to select an already-authorized professional or patient for the demo (**20** in the staff menu). The initial staff member is `Demo staff`; **19** in the staff menu registers another staff member. Each role has its own menu numbered consecutively from **1**. **0** always exits; use the numbers displayed for your current role. Patients can only access their own bookings and information. Professionals can record consultations for their assigned appointments and view clinical records for patients they treat. Login remains outside the PoC, as assumed in the SSDs; the session selector is not authentication.

Staff menu:

| Options | Workflow |
|---|---|
| 1–8 | Import/export availability, register professionals and patients, add/search availability, book, export calendars |
| 9–10 | Cancel or reschedule an appointment |
| 11–12 | Join, remove, or change priority on a waitlist |
| 13–15 | Search patients, view administrative information, register arrival |
| 16–17 | Update a professional or delete unused availability |
| 18–19 | Manage service resources or register administrative staff |
| 20 | Switch role |

Professional menu: **1** Create referral, **2** Record consultation, **3** Request follow-up, **4** View clinical record, **5** Search availability, **6** Switch role.

Patient menu: **1** Book appointment, **2** Cancel appointment, **3** Reschedule appointment, **4** Join waitlist, **5** View my information, **6** Search availability, **7** Switch role.

To try the clinical workflow, book an appointment, choose **Switch role**, select its professional, and choose **2. Record consultation**. Observations are required; diagnoses, treatment, follow-up requirements and notes may be left blank. Use **3** in the professional menu to request a follow-up, then choose **Book appointment** in a staff or patient session. A follow-up request does not create an appointment automatically.

During booking, choose **0. No suitable slot** if none of the listed slots works. When there are no slots, this step is automatic. Choose **Join waitlist** or **Return to main menu**; joining keeps the patient already selected for booking. The separate **Join waitlist** menu option is also available.

Waitlists accept a professional, speciality, or date range. Dates are optional for a professional or speciality. The console searches first and directs users to booking when matching availability exists. Priority is 1 (urgent), 2, or 3 (normal); equal priorities follow entry order. Cancellation checks patient conflicts and required referrals, then lists eligible patients for staff to contact. Booking after acceptance removes matching requests from the active waitlist. Rescheduling also marks requests satisfied by the new slot as booked. The PoC does not send messages or reserve a slot while someone considers an offer.

To see suggested patients, choose **9. Cancel appointment** in the **Staff** menu and select a booking. The eligible waitlist appears immediately after cancellation, above the next main menu. Staff contact those patients in order, then use **6. Book appointment** after acceptance. A patient cancelling their own appointment sees only the eligible count. **12. Manage waitlist** lists all waiting requests for removal or priority changes, not suggestions for a specific slot.

Rescheduling keeps the appointment ID, patient, professional, clinic, service and referral. Failed changes preserve the original booking. Appointments with an arrival or consultation cannot be cancelled or moved. Availability with appointment history cannot be deleted. Professionals can have multiple specialties, entered with semicolons (for example, `Cardiology; Dermatology`). Updates cannot invalidate an existing appointment's referral.

Resources are optional until assigned to a service through **18** in the staff menu. Configure them before booking that service. Every required resource must cover the appointment interval and be free; reservations are checked across professionals and clinics. Rescheduling moves the reservations and cancellation frees them. Professional and resource periods share the `Availability` table; each period has exactly one owner.

Consultations, follow-up requirements, waitlists, arrivals, resource reservations and activity logs are persisted with the existing records. Activity logs contain actor/action/record identifiers, not clinical notes. The final artifacts are linked below.

## Calendar export

Use **8** in the staff menu to export confirmed appointments by professional, patient, or referral type. Select a start date and output path. Existing files require confirmation before replacement; an empty result creates no file. Cancelled appointments are excluded.

The sample availability is in November 2026. Use a start date such as `2026-11-01` to export sample bookings after that month. Relative output paths start at the repository folder; parent folders must already exist. Calendar files are copies and cannot be imported back into this application.

Exports include appointment IDs, times, professional type/speciality and clinic location. They exclude patient names, contact details, insurance, diagnoses and referral reasons. Professional exports use `Appointment` as the title; other exports name the treating professional. Times are converted from Montreal time to UTC using iCal4j.

## Tests

```bash
./mvnw test
```

On Windows: `.\mvnw.cmd test`.

Tests cover referrals, calendar contents/privacy, SQLite restarts, consultation access, follow-ups, cancellation, rescheduling, waitlist eligibility and ordering, arrivals, patient search, professional updates, resource conflicts, transaction rollback, and console workflows. Imports into Apple Calendar, Google Calendar and Outlook still need manual checking.

## Final submission artifacts

All files in `artifacts/` are final for Iteration IV. They are linked below.

| Artifact | Final version |
|---|---|
| Requirements analysis | [Requirements](artifacts/initial-requirements.md) |
| Use-case diagram | [Use-case diagram](artifacts/use-case-diagram.png) |
| UML domain model | [Domain model](artifacts/uml-domain-model.png) |
| Fully dressed use cases | [Book Appointment](artifacts/FullyDressedUseCases/BookAppointment.md), [Create Referral](artifacts/FullyDressedUseCases/CreateReferral.md), [Record Consultation](artifacts/FullyDressedUseCases/RecordConsultation.md) |
| System sequence diagrams | [SSDs](artifacts/SSDs/) |
| System operation contracts | [Operation contracts](artifacts/SystemOperationContracts/) |
| Modelling assumptions | [Assumptions and notes](artifacts/assumptions-and-notes.md) |
| UML interaction diagrams | [Interaction diagrams](artifacts/InteractionDiagrams/) |
| UML class diagrams | [Main class diagram](artifacts/ClassDiagrams/uml-class-diagram.png), [mapper connections](artifacts/ClassDiagrams/mapper-connections.png), [reading guide](artifacts/ClassDiagrams/README.md) |
| System data model | [Data model](artifacts/system-data-model.png) |
| OCL constraints | [Object Constraint Language](artifacts/object-constraint-language.pdf) |
| Final implementation | [Source code](src/), [tests](tests/), and the run instructions above |

[Team workflow](.github/CONTRIBUTING.md) describes the contribution process.
