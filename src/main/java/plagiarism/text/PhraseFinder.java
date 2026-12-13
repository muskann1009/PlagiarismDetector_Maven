package plagiarism.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Step 4: find common phrases (groups of N words in a row).
public class PhraseFinder {
    private final int phraseSize;

    public PhraseFinder() {
        this(3);                       // default: phrases of 3 words
    }

    public PhraseFinder(int phraseSize) {
        if (phraseSize < 1) {
            throw new IllegalArgumentException("Phrase size must be at least 1");
        }
        this.phraseSize = phraseSize;
    }

    // "a b c d" with size 3 -> ["a b c", "b c d"]
    public Set<String> getPhrases(String[] words) {
        Set<String> phrases = new LinkedHashSet<>();   // no duplicates + keeps the original order
        for (int i = 0; i + phraseSize <= words.length; i++) {
            String[] part = Arrays.copyOfRange(words, i, i + phraseSize);
            phrases.add(String.join(" ", part));
        }
        return phrases;
    }

    public List<String> findCommon(String[] words1, String[] words2) {
        Set<String> common = getPhrases(words1);
        common.retainAll(getPhrases(words2));
        return new ArrayList<>(common);
    }

    // % of the smaller document's phrases that also appear in the other one
    public double overlapPercent(String[] words1, String[] words2) {
        int common = findCommon(words1, words2).size();
        int smaller = Math.min(getPhrases(words1).size(), getPhrases(words2).size());
        if (smaller == 0) return 0;
        return (double) common / smaller * 100;
    }
}
