import java.util.Objects;

/** Represents a resource that may be required for a medical service (booked for an appointment). */
public final class Resource {
    private final String resourceID;
    private final String resourceName;
    private final String resourceType;

    /**
     * Creates a resource and validates its required information.
     * @param resourceID unique resource identifier
     * @param resourceName name of the resource
     * @param resourceType category of the resource
     * @throws IllegalArgumentException if required information is invalid
     */
    public Resource(String resourceID, String resourceName, String resourceType) {
        this.resourceID = Checks.text(resourceID, "Resource ID");
        this.resourceName = Checks.text(resourceName, "Resource name");
        this.resourceType = Checks.text(resourceType, "Resource type");
    }

    /** @return unique resource identifier */
    public String resourceID() { return resourceID; }
    /** @return resource name */
    public String resourceName() { return resourceName; }
    /** @return resource category */
    public String resourceType() { return resourceType; }

    /**
     * Compares resources using their identifier, name and type.
     * @param other object to compare
     * @return true if both resources have the same identifier, name and type
     */
    @Override public boolean equals(Object other) {
        return this == other || other instanceof Resource that
                && resourceID.equals(that.resourceID)
                && resourceName.equals(that.resourceName)
                && resourceType.equals(that.resourceType);
    }

    /**
     * Returns a hash code based on the resource identifier, name and type.
     * @return hash code for this resource
     */
    @Override public int hashCode() { return Objects.hash(resourceID, resourceName, resourceType); }

    /** @return resource name and type */
    @Override public String toString() { return resourceName + " | " + resourceType; }
}
