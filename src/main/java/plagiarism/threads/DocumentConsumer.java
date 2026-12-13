package plagiarism.threads;

import plagiarism.model.Document;

import java.util.List;

// Thread 2: takes documents from the shared buffer and stores them in a list.
public class DocumentConsumer implements Runnable {
    private final SharedBuffer<Document> buffer;
    private final List<Document> received;

    public DocumentConsumer(SharedBuffer<Document> buffer, List<Document> received) {
        this.buffer = buffer;
        this.received = received;
    }

    @Override
    public void run() {
        try {
            Document doc;
            while ((doc = buffer.take()) != null) {
                received.add(doc);      // only this thread touches the list, so no extra locking needed
                System.out.println("  [Consumer] received " + doc.getName());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
