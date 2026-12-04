public record Resource(String resourceID, String resourceName, String resourceType) {
    public Resource {
        resourceID = Checks.text(resourceID, "Resource ID");
        resourceName = Checks.text(resourceName, "Resource name");
        resourceType = Checks.text(resourceType, "Resource type");
    }
    @Override public String toString() { return resourceName + " | " + resourceType; }
}
