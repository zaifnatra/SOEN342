public final class HealthcareProfessional {
    // Identity and specialty stay fixed so schedules and accepted referrals remain valid.
    private final String professionalID;
    private String firstName;
    private String lastName;
    private String title;
    private final java.util.List<MedicalSpeciality> specialities;
    private final ProfessionalType type;

    public HealthcareProfessional(String professionalID, String firstName, String lastName, String title,
                                  MedicalSpeciality speciality, ProfessionalType type) {
        this(professionalID, firstName, lastName, title, java.util.List.of(Checks.required(speciality, "Specialty")), type);
    }

    public HealthcareProfessional(String professionalID, String firstName, String lastName, String title,
                                  java.util.List<MedicalSpeciality> specialities, ProfessionalType type) {
        this.professionalID = Checks.text(professionalID, "Professional ID");
        setFirstName(firstName);
        setLastName(lastName);
        setTitle(title);
        this.specialities = java.util.List.copyOf(Checks.required(specialities, "Specialties"));
        if (this.specialities.isEmpty()) throw new IllegalArgumentException("At least one specialty is required.");
        this.type = Checks.required(type, "Professional type");
    }

    public String getProfessionalID() {
        return professionalID;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = Checks.text(firstName, "First name");
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = Checks.text(lastName, "Last name");
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = Checks.text(title, "Title");
    }

    public MedicalSpeciality getSpeciality() {
        return specialities.get(0);
    }

    public java.util.List<MedicalSpeciality> getSpecialities() { return specialities; }
    public boolean hasSpeciality(MedicalSpeciality speciality) { return speciality != null && specialities.contains(speciality); }
    public String getSpecialityNames() {
        return String.join("; ", specialities.stream().map(MedicalSpeciality::getSpecialtyName).toList());
    }

    public ProfessionalType getType() {
        return type;
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof HealthcareProfessional that && professionalID.equals(that.professionalID);
    }

    @Override
    public int hashCode() {
        return professionalID.hashCode();
    }

    public String getName() {
        return firstName + " " + lastName;
    }

    @Override
    public String toString() {
        return title + " " + getName() + " | " + type + " | " + getSpecialityNames();
    }
}
