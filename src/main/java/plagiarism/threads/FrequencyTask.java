package plagiarism.threads;

import plagiarism.model.Document;
import plagiarism.model.WordFrequency;
import plagiarism.text.TextCleaner;

import java.util.Map;

// One thread analyses ONE document (clean text + count words).
// Several FrequencyTasks run at the same time (concurrency). They all write into one shared map,
// so that map must be thread-safe: we use a ConcurrentHashMap (see PlagiarismChecker).
public class FrequencyTask implements Runnable {
    private final Document doc;
    private final Map<String, WordFrequency> results;

    public FrequencyTask(Document doc, Map<String, WordFrequency> results) {
        this.doc = doc;
        this.results = results;
    }

    @Override
    public void run() {
        String[] words = TextCleaner.toWords(doc.getText());
        results.put(doc.getName(), new WordFrequency(words));
    }
}
