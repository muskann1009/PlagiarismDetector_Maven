package plagiarism.demo;

import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;

import java.io.FileReader;
import java.io.IOException;

// Checked vs unchecked exceptions, try/catch/finally, multi-catch, propagation, throw/throws.
public class ExceptionDemo {

    public static void run() {
        System.out.println("\n===== EXCEPTIONS =====");

        // 1. UNCHECKED exceptions (RuntimeException): the compiler does not force us to catch them.
        try {
            int[] numbers = new int[3];
            numbers[5] = 1;                                   // ArrayIndexOutOfBoundsException
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("  1. unchecked: " + e.getMessage());
        }

        // 2. MULTI-CATCH: one handler for several exception types.
        String[] inputs = { "10", "abc", null, "0" };
        for (String input : inputs) {
            try {
                System.out.println("  2. " + input + " -> " + (100 / Integer.parseInt(input.trim())));
            } catch (NumberFormatException | NullPointerException | ArithmeticException e) {
                System.out.println("  2. bad input '" + input + "' -> " + e.getClass().getSimpleName());
            }
        }

        // 3. CHECKED exceptions: the compiler forces try/catch or "throws".
        try {
            new FileReader("missing-file.txt").close();       // FileNotFoundException is an IOException
        } catch (IOException e) {
            System.out.println("  3. checked: " + e.getMessage());
        }

        // 4. finally ALWAYS runs (use it to release resources).
        System.out.println("  4. method returned: " + withFinally());

        // 5. PROPAGATION: an exception travels UP the call stack until somebody catches it.
        try {
            level1();
        } catch (InvalidDocumentException e) {
            System.out.println("  5. caught in run(): " + e.getMessage());
        }

        // 6. throw (creates and throws) + custom exception from the project.
        try {
            new Document("empty.txt", "   ");                 // constructor throws InvalidDocumentException
        } catch (InvalidDocumentException e) {
            System.out.println("  6. custom exception: " + e.getMessage());
        }

        // 7. try-with-resources closes the file automatically (see FileHandler).
        // 8. Validation with an unchecked exception thrown by US:
        try {
            setPercent(150);
        } catch (IllegalArgumentException e) {
            System.out.println("  8. validation: " + e.getMessage());
        }
    }

    private static int withFinally() {
        try {
            System.out.println("  4. inside try");
            return 1;
        } finally {
            System.out.println("  4. finally runs even after return");
        }
    }

    // "throws" in the signature = this method does not handle the exception, the caller must.
    private static void level1() throws InvalidDocumentException {
        System.out.println("  5. level1 calls level2");
        level2();
    }

    private static void level2() throws InvalidDocumentException {
        System.out.println("  5. level2 calls level3");
        level3();
    }

    private static void level3() throws InvalidDocumentException {
        throw new InvalidDocumentException("problem created in level3");   // "throw" starts the exception
    }

    private static void setPercent(int value) {
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException("percent must be 0-100 but was " + value);
        }
    }
}
