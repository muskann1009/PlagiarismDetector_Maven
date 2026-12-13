package plagiarism.threads;

import java.util.LinkedList;
import java.util.Queue;

// Shared "box" between a producer thread and a consumer thread (a GENERIC class: T = item type).
// synchronized = only one thread at a time may run these methods (the object's intrinsic lock / monitor).
// wait()/notifyAll() = threads take turns: wait until the condition is true, then wake the others.
public class SharedBuffer<T> {
    private final Queue<T> queue = new LinkedList<>();   // Queue: first in, first out
    private final int capacity;
    private boolean finished = false;

    public SharedBuffer(int capacity) {
        this.capacity = capacity;
    }

    // Producer calls this. If the box is full, wait until there is space.
    public synchronized void put(T item) throws InterruptedException {
        while (queue.size() == capacity) {      // guarded block: always check the condition in a loop
            wait();                             // releases the lock and sleeps (state WAITING)
        }
        queue.add(item);
        notifyAll();                            // wake up the consumer
    }

    // Consumer calls this. If the box is empty, wait for an item.
    // Returns null when the producer is done and nothing is left.
    public synchronized T take() throws InterruptedException {
        while (queue.isEmpty() && !finished) {
            wait();
        }
        if (queue.isEmpty()) {
            return null;
        }
        T item = queue.poll();
        notifyAll();                            // wake up the producer
        return item;
    }

    // Producer calls this when everything has been sent.
    public synchronized void setFinished() {
        finished = true;
        notifyAll();
    }
}
