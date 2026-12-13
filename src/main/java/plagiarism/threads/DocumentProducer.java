package plagiarism.threads;

import plagiarism.files.FileHandler;
import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;

import java.io.IOException;
import java.util.List;

// Thread 1 (implements Runnable): reads files from disk and puts them in the shared buffer.
public class DocumentProducer implements Runnable {
    private final List<String> paths;
    private final SharedBuffer<Document> buffer;

    public DocumentProducer(List<String> paths, SharedBuffer<Document> buffer) {
        this.paths = paths;
        this.buffer = buffer;
    }

    @Override
    public void run() {
        try {
            for (String path : paths) {
                try {
                    Document doc = FileHandler.loadDocument(path);
                    buffer.put(doc);
                    System.out.println("  [Producer] loaded " + doc.getName());
                } catch (IOException | InvalidDocumentException e) {   // multi-catch: bad files are skipped
                    System.out.println("  [Producer] skipped " + path + " -> " + e.getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();     // keep the "interrupted" flag for the caller
        } finally {
            buffer.setFinished();   // ALWAYS tell the consumer "no more documents", even after an error
        }
    }
}
