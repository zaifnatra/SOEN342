
# Appointment Tracking System — Console User Guide

## 1. Getting Started

This guide provides instructions for using the Appointment Tracking System through its console interface.

Follow the installation and startup instructions in the [README](README.md).

On macOS or Linux, the application can be started from the project root directory using:

```bash
bash run.sh
```

The application initially opens in the Staff role. Enter the number corresponding to the desired menu option. Select `0` to exit the application.

### 1.1 Input Formats

| Input | Format | Example |
| --- | --- | --- |
| Date | YYYY-MM-DD | 2026-11-02 |
| Time | HH:MM (24-hour format) | 09:00 |
| Telephone | Digits only | 5145550123 |
| Multiple specialities | Semicolon-separated | Cardiology; Dermatology |
| Menu selection | Displayed list number | 1 |
| Overwrite confirmation | yes/no | yes |
| CSV filename | .csv extension | availability.csv |
| Calendar filename | .ics extension | appointments.ics |

When selecting an existing patient, professional, appointment or clinic, enter the displayed list number rather than the name or internal identifier.

## 2. Console Menus

The application provides different menu options depending on the current role.

### 2.1 Administrative Staff

| Option | Function | Description |
| --- | --- | --- |
| 1 | Import availability CSV | Imports professional availability from a CSV file. |
| 2 | Register professional and workplace | Registers a healthcare professional and their workplace information. |
| 3 | Register patient | Registers a new patient with personal and optional insurance information. |
| 4 | Add availability | Creates an availability slot for a healthcare professional. |
| 5 | Search availability | Searches available slots using professional, clinic, speciality and date filters. |
| 6 | Book appointment | Books an available appointment for a patient. |
| 7 | Export availability CSV | Exports availability information to a CSV file. |
| 8 | Export appointments to calendar | Exports booked appointments in iCalendar format. |
| 9 | Cancel appointment | Cancels an existing appointment. |
| 10 | Reschedule appointment | Changes an existing appointment to another available slot. |
| 11 | Join waitlist | Adds a patient to a waitlist. |
| 12 | Manage waitlist | Manages existing waitlist entries. |
| 13 | Search patients | Searches registered patient records. |
| 14 | View administrative information | Displays administrative information. |
| 15 | Register patient arrival | Records a patient's arrival for an appointment. |
| 16 | Update professional | Updates existing healthcare professional information. |
| 17 | Delete availability | Removes an availability slot. |
| 18 | Manage service resources | Manages resources associated with medical services. |
| 19 | Register administrative staff | Registers a new administrative staff member. |
| 20 | Switch role | Changes the current session role. |
| 0 | Exit | Closes the application. |

### 2.2 Healthcare Professional

| Option | Function | Description |
| --- | --- | --- |
| 1 | Create referral | Creates a referral for a patient. |
| 2 | Record consultation | Records information about a patient consultation. |
| 3 | Request follow-up | Requests a follow-up appointment for a patient. |
| 4 | View clinical record | Displays a patient's clinical record. |
| 5 | Search availability | Searches available appointment slots. |
| 6 | Switch role | Changes the current session role. |
| 0 | Exit | Closes the application. |

### 2.3 Patient

| Option | Function | Description |
| --- | --- | --- |
| 1 | Book appointment | Books an available appointment. |
| 2 | Cancel appointment | Cancels an existing appointment. |
| 3 | Reschedule appointment | Changes an existing appointment. |
| 4 | Join waitlist | Requests placement on a waitlist. |
| 5 | View my information | Displays the patient's information. |
| 6 | Search availability | Searches available appointment slots. |
| 7 | Switch role | Changes the current session role. |
| 0 | Exit | Closes the application. |

### 2.4 Switching Roles

The application supports three roles: Staff, Professional and Patient.

1. Select `Switch role` from the current main menu.
2. Select the desired role:
   - `1. Staff`
   - `2. Professional`
   - `3. Patient`
3. Select the corresponding registered individual using their displayed list number.

The application updates the current session and displays only the menu options available to the selected role.

Role switching simulates an already-authorized actor for demonstration purposes. It is not a login or authentication mechanism.

## 3. Basic Workflows

The following examples assume that the application is running in the Staff role.

The examples use fictional patient information. Displayed list numbers and generated identifiers may differ depending on the current database contents.

### 3.1 Importing Sample Availability

1. Select `1. Import availability CSV`.
2. Enter `availability.csv` or press Enter to use the default filename.
3. The application imports the availability records.

Example:

```text
CSV filename in data/ (Enter = availability.csv): availability.csv
```

On a fresh database, the expected output is:

```text
Imported 8 new slots (duplicates skipped).
```

Importing the same file again produces:

```text
Imported 0 new slots (duplicates skipped).
```

Repeated imports skip duplicate availability slots.

CSV input files must be located in the `data/` directory. Enter the filename when prompted.

### 3.2 Registering a Patient

