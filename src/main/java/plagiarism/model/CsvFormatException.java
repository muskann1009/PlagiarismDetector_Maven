package plagiarism.model;

// Custom UNCHECKED exception (extends RuntimeException): no "throws" needed.
// Used when a line of a CSV file has the wrong format.
public class CsvFormatException extends RuntimeException {
    public CsvFormatException(String message) {
        super(message);
    }

    public CsvFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
