
/**
 * Represents a resource that may be required when providing
 * a medical service or scheduling an appointment.
 *
 * @param resourceID unique resource identifier
 * @param resourceName name of the resource
 * @param resourceType category of the resource
 */
public record Resource(String resourceID, String resourceName, String resourceType) {

    /**
     * Creates a resource and validates its required information.
     * @throws IllegalArgumentException if required information is invalid
     */
    public Resource {
        resourceID = Checks.text(resourceID, "Resource ID");
        resourceName = Checks.text(resourceName, "Resource name");
        resourceType = Checks.text(resourceType, "Resource type");
    }

    /**
     * Returns a readable resource description.
     * @return resource name and type
     */
    @Override public String toString() { return resourceName + " | " + resourceType; }
}
