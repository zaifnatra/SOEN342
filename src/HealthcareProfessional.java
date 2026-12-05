
/**
 * Represents a healthcare professional with personal information,
 * a professional type and one or more medical specialties.
 */
public final class HealthcareProfessional {
    // Identity and specialty stay fixed so schedules and accepted referrals remain valid.
    private final String professionalID;
    private String firstName;
    private String lastName;
    private String title;
    private final java.util.List<MedicalSpeciality> specialities;
    private final ProfessionalType type;

    /**
     * Creates a healthcare professional with a single specialty.
     * @param professionalID unique professional identifier
     * @param firstName professional's first name
     * @param lastName professional's last name
     * @param title professional title
     * @param speciality associated medical specialty
     * @param type professional type
     * @throws IllegalArgumentException if required information is invalid
     */
    public HealthcareProfessional(String professionalID, String firstName, String lastName, String title,
                                  MedicalSpeciality speciality, ProfessionalType type) {
        this(professionalID, firstName, lastName, title, java.util.List.of(Checks.required(speciality, "Specialty")), type);
    }

    /**
     * Creates a healthcare professional with one or more specialties.
     * @param professionalID unique professional identifier
     * @param firstName professional's first name
     * @param lastName professional's last name
     * @param title professional title
     * @param specialities associated medical specialties
     * @param type professional type
     * @throws IllegalArgumentException if required information is invalid
     *         or no specialties are provided
     */
    public HealthcareProfessional(String professionalID, String firstName, String lastName, String title,
                                  java.util.List<MedicalSpeciality> specialities, ProfessionalType type) {
        this.professionalID = Checks.text(professionalID, "Professional ID");
        setFirstName(firstName);
        setLastName(lastName);
        setTitle(title);

        // Prevent external modification of the professional's specialty list.
        this.specialities = java.util.List.copyOf(Checks.required(specialities, "Specialties"));
        if (this.specialities.isEmpty()) throw new IllegalArgumentException("At least one specialty is required.");
        this.type = Checks.required(type, "Professional type");
    }

    /** @return unique professional identifier */
    public String getProfessionalID() {
        return professionalID;
    }

    /** @return professional's first name */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Updates the professional's first name.
     * @param firstName new first name
     */
    public void setFirstName(String firstName) {
        this.firstName = Checks.text(firstName, "First name");
    }

    /** @return professional's last name */
    public String getLastName() {
        return lastName;
    }

    /**
     * Updates the professional's last name.
     * @param lastName new last name
     */
    public void setLastName(String lastName) {
        this.lastName = Checks.text(lastName, "Last name");
    }

    /** @return professional title */
    public String getTitle() {
        return title;
    }

    /**
     * Updates the professional title.
     * @param title new professional title
     */
    public void setTitle(String title) {
        this.title = Checks.text(title, "Title");
    }

    /** @return first specialty in the professional's specialty list */
    public MedicalSpeciality getSpeciality() {
        return specialities.get(0);
    }

    /** @return unmodifiable list of associated medical specialties */
    public java.util.List<MedicalSpeciality> getSpecialities() { return specialities; }

    /**
     * Checks whether the professional has the requested specialty.
     * @param speciality specialty to check
     * @return true if the specialty belongs to this professional
     */
    public boolean hasSpeciality(MedicalSpeciality speciality) { return speciality != null && specialities.contains(speciality); }

    /**
     * Formats specialty names for display and CSV processing.
     * @return specialty names separated by semicolons
     */
    public String getSpecialityNames() {
        return String.join("; ", specialities.stream().map(MedicalSpeciality::getSpecialtyName).toList());
    }

    /** @return professional type */
    public ProfessionalType getType() {
        return type;
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares healthcare professionals using their identifiers.
     * @param other object to compare
     * @return true if both objects represent the same professional
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof HealthcareProfessional that && professionalID.equals(that.professionalID);
    }

    /** @return hash code based on the professional identifier */
    @Override
    public int hashCode() {
        return professionalID.hashCode();
    }

    /** @return professional's full name */
    public String getName() {
        return firstName + " " + lastName;
    }

    /** @return professional title, name, type and specialties for display */
    @Override
    public String toString() {
        return title + " " + getName() + " | " + type + " | " + getSpecialityNames();
    }
}