1. Select `3. Register patient`.
2. Enter the patient's first name.
3. Enter the patient's last name.
4. Enter the date of birth in YYYY-MM-DD format.
5. Enter the telephone number using digits only.
6. Enter the RAMQ/private insurance number or press Enter if unavailable.

Example:

```text
First name: Alex
Last name: Martin
Date of birth: 2003-12-15
Telephone: 5145550123
RAMQ/private insurance number (Enter if none):
```

Expected output:

```text
Registered Alex Martin | 5145550123
```

The telephone number is required, while insurance information is optional.

After successful registration, the application returns to the main menu.

### 3.3 Searching for Availability

1. Select `5. Search availability`.
2. Select a healthcare professional or enter `0` to search all professionals.
3. Select a clinic or enter `0` to search all clinics.
4. Select a speciality or enter `0` to search all specialities.
5. Enter the first and last search dates in YYYY-MM-DD format.

Example using the imported sample availability:

```text
Professional (0 = all): 0
Clinic (0 = all): 0
Speciality (0 = all): 0
First date to search: 2026-11-01
Last date: 2026-11-30
```

Expected output, assuming none of the sample slots have been booked:

```text
1. 2026-11-02 09:00–09:30 | Amélie Tremblay | Family Medicine | Main Clinic
2. 2026-11-02 09:30–10:00 | Amélie Tremblay | Family Medicine | Main Clinic
3. 2026-11-02 10:00–11:00 | Marc Bouchard | Cardiology | Main Clinic
4. 2026-11-02 11:00–11:30 | Sophie Gagnon | Primary Care | Main Clinic
5. 2026-11-03 13:00–13:30 | Nadia Haddad | Dermatology | Main Clinic
6. 2026-11-03 13:30–14:00 | Nadia Haddad | Dermatology | Main Clinic
7. 2026-11-04 08:00–08:45 | David Roy | Orthopedics | Main Clinic
8. 2026-11-04 14:00–15:00 | Marc Bouchard | Cardiology | Main Clinic
```

Both search dates are inclusive. To search for availability on a single day, enter the same date twice.

The last date must be on or after the first date.

### 3.4 Booking an Appointment

Before booking an appointment, ensure that at least one patient is registered and availability slots have been imported or created.

1. Select `6. Book appointment`.
2. Select the patient using the displayed list number.
3. Select an available appointment slot.
4. Select the type of consultation:
   - `1. General consultation (no referral required)`
   - `2. Specialist consultation (referral required)`
5. Provide an eligible referral if required.

Example:

```text
Patient to book for: 1
Appointment slot (0 = no suitable slot): 1
Type of consultation: 1
```

In this example, the patient books a general consultation with Amélie Tremblay at Main Clinic on November 2, 2026, from 09:00 to 09:30.

Expected output:

```text
Appointment confirmed: AP-<generated ID> | Alex Martin |
2026-11-02 09:00–09:30 | Amélie Tremblay | Family Medicine |
Main Clinic | General consultation | confirmed
```

The appointment identifier is generated automatically and differs for each booking.

If no suitable appointment slot is available, select `0` when prompted to choose a slot.

After successful booking, the application returns to the main menu.

### 3.5 Exporting Appointments to iCalendar

Before exporting, ensure that at least one appointment has been booked.

1. Select `8. Export appointments to calendar`.
2. Select one of the available export types:
   - `1. Export by healthcare professional`
   - `2. Export by patient`
   - `3. Export by referral type`
3. Select the corresponding professional, patient or referral type.
4. Enter the start date in YYYY-MM-DD format or press Enter to use today's date.
5. Enter an output filename with the `.ics` extension or press Enter to use `appointments.ics`.

Example of exporting appointments by patient:

```text
Export type: 2
Patient: 1
Start date: 2026-11-01
Output filename: appointments.ics
```

Expected output:

```text
Calendar exported successfully to <project-directory>/appointments.ics
```

When the application is launched from the project root and a filename is provided, the calendar file is saved in the project root directory.

The exported file can be opened using a compatible calendar application.

If no appointments match the selected filters, the application displays:

```text
Error: No appointments match the selected filters. No file was written.
```

Ensure that the selected start date is not later than the appointment you wish to export.

If the output file already exists, the application prompts:

```text
File exists. Overwrite? (yes/no):
```

- Enter `yes` to overwrite the existing calendar file.
- Enter `no` to cancel the export and preserve the existing file.

If the export is cancelled, the application displays:

```text
Export cancelled.
```

The application then returns to the main menu.

## 4. Additional Workflows

The following sections provide a brief overview of additional functionality available through the console menus. Follow the displayed prompts when performing each operation.

### 4.1 Registering a Healthcare Professional

Select `2. Register professional and workplace` from the Staff menu.

Provide the requested professional information, including professional type, speciality and workplace information.

### 4.2 Adding and Managing Availability

Select `4. Add availability` from the Staff menu to create an availability slot for a healthcare professional.

Existing availability can be searched using option `5` or removed using option `17`.

