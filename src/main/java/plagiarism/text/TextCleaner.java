package plagiarism.text;

// Step 2: remove punctuation and normalize text.
// Strings are IMMUTABLE: toLowerCase() etc. never change the original, they return a new String.
// StringBuilder is a changeable text buffer, so building text in a loop is fast.
public class TextCleaner {

    // "Hello, World!!" -> "hello world"
    public static String clean(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            } else if (c != '\'') {      // skip apostrophes: don't -> dont
                sb.append(' ');          // every other symbol becomes a space
            }
        }
        // collapse many spaces into one and trim the ends
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    // Cleaned text split into an array of words. Empty text -> empty array.
    public static String[] toWords(String text) {
        String cleaned = clean(text);
        if (cleaned.isEmpty()) {
            return new String[0];        // "".split(" ") would give [""], one fake word
        }
        return cleaned.split(" ");
    }
}
