# Class diagrams

Both diagrams are part of the final submission and provide complementary views of the design.

- [Main class diagram](uml-class-diagram.png): domain classes, application operations, and calendar export integration.
- [Mapper connections](mapper-connections.png): a focused view of mapper inheritance and selected dependencies.

## Reading the detail

- The mapper detail shows 13 concrete mappers inheriting from `AbstractMapper`; the shared line ends in a hollow triangle pointing to the parent. The implementation has 14 concrete mappers, including `AdministrativeStaffMapper`, which is outside this detail view.
- Typed attributes identify mapper references, such as `patientMapper: PatientMapper`. Solid open arrows show navigable associations. This follows lecture 13, slides 12–15 and 23.
- Dashed open arrows show use-case dependencies on `ClinicalRecordMapper` and `ConsultationMapper`. Each class appears once, with dependency arrows connected directly to its box.
- Most operations and domain associations are omitted from the detail. Use the main class diagram and [interaction diagrams](../InteractionDiagrams/) for those details.

## Implementation context

`MapperContext` supplies the concrete mappers to the console and coordinates their shared database connection and transactions. All 14 concrete mappers inherit from `AbstractMapper` and persist records in SQLite.

Insurance information is stored with the patient, so there is no separate `InsuranceInformationMapper`. Registration creates the patient and associated clinical record in one transaction; the [registration interaction diagram](../InteractionDiagrams/RegisterPatientUseCase/registerPatient-interaction-diagram.png) shows the participating objects.

The main diagram reflects shared professional/resource availability, optional waitlist dates, string identifiers and the current consultation methods. Prescription and payment tracking are excluded. Specialties are associated with professionals through `Professional_Speciality`; a professional can have several.

The system data model includes the supporting `PatientArrival` and `ActivityLog` tables. `ActivityLog.recordID` is a reference to the record involved in an action, not a foreign key to `ClinicalRecord`.

`AdministrativeStaffMapper` is placed beside `AdministrativeStaff` in the main diagram and stores named staff for the optional waitlist association. `MapperContext.log()` writes activity records through `DatabaseConnection`.

Both PNGs contain editable draw.io data. Open a PNG directly in draw.io to edit it; no separate source file is needed.
