package plagiarism.app;

import plagiarism.db.DatabaseHelper;
import plagiarism.demo.CollectionDemo;
import plagiarism.demo.ExceptionDemo;
import plagiarism.demo.ObjectDemo;
import plagiarism.demo.StreamDemo;
import plagiarism.demo.StringDemo;
import plagiarism.demo.ThreadDemo;
import plagiarism.files.FileHandler;
import plagiarism.model.ComparisonResult;
import plagiarism.model.CsvFormatException;
import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;
import plagiarism.model.ResultRecord;
import plagiarism.service.PlagiarismChecker;
import plagiarism.service.ReportGenerator;
import plagiarism.service.ResultManager;
import plagiarism.util.Helper;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

// Console menu of the project. It only talks to the user; the real work is done by the other classes.
//   java plagiarism.app.Main                 -> menu
//   java plagiarism.app.Main a.txt b.txt     -> compare these files and exit
//   java plagiarism.app.Main --demos         -> run all concept demos and exit
public class Main {
    private static final String OUTPUT_DIR = "output";
    private static final Scanner in = new Scanner(System.in);
    private static final PlagiarismChecker checker = new PlagiarismChecker();
    private static final ResultManager manager = new ResultManager();

    public static void main(String[] args) {
        System.out.println("=== Plagiarism Detection Using Word Frequency ===");
        try {
            if (args.length > 0 && args[0].equals("--demos")) {
                runDemo(7);
            } else if (args.length > 0) {
                compareFiles(Arrays.asList(args));
            } else {
                runMenu();
            }
        } catch (IOException | InvalidDocumentException e) {       // multi-catch
            System.out.println("ERROR: " + e.getMessage());
        } finally {                                                // always runs
            System.out.println("\nProgram finished. Documents created: " + Document.getCount());
        }
    }

    // ================= main menu =================

    private static void runMenu() {
        boolean running = true;
        while (running) {
            System.out.println("\n--- MAIN MENU ---");
            System.out.println(" 1. Compare all .txt, .pdf and .docx files in the docs folder");
            System.out.println(" 2. Compare files I choose");
            System.out.println(" 3. Compare two texts I type");
            System.out.println(" 4. Browse the last results (sort, search, filter)");
            System.out.println(" 5. Database (JDBC)");
            System.out.println(" 6. Import output/results.csv and check it");
            System.out.println(" 7. Concept demos (strings, exceptions, collections, threads...)");
            System.out.println(" 0. Exit");
            int choice = readInt("Choose 0-7: ", 0, 7);

            try {
                switch (choice) {
                    case 1: compareFiles(findFiles()); break;
                    case 2: compareFiles(askForFiles()); break;
                    case 3: compareTypedTexts(); break;
                    case 4: browseMenu(); break;
                    case 5: databaseMenu(); break;
                    case 6: importCsvAndShow(); break;
                    case 7: demoMenu(); break;
                    default: running = false;
                }
            } catch (IOException | InvalidDocumentException e) {
                System.out.println("ERROR: " + e.getMessage());     // the menu continues after an error
            } catch (CsvFormatException e) {                        // unchecked exception
                System.out.println("CSV ERROR: " + e.getMessage());
            }
        }
    }

    // ================= comparing =================

    // Looks for .txt files in the "docs" folder.
    private static List<String> findFiles() throws InvalidDocumentException {
        File[] files = new File("docs").listFiles((dir, name) -> FileHandler.isSupported(name));   // lambda: .txt, .pdf, .docx
        if (files == null) {
            throw new InvalidDocumentException("Folder 'docs' not found (run the program from the project folder)");
        }
        List<String> paths = new ArrayList<>();
        for (File f : files) {
            paths.add(f.getPath());
        }
        Collections.sort(paths);
        return paths;
    }

