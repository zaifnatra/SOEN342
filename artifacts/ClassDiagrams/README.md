# Class diagrams

Both diagrams are part of the final submission.

- [Main class diagram](uml-class-diagram.png): classes, methods, and calendar export.
- [Mapper connections](mapper-connections.png): how the mappers connect to other classes.

## Reading the diagrams

- The mapper diagram shows 13 mappers extending `AbstractMapper`. The hollow triangle points to the parent class. The code has 14 mappers; `AdministrativeStaffMapper` appears in the main diagram only.
- Fields such as `patientMapper: PatientMapper` show references to other objects. Solid open arrows show which objects can access others, following lecture 13, slides 12–15 and 23.
- Dashed open arrows show that a class uses `ClinicalRecordMapper` or `ConsultationMapper`.
- For methods and other class relationships, see the main diagram and [interaction diagrams](../InteractionDiagrams/).

## Code notes

`MapperContext` gives the console access to the mappers and manages their shared database connection and transactions. All 14 mappers extend `AbstractMapper` and save records in SQLite.

Insurance is saved with the patient, so there is no `InsuranceInformationMapper`. Registration saves the patient and clinical record together. The [registration interaction diagram](../InteractionDiagrams/RegisterPatientUseCase/registerPatient-interaction-diagram.png) shows the objects involved.

The main diagram shows professional and resource availability, optional waitlist dates, string IDs, and consultation methods. Payments and prescriptions are outside the project scope. A professional can have several specialties, linked through `Professional_Speciality`.

The data model includes `PatientArrival` and `ActivityLog`. `ActivityLog.recordID` identifies the record involved in an action; it is not a foreign key to `ClinicalRecord`.

`AdministrativeStaffMapper` sits beside `AdministrativeStaff` in the main diagram. It saves staff records that waitlist entries can link to. `MapperContext.log()` saves activity through `DatabaseConnection`.

Both PNGs can be edited directly in draw.io.
