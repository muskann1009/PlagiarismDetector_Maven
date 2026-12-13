package plagiarism.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

// Step 3: count how many times each word appears in one document.
public class WordFrequency {
    private static final Set<String> STOP_WORDS = new HashSet<>(
            Arrays.asList("a", "an", "the", "is", "of", "and", "to", "in", "it", "on", "or", "for"));

    private final String[] words;                            // the cleaned words, in order
    private final Map<String, Integer> counts = new HashMap<>();   // word -> how many times (Integer = wrapper class)

    public WordFrequency(String[] words) {
        this.words = words;
        for (String w : words) {
            counts.merge(w, 1, Integer::sum);   // add 1 to the word's count (autoboxing int <-> Integer)
        }
    }

    public String[] getWords() { return words; }
    public int getTotalWords() { return words.length; }
    public int getCount(String word) { return counts.getOrDefault(word, 0); }

    // Read-only view: other classes can look at the map but cannot change it.
    public Map<String, Integer> getCounts() {
        return Collections.unmodifiableMap(counts);
    }

    // TreeMap keeps the keys sorted A-Z (HashMap has no order).
    public Map<String, Integer> getSortedCounts() {
        return new TreeMap<>(counts);
    }

    // Most frequent words (Stream: sorted -> limit -> map -> collect).
    public List<Pair<String, Integer>> topWords(int n) {
        return counts.entrySet().stream()
                .sorted((a, b) -> {
                    int byCount = b.getValue().compareTo(a.getValue());
                    return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
                })
                .limit(n)
                .map(e -> new Pair<>(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    // Words found in both documents (ignoring boring words like "the").
    public List<String> commonWords(WordFrequency other, int limit) {
        return counts.keySet().stream()
                .filter(w -> other.counts.containsKey(w))
                .filter(w -> !STOP_WORDS.contains(w))
                .sorted()
                .limit(limit)
                .collect(Collectors.toList());
    }
}
