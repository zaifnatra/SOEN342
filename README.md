# SOEN342
SOEN342: Software Requirements and Deployment

- Huzaifa Fareed (40272738)
- Sia Shah (40275251)
- Maëlys Arnaud (40278798)

## Run the PoC

Requires JDK 17 or newer. From the repository folder (or VS Code terminal):

**macOS / Linux:**

```bash
bash run.sh
```

**Windows (PowerShell or Command Prompt; no Git Bash needed):**

```powershell
.\run.bat
```

No VS Code extension is needed to run these terminal commands.

Choose option **1**, then enter a CSV filename from `data/`, without the folder path.
Press Enter for `availability.csv` (Main Clinic), or enter `availability-second-clinic.csv`
for Second Clinic. You can also place your own availability CSV in `data/`. Register a fictional patient
with **3**, then book with **6**. Set `JAVA_HOME` if your JDK is not on PATH.

Data stays in memory. CSV exports availability only, not bookings or patients.
Each availability interval is one bookable slot. This demo assumes authorized staff.

## Referral checks

The referral factory creates a `ProfessionalReferral` or `SpecialityReferral` with
exactly one required, final target stored in its subclass. Abstract `Referral` exposes
read-only target getters; the getter for the other target kind returns `null`.

With JDK 17 or newer on your PATH:

```bash
javac --release 17 -encoding UTF-8 -d out src/*.java tests/ReferralTest.java
java -cp out ReferralTest
```

## Use Cases

The [initial requirements](artifacts/initial-requirements.md) list the critical and
non-critical use cases, their descriptions, and actors.

[SSD assumptions are here](artifacts/assumptions-and-notes.md).

## Persistence artifact design

The [class diagram](artifacts/uml-class-diagram.png) and the six
[interaction diagrams](artifacts/InteractionDiagrams/) describe the **planned**
SQLite/Data Mapper design associated with [#53](https://github.com/zaifnatra/SOEN342/issues/53)
and [#63](https://github.com/zaifnatra/SOEN342/pull/63). The Java PoC above still
uses in-memory storage; these artifact changes do not implement persistence.

- The 13 mapper classes share an `AbstractMapper` and `DatabaseConnection`.
  Former whole-store lists are removed; lists returned by queries remain.
- Registration stores insurance in the Patient row and creates its ClinicalRecord
  in the same transaction. A failure rolls back both writes before reporting an error.
- Both referral variants, appointment selection, consultation recording, and the
  appointment-loading step of iCal export use database reads/writes.
- The sequence diagrams summarize prepared JDBC statements with illustrative
  SQL labels. Reads reconstruct domain objects and required associations; generated
  IDs must remain unique across restarts rather than depend on collection sizes.
- The class diagram includes the operation signatures used by these interactions,
  including appointment/speciality lookup, `createRecord(patient)`, and consultation
  creation with `additionalInformation`. Implementation must supply these operations.

The data-model update remains in #63. This design assumes its final version includes
`Professional_Speciality`, composite keys on the association tables, foreign-key
connections, and `ClinicalRecord.patientID UNIQUE`. SQLite must enforce those constraints.
The mapper APIs and transaction behavior must be reconciled with the final implementation
before treating these diagrams as implementation documentation.

All seven updated PNGs contain editable diagrams.net XML; open a PNG in diagrams.net
to edit it. SSDs and operation contracts retain their existing external workflows.

## Contributing

See the [team workflow](.github/CONTRIBUTING.md) for issue templates, PR guidance,
and the one-approval review requirement for `main`.
