# SOEN342

SOEN342: Software Requirements and Deployment

- Huzaifa Fareed (40272738)
- Sia Shah (40275251)
- Maëlys Arnaud (40278798)

## Run the PoC

Requires JDK 17+ on PATH or configured through `JAVA_HOME`. The Maven wrapper downloads Maven and dependencies on the first run. No separate Maven installation or VS Code extension is needed.

macOS / Linux:

```bash
bash run.sh
```

Windows (PowerShell or Command Prompt):

```powershell
.\run.bat
```

Import availability with **1**. Press Enter for `availability.csv`, or enter `availability-second-clinic.csv`. Files must be inside `data/`. Register a fictional patient with **3**, then book with **6**. Each availability interval is one appointment slot. Dates use `YYYY-MM-DD`; times use 24-hour `HH:MM`.

Records are saved automatically in `data/clinic.db` and remain after exit. Existing databases gain the new tables without deleting their records. CSV import/export still covers professional availability only. Build output goes into `target/`.

## Workflows

The console starts as administrative staff. Use **22** to select an already-authorized professional or patient for the demo. The initial staff member is `Demo staff`; **24** registers another staff member. Each session shows its permitted actions. Patients can only access their own bookings and information. Professionals can record consultations for their assigned appointments and view clinical records for patients they treat. Login remains outside the PoC, as assumed in the SSDs; the session selector is not authentication.

| Options | Workflow |
|---|---|
| 1–8 | Import/export availability, register professionals and patients, add/search availability, book, export calendars |
| 9 | Create a referral to one professional or speciality |
| 10 | Record a consultation for an assigned appointment |
| 11 | Request a follow-up from an existing consultation |
| 12–13 | Cancel or reschedule an appointment |
| 14–15 | Join, remove, or change priority on a waitlist |
| 16–19 | Search patients, view administrative/clinical information, register arrival |
| 20–21 | Update a professional or delete unused availability |
| 22 | Change demo session |
| 23–24 | Manage service resources or register administrative staff |

To try the clinical workflow, book an appointment, switch to its professional with **22**, and record a consultation with **10**. Observations are required; diagnoses, treatment, follow-up requirements and notes may be left blank. Use **11** to request a follow-up, then book it through **6** in a staff or patient session. A follow-up request does not create an appointment automatically.

Waitlists accept a professional, speciality, or date range. Dates are optional for a professional or speciality. The console searches first and directs users to booking when matching availability exists. Priority is 1 (urgent), 2, or 3 (normal); equal priorities follow entry order. Cancellation checks patient conflicts and required referrals, then lists eligible patients for staff to contact. Booking after acceptance removes matching requests from the active waitlist. Rescheduling also marks requests satisfied by the new slot as booked. The PoC does not send messages or reserve a slot while someone considers an offer.

Rescheduling keeps the appointment ID, patient, professional, clinic, service and referral. Failed changes preserve the original booking. Appointments with an arrival or consultation cannot be cancelled or moved. Availability with appointment history cannot be deleted. Professionals can have multiple specialties, entered with semicolons (for example, `Cardiology; Dermatology`). Updates cannot invalidate an existing appointment's referral.

Resources are optional until assigned to a service through **23**. Configure them before booking that service. Every required resource must cover the appointment interval and be free; reservations are checked across professionals and clinics. Rescheduling moves the reservations and cancellation frees them. Professional and resource periods share the `Availability` table; each period has exactly one owner.

Consultations, follow-up requirements, waitlists, arrivals, resource reservations and activity logs are persisted with the existing records. Activity logs contain actor/action/record identifiers, not clinical notes. The diagrams retain their existing layout, with corrected fields and methods plus the supporting arrival and activity-log tables. Earlier PoC limitations are labelled historical.

## Calendar export

Use **8** to export confirmed appointments by professional, patient, or referral type. Select a start date and output path. Existing files require confirmation before replacement; an empty result creates no file. Cancelled appointments are excluded.

The sample availability is in November 2026. Use a start date such as `2026-11-01` to export sample bookings after that month. Relative output paths start at the repository folder; parent folders must already exist. Calendar files are copies and cannot be imported back into this application.

Exports include appointment IDs, times, professional type/speciality and clinic location. They exclude patient names, contact details, insurance, diagnoses and referral reasons. Professional exports use `Appointment` as the title; other exports name the treating professional. Times are converted from Montreal time to UTC using iCal4j.

## Tests

```bash
./mvnw test
```

On Windows: `.\mvnw.cmd test`.

Tests cover referrals, calendar contents/privacy, SQLite restarts, consultation access, follow-ups, cancellation, rescheduling, waitlist eligibility and ordering, arrivals, patient search, professional updates, resource conflicts, transaction rollback, and console workflows. Imports into Apple Calendar, Google Calendar and Outlook still need manual checking.

## Project documents

- [Requirements](artifacts/initial-requirements.md)
- [SSD assumptions](artifacts/assumptions-and-notes.md)
- [Class diagrams](artifacts/ClassDiagrams/README.md)
- [Team workflow](.github/CONTRIBUTING.md)
