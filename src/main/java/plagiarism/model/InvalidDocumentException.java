package plagiarism.model;

// Custom CHECKED exception (extends Exception): the compiler forces callers
// to catch it or declare "throws". Used when a document is empty or invalid.
public class InvalidDocumentException extends Exception {
    public InvalidDocumentException(String message) {
        super(message);
    }
}
