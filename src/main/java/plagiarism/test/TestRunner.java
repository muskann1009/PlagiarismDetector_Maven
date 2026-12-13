package plagiarism.test;

import plagiarism.files.FileHandler;
import plagiarism.model.ComparisonResult;
import plagiarism.model.CsvFormatException;
import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;
import plagiarism.model.WordFrequency;
import plagiarism.service.PlagiarismChecker;
import plagiarism.service.ResultManager;
import plagiarism.similarity.CosineSimilarity;
import plagiarism.similarity.JaccardSimilarity;
import plagiarism.text.PhraseFinder;
import plagiarism.text.TextCleaner;
import plagiarism.threads.SharedBuffer;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// A tiny test runner (no JUnit needed). Every test has the same structure used on coding platforms:
//    INPUT  ->  run the code  ->  compare EXPECTED output with ACTUAL output  ->  PASS or FAIL
// Run it with:  java -cp out plagiarism.test.TestRunner
public class TestRunner {
    private static int passed = 0;
    private static int failed = 0;

    // A piece of code that may throw anything (used by expectException).
    interface Action {
        void run() throws Exception;
    }

    // ---------- tiny assertion helpers ----------

    static void check(String name, Object expected, Object actual) {
        if (expected.equals(actual)) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name + "  expected <" + expected + "> but got <" + actual + ">");
        }
    }

    static void checkNear(String name, double expected, double actual) {
        check(name, true, Math.abs(expected - actual) < 0.01);
        if (Math.abs(expected - actual) >= 0.01) {
            System.out.println("      expected " + expected + " but got " + actual);
        }
    }

    // The test passes only if the code throws the expected exception type.
    static void expectException(String name, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            check(name, type.getSimpleName(), "no exception");
        } catch (Exception e) {
            // isInstance: a subclass also counts (FileNotFoundException is an IOException)
            if (type.isInstance(e)) {
                check(name, type.getSimpleName(), type.getSimpleName());
            } else {
                check(name, type.getSimpleName(), e.getClass().getSimpleName());
            }
        }
    }

    // ---------- the tests ----------

    public static void main(String[] args) throws Exception {
        System.out.println("=== TEST RUN ===");
        textTests();
        similarityTests();
        modelTests();
        fileTests();
        threadTests();
        serviceTests();
        System.out.println("\nPassed: " + passed + "   Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    static void textTests() {
        check("clean: punctuation and capitals", "hello world", TextCleaner.clean("Hello, World!!"));
        check("clean: apostrophe removed", "dont stop", TextCleaner.clean("Don't   stop"));
        check("toWords: word count", 3, TextCleaner.toWords("one two, three").length);
        check("toWords: only symbols -> no words", 0, TextCleaner.toWords("!!! ???").length);

        PhraseFinder finder = new PhraseFinder(3);
        check("phrases: a b c d -> 2 phrases", 2, finder.getPhrases(new String[]{"a", "b", "c", "d"}).size());
        check("phrases: too short text -> 0", 0, finder.getPhrases(new String[]{"a", "b"}).size());
        checkNear("phrase overlap: same text = 100", 100,
                finder.overlapPercent(new String[]{"a", "b", "c", "d"}, new String[]{"a", "b", "c", "d"}));
        expectException("phrase size 0 is rejected", IllegalArgumentException.class, () -> new PhraseFinder(0));
    }

    static void similarityTests() {
        WordFrequency ab = new WordFrequency(new String[]{"a", "b"});
        WordFrequency bc = new WordFrequency(new String[]{"b", "c"});
        WordFrequency xy = new WordFrequency(new String[]{"x", "y"});
        WordFrequency aab = new WordFrequency(new String[]{"a", "a", "b"});

        check("word frequency: count of a", 2, aab.getCount("a"));
        check("word frequency: total words", 3, aab.getTotalWords());
        check("word frequency: missing word = 0", 0, aab.getCount("zzz"));

        CosineSimilarity cosine = new CosineSimilarity();
        JaccardSimilarity jaccard = new JaccardSimilarity();
        checkNear("cosine: same words = 100", 100, cosine.calculate(ab.getCounts(), ab.getCounts()));
        checkNear("cosine: no common words = 0", 0, cosine.calculate(ab.getCounts(), xy.getCounts()));
        checkNear("jaccard: {a,b} vs {b,c} = 33.33", 33.33, jaccard.calculate(ab.getCounts(), bc.getCounts()));
    }

    static void modelTests() {
        List<String> none = Collections.emptyList();
        check("level 70 = HIGH", "HIGH", ComparisonResult.getLevel(70));
        check("level 69.9 = MODERATE", "MODERATE", ComparisonResult.getLevel(69.9));
        check("level 40 = MODERATE", "MODERATE", ComparisonResult.getLevel(40));
        check("level 39.9 = LOW", "LOW", ComparisonResult.getLevel(39.9));

        ComparisonResult low = new ComparisonResult("a", "b", 10, 10, 10, none);
        ComparisonResult high = new ComparisonResult("a", "c", 90, 90, 90, none);
        check("compareTo: low < high", true, low.compareTo(high) < 0);
        checkNear("final score = average of cosine and phrase", 50, new ComparisonResult("a", "b", 60, 0, 40, none).getFinalScore());
        expectException("score 150 is rejected", IllegalArgumentException.class, () -> new ComparisonResult("a", "b", 150, 0, 0, none));

        expectException("empty text is rejected", InvalidDocumentException.class, () -> new Document("x.txt", "   "));
        expectException("symbols-only text is rejected", InvalidDocumentException.class, () -> new Document("x.txt", "!!! ???"));
        expectException("missing name is rejected", InvalidDocumentException.class, () -> new Document(null, "text"));
        int before = Document.getCount();
        try {
            new Document("ok.txt", "some words");
        } catch (InvalidDocumentException e) {
            check("valid document creation", "no exception", e.getMessage());
        }
        check("static counter goes up by 1", before + 1, Document.getCount());
    }

    static void fileTests() throws Exception {
        String dir = "output/test-files";
        List<ComparisonResult> results = new ArrayList<>();
        results.add(new ComparisonResult("a.txt", "b.txt", 80, 60, 50, Collections.<String>emptyList()));
        results.add(new ComparisonResult("a.txt", "c.txt", 10, 5, 0, Collections.<String>emptyList()));

        FileHandler.exportCsv(dir + "/results.csv", results);
        List<ComparisonResult> back = FileHandler.importCsv(dir + "/results.csv");
        check("csv round trip: row count", 2, back.size());
        check("csv round trip: names", "a.txt vs b.txt", back.get(0).getDocA() + " vs " + back.get(0).getDocB());
        checkNear("csv round trip: final score", 65, back.get(0).getFinalScore());

        FileHandler.writeFile(dir + "/bad.csv", "docA,docB,cosine,jaccard,phraseOverlap,finalScore\na,b,1,2\n");
        expectException("csv: wrong column count", CsvFormatException.class, () -> FileHandler.importCsv(dir + "/bad.csv"));
        FileHandler.writeFile(dir + "/bad2.csv", "docA,docB,cosine,jaccard,phraseOverlap,finalScore\na,b,xx,2,3,4\n");
        expectException("csv: text instead of number", CsvFormatException.class, () -> FileHandler.importCsv(dir + "/bad2.csv"));
        FileHandler.writeFile(dir + "/bad3.csv", "docA,docB,cosine,jaccard,phraseOverlap,finalScore\na,b,500,2,3,4\n");
        expectException("csv: percent above 100", CsvFormatException.class, () -> FileHandler.importCsv(dir + "/bad3.csv"));
        expectException("missing file", java.io.IOException.class, () -> FileHandler.readFile(dir + "/nothing.txt"));

        FileHandler.writeFile(dir + "/one.txt", "hello world again");
        FileHandler.copyFile(dir + "/one.txt", dir + "/two.txt");
        check("copyFile: same size", FileHandler.countBytes(dir + "/one.txt"), FileHandler.countBytes(dir + "/two.txt"));
        check("tokenizer counts words", 3, FileHandler.countWordsWithTokenizer(dir + "/one.txt"));
        check("test folder exists", true, new File(dir).isDirectory());
    }

    // Producer-consumer: everything that is put in must come out, in the same order.
    static void threadTests() throws Exception {
        SharedBuffer<Integer> buffer = new SharedBuffer<>(2);
        List<Integer> received = new ArrayList<>();
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 20; i++) buffer.put(i);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                buffer.setFinished();
            }
        });
        Thread consumer = new Thread(() -> {
            try {
                Integer item;
                while ((item = buffer.take()) != null) received.add(item);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
        check("producer-consumer: 20 items arrive", 20, received.size());
        check("producer-consumer: order kept", "[1, 2, 3]", received.subList(0, 3).toString());
        check("consumer thread finished", Thread.State.TERMINATED, consumer.getState());
    }

    static void serviceTests() throws Exception {
        PlagiarismChecker checker = new PlagiarismChecker();
        Document one = new Document("one.txt", "Solar energy is a clean and renewable source of power for every house");
        Document two = new Document("two.txt", "Solar energy is a clean and renewable source of power for every building");
        Document three = new Document("three.txt", "Cricket is a popular sport played between two teams of eleven players");

        List<ComparisonResult> results = checker.compare(Arrays.asList(one, two, three));
        check("checker: 3 documents -> 3 pairs", 3, results.size());
        check("checker: matrix is 3x3", 3, checker.getMatrix().length);
        checkNear("checker: matrix diagonal = 100", 100, checker.getMatrix()[1][1]);
        check("checker: matrix is symmetric", checker.getMatrix()[0][2], checker.getMatrix()[2][0]);
        check("checker: similar texts are HIGH", "HIGH", results.get(0).getLevel());
        check("checker: different texts are LOW", "LOW", results.get(1).getLevel());

        expectException("checker: needs 2 documents", InvalidDocumentException.class,
                () -> new PlagiarismChecker().compare(Arrays.asList(one)));
        expectException("checker: duplicate names rejected", InvalidDocumentException.class,
                () -> new PlagiarismChecker().compare(Arrays.asList(one, one)));

        ResultManager manager = new ResultManager();
        manager.replaceAll(results);
        manager.sortByScoreDescending();
        check("manager: highest first", "one.txt vs two.txt", manager.getAll().get(0).getDocA() + " vs " + manager.getAll().get(0).getDocB());
        check("manager: top(1) size", 1, manager.top(1).size());
        check("manager: atLeast(70)", 1, manager.atLeast(70).size());
        check("manager: names sorted", "[one.txt, three.txt, two.txt]", manager.documentNames().toString());
        check("manager: remove below 70", 2, manager.removeBelow(70));
        check("manager: one left", 1, manager.size());
        expectException("manager: list cannot be changed from outside", UnsupportedOperationException.class,
                () -> manager.getAll().clear());
    }
}
