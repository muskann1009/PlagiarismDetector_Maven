package plagiarism.similarity;

import java.util.Map;

// Compares word COUNTS. Same words used the same number of times = 100%.
// formula: (a . b) / (|a| * |b|)
public class CosineSimilarity extends BaseSimilarity {

    public CosineSimilarity() {
        super("Cosine (word frequency)");    // call the parent constructor
    }

    @Override
    public double calculate(Map<String, Integer> a, Map<String, Integer> b) {
        double dot = 0, sumA = 0, sumB = 0;

        for (Map.Entry<String, Integer> e : a.entrySet()) {
            int countInB = b.getOrDefault(e.getKey(), 0);
            dot += e.getValue() * countInB;
            sumA += e.getValue() * e.getValue();
        }
        for (int count : b.values()) {
            sumB += count * count;
        }

        if (sumA == 0 || sumB == 0) return 0;
        return dot / (Math.sqrt(sumA) * Math.sqrt(sumB)) * 100;
    }
}
