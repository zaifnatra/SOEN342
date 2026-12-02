# Class diagrams

- [Main class diagram](../uml-class-diagram.png): domain classes and the full design.
- [Mapper connections](mapper-connections.png): the persistence detail requested in [PR #63](https://github.com/zaifnatra/SOEN342/pull/63#issuecomment-7360420991).

## Reading the detail

- All 13 concrete mappers inherit from `AbstractMapper`; the shared line ends in a hollow triangle pointing to the parent.
- Typed attributes show stored references, such as `patientMapper: PatientMapper`. Solid open arrows show navigable associations. This follows lecture 13, slides 12–15 and 23.
- Dashed open arrows show use-case dependencies on `ClinicalRecordMapper` and `ConsultationMapper`. Each class appears once, with dependency arrows connected directly to its box.
- Most operations and domain associations are omitted. Use the main class diagram and interaction diagrams for those details. `Console` accesses concrete mappers, not all subclasses through `AbstractMapper`.

## Scope

This is a design detail based on PR #63 at `a26b09b`. The Console and CSV references follow the existing code with DB types renamed to Mapper; the consultation/clinical-record dependencies follow the existing interaction diagrams. It does not implement persistence or add new mapper operations.

Insurance is embedded in Patient in #63, so the detail does not add a separate `InsuranceInformationMapper`. The older registration interaction still shows that mapper and needs to be reconciled separately.

The PNG contains editable draw.io data. Open the PNG itself in draw.io; no separate source file is needed. The main diagram remains at its existing path while #63 is in progress.
