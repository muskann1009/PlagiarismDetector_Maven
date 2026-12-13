package plagiarism.demo;

import plagiarism.threads.SharedBuffer;

import java.lang.management.ManagementFactory;
import java.util.concurrent.atomic.AtomicInteger;

// Threads: basics, lifecycle, daemon/priority, interrupt, race condition, synchronization, wait/notify.
public class ThreadDemo {

    public static void run() {
        System.out.println("\n===== THREADS =====");
        try {
            basics();
            sequentialVersusConcurrent();
            lifecycle();
            interruptDemo();
            daemonAndPriority();
            raceCondition();
            visibility();
            producerConsumer();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // 1. Program, process, thread
    private static void basics() {
        // Program = file on disk. Process = a running program (own memory). Thread = a path of execution
        // INSIDE a process (threads of one process share its memory).
        System.out.println("  1. process id@host = " + ManagementFactory.getRuntimeMXBean().getName());
        System.out.println("     current thread  = " + Thread.currentThread().getName());
        System.out.println("     CPU cores       = " + Runtime.getRuntime().availableProcessors()
                + " (parallelism needs several cores; concurrency also works on one core by switching)");
    }

    // 2. start() creates a NEW thread; run() is just a normal method call in the current thread.
    private static void sequentialVersusConcurrent() throws InterruptedException {
        Runnable task = () -> {
            sleep(200);
            System.out.println("       task done in thread " + Thread.currentThread().getName());
        };

        System.out.println("  2. run() x3 (same thread, one after another):");
        long start = System.currentTimeMillis();
        for (int i = 0; i < 3; i++) task.run();
        System.out.println("     sequential took about " + (System.currentTimeMillis() - start) + " ms");

        System.out.println("     start() x3 (three threads at the same time):");
        start = System.currentTimeMillis();
        Thread[] threads = new Thread[3];
        for (int i = 0; i < 3; i++) {
            threads[i] = new Thread(task, "worker-" + i);    // Thread + Runnable
            threads[i].start();
        }
        for (Thread t : threads) t.join();                   // join(): wait until the thread is finished
        System.out.println("     concurrent took about " + (System.currentTimeMillis() - start) + " ms");

        // The other way to create a thread: extend Thread and override run().
        class Greeter extends Thread {
            @Override
            public void run() {
                System.out.println("     Greeter (extends Thread) says hi from " + getName());
            }
        }
        Greeter greeter = new Greeter();
        greeter.start();
        greeter.join();
    }

    // 3. The six thread states
    private static void lifecycle() throws InterruptedException {
        System.out.println("  3. thread states");
        Object lock = new Object();

        Thread sleeper = new Thread(() -> sleep(300));
        System.out.println("     before start()          : " + sleeper.getState());   // NEW
        sleeper.start();
        Thread.sleep(100);
        System.out.println("     inside sleep(300)       : " + sleeper.getState());   // TIMED_WAITING
        sleeper.join();
        System.out.println("     after finishing         : " + sleeper.getState());   // TERMINATED

        Thread spinner = new Thread(() -> {
            long end = System.currentTimeMillis() + 200;
            while (System.currentTimeMillis() < end) { /* busy */ }
        });
        spinner.start();
        Thread.sleep(50);
        System.out.println("     busy working            : " + spinner.getState());   // RUNNABLE
        spinner.join();

        Thread blocked = new Thread(() -> {
            synchronized (lock) { /* needs the lock */ }
        });
        synchronized (lock) {                                  // main thread owns the lock
            blocked.start();
            Thread.sleep(100);
            System.out.println("     waiting for a lock      : " + blocked.getState());   // BLOCKED
        }
        blocked.join();

        Thread waiter = new Thread(() -> {
            synchronized (lock) {
                try {
                    lock.wait();                               // waits for notify()
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        waiter.start();
        Thread.sleep(100);
        System.out.println("     inside wait()           : " + waiter.getState());    // WAITING
        synchronized (lock) {
            lock.notifyAll();
        }
        waiter.join();
    }

    // 4. interrupt() politely asks a thread to stop. sleep()/wait()/join() then throw InterruptedException.
    private static void interruptDemo() throws InterruptedException {
        Thread worker = new Thread(() -> {
            try {
                Thread.sleep(5000);
                System.out.println("     worker finished normally");
            } catch (InterruptedException e) {
                System.out.println("     worker was interrupted and stops early");
            }
        });
        System.out.println("  4. interrupt");
        worker.start();
        Thread.sleep(100);
        worker.interrupt();
        worker.join();
    }

    // 5. Daemon threads die when all normal threads are finished. Priority is only a hint to the scheduler.
    private static void daemonAndPriority() throws InterruptedException {
        Thread daemon = new Thread(() -> {
            while (true) {
                sleep(50);
            }
        }, "background-daemon");
        daemon.setDaemon(true);                // must be set BEFORE start()
        daemon.start();
        Thread low = new Thread(() -> { });
        low.setPriority(Thread.MIN_PRIORITY);
        System.out.println("  5. daemon? " + daemon.isDaemon() + ", main daemon? " + Thread.currentThread().isDaemon()
                + ", priorities: low = " + low.getPriority() + ", main = " + Thread.currentThread().getPriority()
                + ", max = " + Thread.MAX_PRIORITY + " (the OS decides the real order)");
    }

    // 6. Race condition: two threads change the same variable.
    static class UnsafeCounter {
        int count = 0;
        void increment() { count++; }                         // read, add, write = 3 steps (NOT atomic)
    }

    static class SyncMethodCounter {
        private int count = 0;
        synchronized void increment() { count++; }            // only one thread at a time (lock = this)
        synchronized int get() { return count; }
    }

    static class SyncBlockCounter {
        private final Object lock = new Object();
        private int count = 0;
        void increment() {
            synchronized (lock) {                             // critical section: as small as possible
                count++;
            }
        }
        int get() {
            synchronized (lock) { return count; }
        }
    }

    // Starts two threads that run the same work at the same time and waits for both.
    private static void runTwoThreads(Runnable work) throws InterruptedException {
        Thread t1 = new Thread(work);
        Thread t2 = new Thread(work);
        t1.start(); t2.start();
        t1.join(); t2.join();
    }

    private static void raceCondition() throws InterruptedException {
        final int times = 1000000;
        UnsafeCounter unsafe = new UnsafeCounter();
        SyncMethodCounter syncMethod = new SyncMethodCounter();
        SyncBlockCounter syncBlock = new SyncBlockCounter();
        AtomicInteger atomic = new AtomicInteger();           // atomic = one indivisible step

        // Each counter gets its own run, so the threads really fight over ONE variable.
        runTwoThreads(() -> { for (int i = 0; i < times; i++) unsafe.increment(); });
        runTwoThreads(() -> { for (int i = 0; i < times; i++) syncMethod.increment(); });
        runTwoThreads(() -> { for (int i = 0; i < times; i++) syncBlock.increment(); });
        runTwoThreads(() -> { for (int i = 0; i < times; i++) atomic.incrementAndGet(); });

        System.out.println("  6. race condition: 2 threads x " + times + " increments, expected " + (2 * times));
        System.out.println("     no protection      : " + unsafe.count + "   <- may be WRONG (lost updates)");
        System.out.println("     synchronized method: " + syncMethod.get());
        System.out.println("     synchronized block : " + syncBlock.get());
        System.out.println("     AtomicInteger      : " + atomic.get());
    }

    // 7. Visibility: without volatile a thread may never see a change made by another thread.
    private static volatile boolean running = true;

    private static void visibility() throws InterruptedException {
        Thread loop = new Thread(() -> {
            long rounds = 0;
            while (running) {                      // volatile: always read the newest value
                rounds++;
            }
            System.out.println("     loop saw running = false and stopped");
        });
        System.out.println("  7. volatile flag");
        loop.start();
        Thread.sleep(100);
        running = false;
        loop.join();
    }

    // 8. wait()/notifyAll(): producer-consumer with the project's SharedBuffer.
    private static void producerConsumer() throws InterruptedException {
        SharedBuffer<Integer> buffer = new SharedBuffer<>(2);   // room for only 2 items
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) {
                    buffer.put(i);                  // waits when the box is full
                    System.out.println("     produced " + i);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                buffer.setFinished();
            }
        });
        Thread consumer = new Thread(() -> {
            try {
                Integer item;
                while ((item = buffer.take()) != null) {      // waits when the box is empty
                    System.out.println("     consumed " + item);
                    Thread.sleep(50);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        System.out.println("  8. producer-consumer (buffer size 2)");
        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
