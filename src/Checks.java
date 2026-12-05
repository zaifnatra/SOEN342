
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Provides shared validation methods for domain objects and application inputs.
 * Centralizes common validation rules and exception messages.
 */
final class Checks {
    private Checks() {}

    /**
     * Validates required text and removes leading and trailing whitespace.
     * @param value text to validate
     * @param field field name used in validation messages
     * @return validated and stripped text
     * @throws IllegalArgumentException if the value is null or blank
     */
    static String text(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.strip();
    }

    /**
     * Validates a telephone number containing digits only.
     * @param value telephone number to validate
     * @return validated telephone number
     * @throws IllegalArgumentException if the number is missing
     *         or contains characters other than digits
     */
    static String phoneNumber(String value) {
        String phoneNumber = text(value, "Telephone");
        if (!phoneNumber.matches("[0-9]+")) {
            throw new IllegalArgumentException("Telephone must contain digits only (0–9), without spaces or symbols.");
        }
        return phoneNumber;
    }

    /**
     * Ensures that a required object is not null.
     * @param <T> type of the required object
     * @param value object to validate
     * @param field field name used in validation messages
     * @return the supplied non-null object
     * @throws IllegalArgumentException if the object is null
     */
    static <T> T required(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " was not found.");
        }
        return value;
    }

    /**
     * Validates a time interval occurring within a single day.
     * @param start interval start time
     * @param end interval end time
     * @throws IllegalArgumentException if either time is missing
     *         or the start time is not before the end time
     */
    static void interval(LocalTime start, LocalTime end) {
        required(start, "Start time");
        required(end, "End time");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Start time must be before end time (same day).");
        }
    }

    /**
     * Validates an ordered date range of at most five years.
     * The start and end dates may be equal.
     * @param from starting date
     * @param to ending date
     * @throws IllegalArgumentException if either date is missing,
     *         the dates are reversed or the range exceeds five years
     */
    static void dateRange(LocalDate from, LocalDate to) {
        required(from, "Start date");
        required(to, "End date");
        if (to.isBefore(from) || to.isAfter(from.plusYears(5))) {
            throw new IllegalArgumentException("Choose an ordered date range of at most five years.");
        }
    }
}
