package plagiarism.service;

import plagiarism.model.ComparisonResult;
import plagiarism.model.Pair;
import plagiarism.model.WordFrequency;

import java.util.List;
import java.util.Map;

// Step 6: builds the report as text (StringBuilder = fast way to build a long String).
// Layout: 1. documents  2. summary table (one line per pair)  3. details only for pairs that need
// attention  4. similarity matrix.
public class ReportGenerator {
    private static final int PHRASES_SHOWN = 4;

    public String build(List<ComparisonResult> results, Map<String, WordFrequency> freqs,
                        List<String> names, double[][] matrix) {
        StringBuilder sb = new StringBuilder();
        sb.append("=========================================\n");
        sb.append("   PLAGIARISM DETECTION REPORT\n");
        sb.append("=========================================\n\n");

        appendDocuments(sb, freqs, names);
        appendSummary(sb, results, names);
        appendDetails(sb, results, freqs);
        sb.append(matrixToString(names, matrix));
        return sb.toString();
    }

    // 1. Every document: how many words and the most frequent ones
    private void appendDocuments(StringBuilder sb, Map<String, WordFrequency> freqs, List<String> names) {
        sb.append("DOCUMENTS (").append(names.size()).append(")\n");
        for (String name : names) {
            WordFrequency wf = freqs.get(name);
            sb.append("  ").append(name).append(": ").append(wf.getTotalWords()).append(" words, top: ");
            for (Pair<String, Integer> p : wf.topWords(3)) {
                sb.append(p.getFirst()).append("(").append(p.getSecond()).append(") ");
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    // 2. One line per pair, highest score first (the list is already sorted)
    private void appendSummary(StringBuilder sb, List<ComparisonResult> results, List<String> names) {
        int width = columnWidth(names);
        sb.append("SUMMARY (highest similarity first)\n");
        sb.append(String.format("  %-4s%-" + width + "s%-" + width + "s%-9s%s%n", "#", "Document A", "Document B", "Score", "Verdict"));
        int number = 1;
        for (ComparisonResult r : results) {
            sb.append(String.format("  %-4d%-" + width + "s%-" + width + "s%-9s%s%n",
                    number++, r.getDocA(), r.getDocB(), String.format("%.1f%%", r.getFinalScore()), r.getLevel()));
        }
        sb.append("\n");
    }

    // 3. Details only for pairs at MODERATE or HIGH. LOW pairs are not worth reading.
    private void appendDetails(StringBuilder sb, List<ComparisonResult> results, Map<String, WordFrequency> freqs) {
        int lowCount = 0;
        sb.append("DETAILS (pairs scoring 40% or more)\n");
        for (ComparisonResult r : results) {
            if (r.getFinalScore() < ComparisonResult.MODERATE_LIMIT) {
                lowCount++;
                continue;
            }
            sb.append("\n  ").append(r.getDocA()).append("  vs  ").append(r.getDocB()).append("\n");
            sb.append(String.format("    Word frequency (cosine) : %6.1f%%%n", r.getCosine()));
            sb.append(String.format("    Shared vocabulary       : %6.1f%%%n", r.getJaccard()));
            sb.append(String.format("    Common phrases          : %6.1f%%%n", r.getPhraseOverlap()));
            sb.append(String.format("    FINAL SCORE             : %6.1f%%  -> %s%n", r.getFinalScore(), r.getVerdict()));

            List<String> phrases = r.getCommonPhrases();
            sb.append("    Shared phrases (").append(phrases.size()).append("): ");
            for (int i = 0; i < Math.min(PHRASES_SHOWN, phrases.size()); i++) {
                sb.append("\"").append(phrases.get(i)).append("\"  ");
            }
            if (phrases.size() > PHRASES_SHOWN) {
                sb.append("...");
            }
            sb.append("\n");
        }
        if (lowCount > 0) {
            sb.append("\n  ").append(lowCount).append(" more pair(s) scored below 40% (LOW) - see the summary above.\n");
        }
        sb.append("\n");
    }

    // 4. Similarity matrix: a 2D array shown as a table. The column width fits the longest name.
    public String matrixToString(List<String> names, double[][] matrix) {
        int width = columnWidth(names);
        String textFormat = "%-" + width + "s";
        String numberFormat = "%-" + width + ".1f";

        StringBuilder sb = new StringBuilder("SIMILARITY MATRIX (final score %)\n");
        sb.append(String.format("  " + textFormat, ""));
        for (String n : names) {
            sb.append(String.format(textFormat, n));
        }
        sb.append("\n");
        for (int i = 0; i < matrix.length; i++) {
            sb.append(String.format("  " + textFormat, names.get(i)));
            for (int j = 0; j < matrix[i].length; j++) {
                sb.append(String.format(numberFormat, matrix[i][j]));
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    // Column width = longest document name + 2 spaces
    private int columnWidth(List<String> names) {
        int width = 10;
        for (String n : names) {
            width = Math.max(width, n.length());
        }
        return width + 2;
    }
}