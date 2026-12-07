# SOEN342

SOEN342: Software Requirements and Deployment

- Huzaifa Fareed (40272738)
- Sia Shah (40275251)
- Maëlys Arnaud (40278798)

## Run the PoC

### First-time setup

1. Install **JDK 17** (or a newer JDK), for example [Eclipse Temurin](https://adoptium.net/installation/). Choose the **JDK**, which includes the Java compiler.
2. Set `JAVA_HOME` to the JDK installation folder (not its `bin` folder), and add that JDK's `bin` folder to `PATH`. Reopen your terminal after changing environment variables; restart VS Code if using its terminal.
3. Open a terminal in the repository folder containing `pom.xml`, `mvnw`, and `mvnw.cmd`, then check the setup:

macOS / Linux:

```bash
java -version
javac -version
./mvnw -v
```

Windows (PowerShell or Command Prompt):

```powershell
java -version
javac -version
.\mvnw.cmd -v
```

The Java and compiler versions must be **17 or newer**. Also check the **Java version** and **Java home** reported by the wrapper: those identify the JDK Maven actually uses and may differ from `java -version` if `JAVA_HOME` points to another installation.

The included [Maven wrapper](https://maven.apache.org/tools/wrapper/) downloads Maven automatically; the first build also downloads dependencies, so internet access is required for initial setup. No separate Maven installation or VS Code extension is needed. Use `./mvnw` or `.\mvnw.cmd` for Maven commands in this project.

### Start the application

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

The supplied `availability.csv` contains the eight sample slots from Iteration II, page 4. Import it once to create the professionals, specialties, clinic and availability. Register patients, book appointments and add waitlist requests through the menus; the handout's patient, booking and waitlist tables are not supported CSV import formats. Iteration III adds persistence, so restarting keeps this data rather than starting empty again.

### Reset the database (start fresh)

Exit the application with **0** in every terminal running it, then run one command from the project folder. **This permanently deletes all saved app records**, including patients, bookings and imported availability. Copy `data/clinic.db` elsewhere first if you want to keep a backup.

macOS / Linux (including the VS Code terminal):

```bash
bash reset-db.sh
```

Windows (PowerShell or Command Prompt):

```powershell
.\reset-db.bat
```

These scripts remove `data/clinic.db` and its SQLite journal files; CSV files are kept. No additional tools are required, and running the command again on an already-reset database is safe. Start the app with `bash run.sh` or `.\run.bat` to recreate the database, then use **1** to import availability again.

### Setup troubleshooting

- **`mvn: command not found` / `mvn` is not recognized:** use `./mvnw -v` on macOS/Linux or `.\mvnw.cmd -v` on Windows from the repository folder. A global `mvn` command is not required.
- **`release version 17 not supported`:** Maven is using a JDK that cannot compile for Java 17. Check the wrapper's `-v` output, install JDK 17 if needed, and update `JAVA_HOME` and `PATH` to that installation. Reopen the terminal, verify the version again, and retry the run command above.
- **`java` / `javac` is not found, or `JAVA_HOME` is invalid:** install a JDK and ensure `JAVA_HOME` points to its installation folder and `PATH` includes its `bin` folder.
- **Maven suggests `-X`:** first check the Java version as above. If the build still fails, run `./mvnw -X compile` on macOS/Linux or `.\mvnw.cmd -X compile` on Windows to get the full debug log.

On macOS, after installing JDK 17, select it in the same terminal where you run the app (including VS Code):

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
export PATH="$JAVA_HOME/bin:$PATH"
bash mvnw -v
bash run.sh
```

Confirm the wrapper reports **Java version: 17** (or newer). Keep the `=` immediately after `JAVA_HOME`, with no spaces around it. These settings apply to the current terminal session.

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

Consultations, follow-up requirements, waitlists, arrivals, resource reservations and activity logs are persisted with the existing records. Activity logs contain actor/action/record identifiers, not clinical notes. The diagrams retain their existing layout, with corrected fields and methods plus the supporting arrival and activity-log tables. Earlier PoC limitations are labelled historical.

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

## Project documents

- [Requirements](artifacts/initial-requirements.md)
- [SSD assumptions](artifacts/assumptions-and-notes.md)
- [Class diagrams](artifacts/ClassDiagrams/README.md)
- [Team workflow](.github/CONTRIBUTING.md)


## User Guide

For console menu descriptions, step-by-step workflows, input formats, file handling and troubleshooting, refer to the [Console User Guide](USER_GUIDE.md).
