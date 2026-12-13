package plagiarism.demo;

import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;
import plagiarism.similarity.CosineSimilarity;
import plagiarism.similarity.JaccardSimilarity;
import plagiarism.similarity.Similarity;

import java.util.HashMap;
import java.util.Map;

// Short object-modeling exercise: Person -> Student / Teacher, and a Submission that links them.
// Shows: inheritance, abstract class, method overriding, polymorphism, instanceof, interface, 2D array.
public class ObjectDemo {

    // Abstract class: a general idea of a person. Cannot be created directly.
    static abstract class Person {
        protected String name;

        Person(String name) {
            this.name = name;
        }

        abstract String role();               // every subclass must say its own role

        @Override
        public String toString() {
            return role() + " " + name;
        }
    }

    static class Student extends Person {     // inheritance: Student IS-A Person
        Student(String name) { super(name); }
        @Override String role() { return "Student"; }
    }

    static class Teacher extends Person {
        Teacher(String name) { super(name); }
        @Override String role() { return "Teacher"; }
    }

    // A submission HAS-A student and HAS-A document (composition).
    static class Submission {
        private final Student student;
        private final Document document;

        Submission(Student student, Document document) {
            this.student = student;
            this.document = document;
        }

        void review(Teacher teacher) {
            System.out.println("  " + teacher + " reviews " + document.getName() + " written by " + student);
        }
    }

    public static void run() {
        System.out.println("\n===== OBJECTS, INHERITANCE, POLYMORPHISM =====");

        // Polymorphism: one array of the parent type, different child objects.
        Person[] people = { new Student("Muskan"), new Teacher("Ms. Sharma"), new Student("Prachi") };
        for (Person p : people) {
            System.out.println("  " + p);               // each object runs ITS OWN role()
            if (p instanceof Student) {
                Student s = (Student) p;                 // downcast after the instanceof check
                System.out.println("    (a student named " + s.name + ")");
            }
        }

        try {
            Submission sub = new Submission(new Student("Harshita"), new Document("essay.txt", "Solar energy is clean."));
            sub.review(new Teacher("Mr. Singh"));
        } catch (InvalidDocumentException e) {
            System.out.println("  invalid document: " + e.getMessage());
        }

        // Polymorphism with the project's own interface.
        Map<String, Integer> a = new HashMap<>();
        Map<String, Integer> b = new HashMap<>();
        a.put("solar", 2); a.put("energy", 1);
        b.put("solar", 1); b.put("power", 1);
        Similarity[] methods = { new CosineSimilarity(), new JaccardSimilarity() };
        for (Similarity m : methods) {
            System.out.println("  " + m.describe(a, b));  // same call, different formula
        }

        // Multi-dimensional array: 3 students x 2 assignments (marks)
        int[][] marks = { { 8, 9 }, { 7, 6 }, { 10, 9 } };
        for (int i = 0; i < marks.length; i++) {
            int total = 0;
            for (int j = 0; j < marks[i].length; j++) {
                total += marks[i][j];
            }
            System.out.println("  student " + (i + 1) + " total marks = " + total);
        }
        System.out.println("  documents created so far (static counter): " + Document.getCount());
    }
}