    private static List<String> askForFiles() {
        String line = readLine("File paths separated by spaces: ");
        if (line == null || line.isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.asList(line.split("\\s+"));
    }

    // The whole pipeline for a list of files.
    private static void compareFiles(List<String> paths) throws IOException, InvalidDocumentException {
        System.out.println("\nFiles found: " + paths.size());
        for (String p : paths) {
            try {
                String size = FileHandler.countBytes(p) + " bytes";
                if (p.toLowerCase().endsWith(".txt")) {       // StreamTokenizer only makes sense for plain text
                    size += ", " + FileHandler.countWordsWithTokenizer(p) + " words";
                }
                System.out.println("  " + p + "  (" + size + ")");
            } catch (IOException e) {
                System.out.println("  " + p + "  -> cannot read: " + e.getMessage());
            }
        }

        List<Document> docs = checker.readDocuments(paths);          // threads: producer + consumer
        List<ComparisonResult> results = checker.compare(docs);      // threads: one per document
        manager.replaceAll(results);
        manager.sortByScoreDescending();                             // highest similarity first

        String report = new ReportGenerator().build(manager.getAll(), checker.getFrequencies(),
                checker.getNames(), checker.getMatrix());
        System.out.println("\n" + report);
        saveFiles(report);

        List<String> suspicious = manager.atLeast(ComparisonResult.MODERATE_LIMIT).stream()
                .map(r -> r.getDocA() + " & " + r.getDocB())
                .collect(Collectors.toList());
        ComparisonResult best = Helper.findMax(manager.getAll());    // generic method
        System.out.println("Suspicious pairs: " + (suspicious.isEmpty() ? "none" : suspicious));
        System.out.printf("Most similar pair: %s & %s (%.1f%%)%n",
                best.getDocA(), best.getDocB(), best.getFinalScore());

        saveToDatabase();
    }

    // Two texts typed by the user (uses the Document(String) constructor).
    private static void compareTypedTexts() throws InvalidDocumentException {
        String first = readLine("Type the first text : ");
        String second = readLine("Type the second text: ");
        List<Document> docs = new ArrayList<>();
        docs.add(new Document(first));        // throws InvalidDocumentException if empty
        docs.add(new Document(second));
        List<ComparisonResult> results = checker.compare(docs);
        manager.replaceAll(results);
        ComparisonResult r = results.get(0);
        System.out.printf("Word frequency (cosine): %.1f%%%n", r.getCosine());
        System.out.printf("Shared vocabulary      : %.1f%%%n", r.getJaccard());
        System.out.printf("Common phrases         : %.1f%%  %s%n", r.getPhraseOverlap(), r.getCommonPhrases());
        System.out.printf("FINAL SCORE            : %.1f%%  -> %s%n", r.getFinalScore(), r.getVerdict());
    }

    // Report (text file), results (CSV file) and a backup of the previous CSV (byte streams).
    private static void saveFiles(String report) throws IOException {
        String csv = OUTPUT_DIR + "/results.csv";
        if (new File(csv).exists()) {
            FileHandler.copyFile(csv, OUTPUT_DIR + "/results_backup.csv");
        }
        FileHandler.writeFile(OUTPUT_DIR + "/report.txt", report);
        FileHandler.exportCsv(csv, manager.getAll());
        System.out.println("Saved: output/report.txt and output/results.csv");
        System.out.println("CSV check: read back " + FileHandler.importCsv(csv).size() + " rows");
    }

    private static void importCsvAndShow() throws IOException {
        List<ComparisonResult> imported = FileHandler.importCsv(OUTPUT_DIR + "/results.csv");
        Helper.printAll("Imported " + imported.size() + " valid rows:", imported);
        manager.replaceAll(imported);
    }

    // ================= browse the results (collections) =================

    private static void browseMenu() {
        if (manager.isEmpty()) {
            System.out.println("No results yet. Run a comparison first (menu 1, 2 or 3).");
            return;
        }
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- BROWSE RESULTS (" + manager.size() + " pairs) ---");
            System.out.println(" 1. Sort by score   2. Sort by name   3. Top N   4. Score at least X");
            System.out.println(" 5. Search document 6. Page view      7. Forward/backward");
            System.out.println(" 8. Remove below X  9. Statistics     0. Back");
            choice = readInt("Choose 0-9: ", 0, 9);

            switch (choice) {
                case 1: manager.sortByScoreDescending(); Helper.printAll("Highest first:", manager.getAll()); break;
                case 2: manager.sortByName(); Helper.printAll("By name:", manager.getAll()); break;
                case 3: Helper.printAll("Top results:", manager.top(readInt("How many? ", 1, 100))); break;
                case 4: Helper.printAll("Matches:", manager.atLeast(readDouble("Minimum score (0-100): ", 0, 100))); break;
                case 5: Helper.printAll("Found:", manager.findByDocument(readLine("Document name: "))); break;
                case 6: showPage(); break;
                case 7: Helper.printAll("Iterating:", manager.forwardAndBackward()); break;
                case 8:
                    int removed = manager.removeBelow(readDouble("Remove results below (0-100): ", 0, 100));
                    System.out.println(removed + " removed, " + manager.size() + " left");
                    if (manager.isEmpty()) choice = 0;
                    break;
                case 9: showStatistics(); break;
                default: break;
            }
        }
    }

    private static void showPage() {
        int size = readInt("Results per page (1-10): ", 1, 10);
        int pages = (manager.size() + size - 1) / size;
        int page = readInt("Page number (1-" + pages + "): ", 1, pages);
        Helper.printAll("Page " + page + " of " + pages + ":", manager.page(page, size));
    }

