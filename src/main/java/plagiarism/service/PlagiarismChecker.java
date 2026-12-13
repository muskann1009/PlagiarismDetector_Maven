package plagiarism.service;

import plagiarism.model.ComparisonResult;
import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;
import plagiarism.model.WordFrequency;
import plagiarism.similarity.CosineSimilarity;
import plagiarism.similarity.JaccardSimilarity;
import plagiarism.similarity.Similarity;
import plagiarism.text.PhraseFinder;
import plagiarism.threads.DocumentConsumer;
import plagiarism.threads.DocumentProducer;
import plagiarism.threads.FrequencyTask;
import plagiarism.threads.SharedBuffer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// The "brain" of the project: reads documents, counts words and compares every pair.
public class PlagiarismChecker {
    // Polymorphism: the variables are of the interface type, the objects are different classes.
    private final Similarity cosine = new CosineSimilarity();
    private final Similarity jaccard = new JaccardSimilarity();
    private final PhraseFinder finder = new PhraseFinder();

    private Map<String, WordFrequency> frequencies = new LinkedHashMap<>();   // keeps document order
    private List<String> names = new ArrayList<>();
    private double[][] matrix = new double[0][0];                              // 2D array

    // STEP 1: read files with TWO threads. Producer reads the files, consumer collects the Documents.
    public List<Document> readDocuments(List<String> paths) {
        System.out.println("\nReading documents with 2 threads...");
        SharedBuffer<Document> buffer = new SharedBuffer<>(2);
        List<Document> docs = new ArrayList<>();

        Thread producer = new Thread(new DocumentProducer(paths, buffer), "Producer");
        Thread consumer = new Thread(new DocumentConsumer(buffer, docs), "Consumer");

        System.out.println("  Producer state before start: " + producer.getState());   // NEW
        producer.start();
        consumer.start();

        try {
            producer.join();     // wait until both threads are finished
            consumer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("  Producer state after join  : " + producer.getState());   // TERMINATED
        return docs;
    }

    // STEP 2 + 3 + 4 + 5: analyse every document (one thread each), then compare all pairs.
    public List<ComparisonResult> compare(List<Document> docs) throws InvalidDocumentException {
        if (docs.size() < 2) {
            throw new InvalidDocumentException("Need at least 2 valid documents, found " + docs.size());
        }
        analyse(docs);

        List<ComparisonResult> results = new ArrayList<>();
        matrix = new double[docs.size()][docs.size()];

        for (int i = 0; i < names.size(); i++) {
            matrix[i][i] = 100;                      // a document is 100% similar to itself
            for (int j = i + 1; j < names.size(); j++) {
                ComparisonResult r = compareTwo(names.get(i), names.get(j));
                results.add(r);
                matrix[i][j] = r.getFinalScore();    // the matrix is symmetric
                matrix[j][i] = r.getFinalScore();
            }
        }
        return results;
    }

    // Clean + count words. One thread per document, all running at the same time.
    private void analyse(List<Document> docs) throws InvalidDocumentException {
        Map<String, WordFrequency> shared = new ConcurrentHashMap<>();   // thread-safe map
        List<Thread> threads = new ArrayList<>();
        names = new ArrayList<>();

        for (Document d : docs) {
            if (names.contains(d.getName())) {
                throw new InvalidDocumentException("Two documents have the same name: " + d.getName());
            }
            names.add(d.getName());
            Thread t = new Thread(new FrequencyTask(d, shared), "Analyse-" + d.getName());
            threads.add(t);
            t.start();
        }
        try {
            for (Thread t : threads) {
                t.join();                            // wait for every worker before we use the results
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        frequencies = new LinkedHashMap<>();
        for (String name : names) {                  // put the results back in the original order
            frequencies.put(name, shared.get(name));
        }
    }

    // Compare two analysed documents.
    private ComparisonResult compareTwo(String nameA, String nameB) {
        WordFrequency a = frequencies.get(nameA);
        WordFrequency b = frequencies.get(nameB);
        return new ComparisonResult(nameA, nameB,
                cosine.calculate(a.getCounts(), b.getCounts()),
                jaccard.calculate(a.getCounts(), b.getCounts()),
                finder.overlapPercent(a.getWords(), b.getWords()),
                finder.findCommon(a.getWords(), b.getWords()));
    }

    public Map<String, WordFrequency> getFrequencies() { return frequencies; }
    public List<String> getNames() { return names; }
    public double[][] getMatrix() { return matrix; }
}
