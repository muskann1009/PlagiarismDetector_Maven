package plagiarism.service;

import plagiarism.model.ComparisonResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

// Record management: keeps the comparison results and offers sort / search / filter operations.
// Each method shows which collection fits which job.
public class ResultManager {
    // ArrayList: fast access by index, good for a list we mostly read and sort.
    private final List<ComparisonResult> results = new ArrayList<>();
    // ArrayDeque used as a STACK (Deque): the newest action is on top.
    private final Deque<String> history = new ArrayDeque<>();

    public void replaceAll(List<ComparisonResult> newResults) {
        results.clear();
        results.addAll(newResults);
        history.push("Loaded " + newResults.size() + " results");
    }

    public boolean isEmpty() { return results.isEmpty(); }
    public int size() { return results.size(); }

    // Collections.unmodifiableList: the caller can read but not change our list.
    public List<ComparisonResult> getAll() {
        return Collections.unmodifiableList(results);
    }

    // ---------- sorting (Comparable / Comparator) ----------

    // Natural order (Comparable) reversed -> highest score first.
    public void sortByScoreDescending() {
        Collections.sort(results, Collections.reverseOrder());
        history.push("Sorted by score");
    }

    // Comparator written as a lambda / method reference: sort by document name, then by the second name.
    public void sortByName() {
        results.sort(Comparator.comparing(ComparisonResult::getDocA)
                .thenComparing(ComparisonResult::getDocB));
        history.push("Sorted by name");
    }

    // ---------- searching / filtering ----------

    // Stream + lambda: results with a score of at least minScore.
    public List<ComparisonResult> atLeast(double minScore) {
        return results.stream()
                .filter(r -> r.getFinalScore() >= minScore)
                .collect(Collectors.toList());
    }

    // Results that involve a document with this name.
    public List<ComparisonResult> findByDocument(String name) {
        return results.stream()
                .filter(r -> r.getDocA().equalsIgnoreCase(name) || r.getDocB().equalsIgnoreCase(name))
                .collect(Collectors.toList());
    }

    // PriorityQueue: always gives the "smallest" element first. With a reversed Comparator
    // the biggest score comes out first, so poll() n times = top n results.
    public List<ComparisonResult> top(int n) {
        Queue<ComparisonResult> queue = new PriorityQueue<>(Collections.reverseOrder());
        queue.addAll(results);
        List<ComparisonResult> top = new ArrayList<>();
        while (top.size() < n && !queue.isEmpty()) {
            top.add(queue.poll());
        }
        return top;
    }

    // Pagination with skip() + limit(): page 1 = first "size" results.
    public List<ComparisonResult> page(int pageNumber, int size) {
        return results.stream()
                .skip((long) (pageNumber - 1) * size)
                .limit(size)
                .collect(Collectors.toList());
    }

    // ---------- changing the list while looping ----------

    // Iterator.remove() is the SAFE way to delete while looping
    // (calling results.remove() inside a for-each loop throws ConcurrentModificationException).
    public int removeBelow(double minScore) {
        int removed = 0;
        Iterator<ComparisonResult> it = results.iterator();
        while (it.hasNext()) {
            if (it.next().getFinalScore() < minScore) {
                it.remove();
                removed++;
            }
        }
        history.push("Removed " + removed + " results below " + minScore);
        return removed;
    }

    // ListIterator can walk forwards AND backwards.
    public List<String> forwardAndBackward() {
        List<String> lines = new ArrayList<>();
        ListIterator<ComparisonResult> it = results.listIterator();
        while (it.hasNext()) {
            lines.add("forward  " + (it.nextIndex() + 1) + ": " + it.next());
        }
        while (it.hasPrevious()) {
            lines.add("backward " + (it.previousIndex() + 1) + ": " + it.previous());
        }
        return lines;
    }

    // ---------- statistics ----------

    // Collections.max uses the natural order (compareTo) of ComparisonResult.
    public ComparisonResult mostSimilar() {
        return Collections.max(results);
    }

    public double averageScore() {
        return results.stream().mapToDouble(ComparisonResult::getFinalScore).average().orElse(0);
    }

    // TreeSet: unique names, automatically sorted A-Z.
    public Set<String> documentNames() {
        Set<String> names = new TreeSet<>();
        for (ComparisonResult r : results) {
            names.add(r.getDocA());
            names.add(r.getDocB());
        }
        return names;
    }

    // TreeMap: level -> how many pairs (keys sorted: HIGH, LOW, MODERATE).
    public Map<String, Integer> countByLevel() {
        Map<String, Integer> counts = new TreeMap<>();
        for (ComparisonResult r : results) {
            counts.merge(r.getLevel(), 1, Integer::sum);
        }
        return counts;
    }

    // The history is a stack: newest first.
    public List<String> getHistory() {
        return new ArrayList<>(history);
    }
}
