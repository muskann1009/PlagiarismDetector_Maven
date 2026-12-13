package plagiarism.model;

// Represents one text document.
// Shows: class, private fields, constructors (overloaded), this, static.
public class Document {
    private static int count = 0;   // static = shared by ALL documents: how many were created

    private final String name;
    private final String text;

    // Overloaded constructor: "this(...)" calls the other constructor.
    public Document(String text) throws InvalidDocumentException {
        this("untitled-" + (count + 1), text);
    }

    public Document(String name, String text) throws InvalidDocumentException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidDocumentException("Document name is missing");
        }
        if (!hasLetterOrDigit(text)) {
            throw new InvalidDocumentException("Document '" + name + "' is empty or has no words");
        }
        this.name = name;       // this.name = the field, name = the parameter
        this.text = text;
        count++;
    }

    // Input validation: a text that is only spaces or symbols ("!!! ???") is not a document.
    private static boolean hasLetterOrDigit(String text) {
        if (text == null) return false;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetterOrDigit(text.charAt(i))) return true;
        }
        return false;
    }

    public String getName() { return name; }
    public String getText() { return text; }
    public static int getCount() { return count; }

    @Override
    public String toString() {
        return name + " (" + text.length() + " characters)";
    }
}
