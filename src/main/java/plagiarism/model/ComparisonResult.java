package plagiarism.model;

import java.util.List;

// Result of comparing two documents.
// Implements Comparable -> a list of results can be sorted with Collections.sort().
public class ComparisonResult implements Comparable<ComparisonResult> {
    public static final double HIGH_LIMIT = 70;       // static final = constant
    public static final double MODERATE_LIMIT = 40;

    private final String docA;
    private final String docB;
    private final double cosine;
    private final double jaccard;
    private final double phraseOverlap;
    private final List<String> commonPhrases;

    public ComparisonResult(String docA, String docB, double cosine, double jaccard,
                            double phraseOverlap, List<String> commonPhrases) {
        if (docA == null || docB == null) {
            throw new IllegalArgumentException("Document names must not be null");   // unchecked
        }
        this.docA = docA;
        this.docB = docB;
        this.cosine = checkPercent("cosine", cosine);
        this.jaccard = checkPercent("jaccard", jaccard);
        this.phraseOverlap = checkPercent("phraseOverlap", phraseOverlap);
        this.commonPhrases = commonPhrases;
    }

    // A percentage must be between 0 and 100 (tiny rounding errors are allowed).
    private static double checkPercent(String label, double value) {
        if (Double.isNaN(value) || value < 0 || value > 100.001) {
            throw new IllegalArgumentException(label + " must be between 0 and 100 but was " + value);
        }
        return Math.min(value, 100);
    }

    public String getDocA() { return docA; }
    public String getDocB() { return docB; }
    public double getCosine() { return cosine; }
    public double getJaccard() { return jaccard; }
    public double getPhraseOverlap() { return phraseOverlap; }
    public List<String> getCommonPhrases() { return commonPhrases; }

    // Final score = average of word-frequency similarity and phrase overlap
    public double getFinalScore() {
        return (cosine + phraseOverlap) / 2;
    }

    // Method overloading: same name, different parameters.
    public String getLevel() {
        return getLevel(getFinalScore());
    }

    public static String getLevel(double score) {
        if (score >= HIGH_LIMIT) return "HIGH";
        if (score >= MODERATE_LIMIT) return "MODERATE";
        return "LOW";
    }

    public String getVerdict() {
        String level = getLevel();
        if (level.equals("HIGH")) return "HIGH - likely plagiarism";
        if (level.equals("MODERATE")) return "MODERATE - needs review";
        return "LOW - looks original";
    }

    // Natural order = by final score (lowest to highest)
    @Override
    public int compareTo(ComparisonResult other) {
        return Double.compare(this.getFinalScore(), other.getFinalScore());
    }

    @Override
    public String toString() {
        return String.format("%s vs %s = %.1f%% (%s)", docA, docB, getFinalScore(), getLevel());
    }
}