Availability information can also be exported to CSV using option `7`.

### 4.3 Cancelling an Appointment

Select `9. Cancel appointment` from the Staff menu or `2. Cancel appointment` from the Patient menu.

Follow the prompts to identify and cancel the appropriate appointment.

### 4.4 Rescheduling an Appointment

Select `10. Reschedule appointment` from the Staff menu or `3. Reschedule appointment` from the Patient menu.

Select the existing appointment and follow the prompts to choose a new available slot.

### 4.5 Joining and Managing the Waitlist

Select `11. Join waitlist` from the Staff menu or `4. Join waitlist` from the Patient menu.

Follow the prompts to provide the requested appointment preferences.

Administrative staff can manage existing waitlist entries using option `12`.

### 4.6 Creating a Referral

Switch to the Professional role and select `1. Create referral`.

Follow the prompts to select the patient and provide the requested referral information.

### 4.7 Recording a Consultation

Switch to the Professional role and select `2. Record consultation`.

Select the appropriate patient appointment and provide the requested consultation information.

### 4.8 Requesting a Follow-up Appointment

Switch to the Professional role and select `3. Request follow-up`.

Follow the prompts to request a follow-up appointment for the patient.

### 4.9 Viewing Patient and Clinical Information

Administrative staff can search registered patients using option `13` and view administrative information using option `14`.

Healthcare professionals can view clinical records using option `4` of the Professional menu.

Patients can view their own information using option `5` of the Patient menu.

### 4.10 Registering Patient Arrival

Select `15. Register patient arrival` from the Staff menu.

Follow the prompts to identify the patient's appointment and record their arrival.

### 4.11 Updating Healthcare Professional Information

Select `16. Update professional` from the Staff menu.

Select the healthcare professional whose information needs to be updated and follow the displayed prompts.

### 4.12 Managing Service Resources

Select `18. Manage service resources` from the Staff menu.

Follow the displayed prompts to manage resources associated with medical services.

### 4.13 Registering Administrative Staff

Select `19. Register administrative staff` from the Staff menu.

Provide the requested information to register an administrative staff member.

## 5. File Handling and Persistence

### 5.1 CSV Files

Availability CSV input files are located in the `data/` directory.

The default input filename is `availability.csv`.

Duplicate availability slots are skipped during import.

Availability can also be exported using the CSV export option in the Staff menu. Follow the displayed filename and file-handling prompts.

### 5.2 Calendar Files

Calendar exports use the iCalendar (`.ics`) file format.

The default calendar filename is `appointments.ics`.

When a filename is provided and the application is launched from the project root, the exported file is created in the project root directory.

If a calendar file already exists, the application requests confirmation before overwriting it.

No calendar file is written when no appointments match the selected filters.

Exported calendar files represent the appointment information at the time of export. Export the appointments again after making changes if an updated calendar file is required.

### 5.3 Database Persistence

The application uses database persistence to store application records rather than relying exclusively on temporary in-memory collections.

Persistent records are intended to remain available across application sessions.

The current session role determines which menu options are displayed. Role switching changes the active actor without requiring the application to restart.

When the application starts, the default session is Staff.

## 6. Common Errors and Troubleshooting

| Problem | Possible Cause | Resolution |
| --- | --- | --- |
| Application does not start | Missing prerequisites or incorrect working directory | Verify the README setup instructions and launch the application from the project root. |
| Startup warnings appear | Java or logging library warnings | If the main menu appears successfully, continue using the application. |
| CSV file cannot be imported | Incorrect filename or file location | Ensure the CSV file is located in the `data/` directory. |
| Import reports zero new slots | The availability slots have already been imported | No action is required if the existing slots are correct. |
| Invalid menu selection | The entered number is not among the displayed options | Enter a valid displayed list number. |
| Invalid date | Incorrect date format | Use YYYY-MM-DD. |
| Invalid telephone number | Missing telephone number or non-digit characters | Enter a telephone number using digits only. |
| No availability found | No slots match the selected filters | Change the professional, clinic, speciality or date filters. |
| No suitable appointment slot | Available slots do not meet the patient's needs | Search for other availability or use the waitlist functionality. |
| Specialist consultation requires a referral | An eligible referral is required | Ensure the patient has an appropriate referral before booking. |
| No appointments match the export filters | Incorrect export selection or start date | Verify the selected patient, professional or referral type and start date. |
| Calendar export cancelled | The user declined the overwrite confirmation | Repeat the export with another filename or confirm the overwrite. |

## 7. Known Limitations

- The application is a console-based proof of concept rather than a production healthcare system.
- Role switching simulates authorized users and does not provide a complete authentication mechanism.
- Menu selections depend on the records currently available in the database.
- Calendar exports are generated files and do not provide automatic synchronization with external calendar applications.
- The sample availability uses fixed demonstration dates.
- Fictional patient information should be used when testing or demonstrating the application.

## 8. Exiting the Application

Select `0. Exit` from the current main menu to close the application.

