package plagiarism.similarity;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// Compares only WHICH words are used (ignores counts).
// formula: shared words / all different words
public class JaccardSimilarity extends BaseSimilarity {

    public JaccardSimilarity() {
        super("Jaccard (shared vocabulary)");
    }

    @Override
    public double calculate(Map<String, Integer> a, Map<String, Integer> b) {
        Set<String> common = new HashSet<>(a.keySet());
        common.retainAll(b.keySet());          // keep only words in both

        Set<String> all = new HashSet<>(a.keySet());
        all.addAll(b.keySet());                // every word from both

        if (all.isEmpty()) return 0;
        return (double) common.size() / all.size() * 100;
    }
}
