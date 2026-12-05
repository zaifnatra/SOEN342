
import java.util.ArrayList;
import java.util.List;

/**
 * Provides CSV parsing and serialization utilities.
 * Supports quoted fields, escaped quotation marks and common line endings.
 */
final class Csv {
    private Csv() {}

    /**
     * Parses CSV text into rows containing individual field values.
     * Supports quoted fields containing commas, quotation marks and line breaks.
     *
     * @param text CSV content to parse
     * @return parsed rows and their field values
     * @throws IllegalArgumentException if CSV quotation syntax is invalid
     */
    static List<List<String>> read(String text) {
        // Remove an optional byte order mark before parsing the first field.
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        // Track whether parsing is inside a quoted field or immediately after one.
        boolean quoted = false;
        boolean closedQuote = false;
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (quoted) {
                if (character == '"') {
                    // Two consecutive quotation marks represent one literal quote.
                    if (index + 1 < text.length() && text.charAt(index + 1) == '"') {
                        field.append('"');
                        index++;
                    } else {
                        quoted = false;
                        closedQuote = true;
                    }
                } else {
                    field.append(character);
                }
            } else if (character == ',' || character == '\n' || character == '\r') {
                row.add(field.toString());
                field.setLength(0);
                closedQuote = false;
                if (character != ',') {
                    // Ignore blank single-field rows encountered at line endings.
                    if (row.size() != 1 || !row.get(0).isBlank()) {
                        rows.add(row);
                    }
                    row = new ArrayList<>();

                    // Treat Windows CRLF line endings as a single row separator.
                    if (character == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                        index++;
                    }
                }
            } else if (closedQuote) {
                throw new IllegalArgumentException("CSV: unexpected character after a closing quote.");
            } else if (character == '"') {
                if (!field.isEmpty()) {
                    throw new IllegalArgumentException("CSV: quote inside an unquoted field.");
                }
                quoted = true;
            } else {
                field.append(character);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("CSV: missing closing quote.");
        }

        // Include the final record even when the file has no trailing newline.
        if (!row.isEmpty() || !field.isEmpty() || closedQuote) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }

    /**
     * Serializes field values into a single CSV row.
     * Each field is quoted and embedded quotation marks are escaped.
     *
     * @param fields field values to serialize
     * @return CSV row terminated by a newline
     */
    static String writeRow(List<String> fields) {
        List<String> escaped = new ArrayList<>();
        for (String field : fields) {
            escaped.add("\"" + field.replace("\"", "\"\"") + "\"");
        }
        return String.join(",", escaped) + "\n";
    }
}
