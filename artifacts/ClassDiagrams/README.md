# Class diagrams

- [Main class diagram](uml-class-diagram.png): domain classes, mappers and calendar export.
- [Mapper connections](mapper-connections.png): the original persistence connection detail.

All concrete mappers extend `AbstractMapper`. The main diagram omits some mapper methods and connections for readability; `Console` accesses the concrete mappers it needs. `AdministrativeStaffMapper` is placed beside `AdministrativeStaff` and stores named staff for the optional waitlist association. `MapperContext.log()` writes activity records through `DatabaseConnection` to the `ActivityLog` table shown in the data model.

The main diagram reflects shared professional/resource availability, optional waitlist dates, string identifiers and the current consultation methods. Prescription and payment tracking are excluded. Specialties are associated with professionals through `Professional_Speciality`; a professional can have several.

The system data model includes the supporting `PatientArrival` and `ActivityLog` tables. `ActivityLog.recordID` is a reference to the record involved in an action, not a foreign key to `ClinicalRecord`.

The PNGs contain editable draw.io data. Open the PNG directly in draw.io; no separate source file is needed.