    private static void showStatistics() {
        System.out.printf("Average score : %.1f%%%n", manager.averageScore());
        System.out.println("Most similar  : " + manager.mostSimilar());
        System.out.println("Documents     : " + manager.documentNames());
        System.out.println("Pairs by level: " + manager.countByLevel());
        Helper.printAll("Recent actions (newest first):", manager.getHistory());
    }

    // ================= database (JDBC) =================

    private static void databaseMenu() {
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- DATABASE ---");
            System.out.println(" 1. Save last results   2. Show all   3. Show score at least X");
            System.out.println(" 4. Change a verdict    5. Delete one 6. Count rows   0. Back");
            choice = readInt("Choose 0-6: ", 0, 6);
            if (choice == 0) break;

            DatabaseHelper db = new DatabaseHelper();
            try {
                new File(OUTPUT_DIR).mkdirs();
                db.createTable();
                switch (choice) {
                    case 1:
                        if (manager.isEmpty()) { System.out.println("No results to save."); break; }
                        db.clearAll();
                        db.saveAll(manager.getAll());
                        System.out.println("Saved " + db.count() + " rows."); break;
                    case 2: Helper.printAll("Saved rows:", db.readAll()); break;
                    case 3: Helper.printAll("Rows:", db.readAtLeast(readDouble("Minimum score (0-100): ", 0, 100))); break;
                    case 4:
                        int id = readInt("Row id: ", 1, 1000000);
                        String verdict = readLine("New verdict: ");
                        System.out.println(db.updateVerdict(id, verdict) + " row(s) changed"); break;
                    case 5: System.out.println(db.delete(readInt("Row id: ", 1, 1000000)) + " row(s) deleted"); break;
                    default: System.out.println("Rows in table: " + db.count());
                }
            } catch (SQLException e) {
                System.out.println("Database problem: " + e.getMessage());
                System.out.println("(put the SQLite JDBC jar in the lib folder - see README)");
                return;
            }
        }
    }

    // Used after each comparison. Without the driver jar this just prints a hint and the program goes on.
    private static void saveToDatabase() {
        DatabaseHelper db = new DatabaseHelper();
        try {
            new File(OUTPUT_DIR).mkdirs();
            db.createTable();
            db.clearAll();
            db.saveAll(manager.getAll());
            System.out.println("\nDatabase rows:");
            for (ResultRecord row : db.readAll()) {
                System.out.println("  " + row);
            }
        } catch (SQLException e) {
            System.out.println("\nDatabase skipped: " + e.getMessage());
            System.out.println("(add lib/sqlite-jdbc.jar to enable it - see README)");
        }
    }

    // ================= concept demos =================

    private static void demoMenu() {
        int choice = -1;
        while (choice != 0) {
            System.out.println("\n--- CONCEPT DEMOS ---");
            System.out.println(" 1. Objects & inheritance     2. Strings & wrapper classes");
            System.out.println(" 3. Exceptions                4. Collections");
            System.out.println(" 5. Lambdas, streams, generics 6. Threads   7. All   0. Back");
            choice = readInt("Choose 0-7: ", 0, 7);
            runDemo(choice);
        }
    }

    private static void runDemo(int choice) {
        if (choice == 1 || choice == 7) ObjectDemo.run();
        if (choice == 2 || choice == 7) StringDemo.run();
        if (choice == 3 || choice == 7) ExceptionDemo.run();
        if (choice == 4 || choice == 7) CollectionDemo.run();
        if (choice == 5 || choice == 7) StreamDemo.run();
        if (choice == 6 || choice == 7) ThreadDemo.run();
    }

    // ================= safe keyboard input (input validation) =================

    // Returns null when there is no more input (for example when the input is piped from a file).
    private static String readLine(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }

    // Asks again and again until the user types a whole number between min and max.
    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            if (text == null) return min;             // no more input -> stop asking
            try {
                int value = Integer.parseInt(text);   // NumberFormatException (unchecked) if not a number
                if (value >= min && value <= max) return value;
                System.out.println("  Please type a number from " + min + " to " + max);
            } catch (NumberFormatException e) {
                System.out.println("  '" + text + "' is not a whole number");
            }
        }
    }

    private static double readDouble(String prompt, double min, double max) {
        while (true) {
            String text = readLine(prompt);
            if (text == null) return min;
            try {
                double value = Double.parseDouble(text);
                if (value >= min && value <= max) return value;
                System.out.println("  Please type a number from " + min + " to " + max);
            } catch (NumberFormatException e) {
                System.out.println("  '" + text + "' is not a number");
            }
        }
    }
}
