# SOEN342
SOEN342: Software Requirements and Deployment

- Huzaifa Fareed (40272738)
- Sia Shah (40275251)
- Maëlys Arnaud (40278798)

## Run the PoC

Requires JDK 17+ on PATH or configured through `JAVA_HOME`. The included Maven wrapper downloads Maven and dependencies automatically on the first run, which requires internet access. No separate Maven installation is needed. Build output goes into `target/`. From the repository folder (or VS Code terminal):

**macOS / Linux:**

```bash
bash run.sh
```

**Windows (PowerShell or Command Prompt; no Git Bash needed):**

```powershell
.\run.bat
```

No VS Code extension is needed to run these terminal commands.
Use a JDK (which includes `javac`), not just a Java runtime. If setting `JAVA_HOME`,
point it to the JDK installation directory, not its `bin/` folder.

Choose option **1**, then enter a CSV filename from `data/`, without the folder path.
Press Enter for `availability.csv` (Main Clinic), or enter `availability-second-clinic.csv`
for Second Clinic. You can also place your own availability CSV in `data/`. Register a fictional patient
with **3**, then book with **6**. Set `JAVA_HOME` if your JDK is not on PATH.

Application records are stored in `data/clinic.db` using SQLite and remain available
between runs. CSV exports availability only, not bookings or patients. The `.db` file
is created automatically when the application starts.
Each availability interval is one bookable slot. The console is operated by an
already-authorized administrative staff member; authentication and role identification
are preconditions outside this workflow, not checks implemented by the console.
See the [Iteration III console assumptions](artifacts/assumptions-and-notes.md#iteration-iii-console-and-calendar-export-assumptions).

## Referral checks

The referral factory creates a `ProfessionalReferral` or `SpecialityReferral` with
exactly one required, final target stored in its subclass. Abstract `Referral` exposes
read-only target getters; the getter for the other target kind returns `null`.

Run all tests, including the existing referral checks and calendar export tests:

```bash
./mvnw test
```

On Windows: `.\mvnw.cmd test`.

## iCalendar Export

The system supports exporting booked appointments to an iCalendar (.ics) file using the Gateway design pattern.

### How to export appointments

First import or create availability, register a fictional patient, and book a
General consultation in the same session. Availability alone is not an appointment.
Enter the displayed list numbers when selecting records. Dates use `YYYY-MM-DD`;
times entered when creating availability use 24-hour `HH:MM`.

1. Run the application.
2. Select option 8 (Export booked appointments to iCalendar).
3. Select one of the following export types:
   - By healthcare professional
   - By patient
   - By referral type (professional or speciality)
4. Select the corresponding professional, patient or referral type.
5. Enter a start date in YYYY-MM-DD format or press Enter to use today's date.
6. Enter an output filename or press Enter to use `appointments.ics`.

Only confirmed appointments occurring on or after the selected start date are exported. If no appointments match, the console reports this and no file is created or overwritten. Existing output files require confirmation before replacement.

The sample CSV contains November 2026 dates. To export a booking made from those
slots after those dates have passed, enter a start date such as `2026-11-01`.
The default file is saved in the repository folder. Relative paths are resolved
there too; any parent folder in a custom path must already exist and be writable.
The console appends `.ics` if needed. Exported files remain after exit, but they
are calendar copies, not a backup that this application can reload.

### Confidentiality

All three export modes include the appointment identifier and times, a description
with the treating professional's type and specialty, and the appointment's clinic
name/address in the calendar location field. Professional exports use `Appointment`
as the title; patient and referral exports name the treating professional (for example,
`Appointment with Dr Alex One`). Patient names, patient contact information, insurance
information, diagnoses, and referral reasons are excluded from every export.

Appointment times are converted from the Montreal time zone to UTC. The generated file can be imported into external calendar applications such as Apple Calendar.

### Implementation

- `CalendarExportController.java`: Handles appointment retrieval and filtering.
- `CalendarExportGateway.java`: Adapts appointments to iCal4j 4.2.5 calendar/events, validates them, and writes the iCalendar file. Library-specific objects stay inside this Gateway.
- `Console.java`: Provides the calendar export menu and handles user input.
- `CalendarExportTest.java`: Tests calendar export functionality.

### Testing

Run only the calendar export tests:

```bash
./mvnw -Dtest=CalendarExportTest test
```

On Windows: `.\mvnw.cmd -Dtest=CalendarExportTest test`.

Tests parse and validate the generated calendars and check exact appointment selection, cancellation exclusion, inclusive date boundaries, professional/clinic details and privacy for all export modes, winter/summer UTC conversion, text escaping, stable IDs across repeated exports, and failure/empty-result handling.

Manual import checks remain pending for Apple Calendar, Google Calendar, and Outlook. Export fictional appointments through option 8, import the file into a test calendar, and verify event count, title, times, and privacy. Check both winter and summer dates: a 09:00 Montreal appointment is 14:00 UTC in winter and 13:00 UTC in summer.

### Integration limitations

- Appointment status supports `confirmed` and `cancelled`, and exports exclude cancelled records.
  The console cancellation and waitlist workflows are separate work; they are not included in this export PR.
- The PoC persists its implemented patient, professional, clinic, schedule, availability,
  referral, service, and appointment data in SQLite. The schema does not yet cover
  waitlists, resources, consultations, clinical records, or administrative staff.
- The console assumes authorized staff and does not enforce roles.
- Referral export is tested with constructed referrals; the console does not yet create/import them.
- Appointment IDs are persisted and remain stable across application restarts.

## Use Cases

The [initial requirements](artifacts/initial-requirements.md) list the critical and
non-critical use cases, their descriptions, and actors.

[SSD assumptions are here](artifacts/assumptions-and-notes.md).

[Class diagrams and mapper connections](artifacts/ClassDiagrams/README.md).

## Contributing

See the [team workflow](.github/CONTRIBUTING.md) for issue templates, PR guidance,
and the one-approval review requirement for `main`.
