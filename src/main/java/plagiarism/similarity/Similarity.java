package plagiarism.similarity;

import java.util.Map;

// INTERFACE: a contract. Every similarity method must give a percentage and a name.
public interface Similarity {
    double calculate(Map<String, Integer> a, Map<String, Integer> b);

    String getName();

    // default method: ready-made code that every implementing class gets for free
    default String describe(Map<String, Integer> a, Map<String, Integer> b) {
        return String.format("%s = %.1f%%", getName(), calculate(a, b));
    }
}
