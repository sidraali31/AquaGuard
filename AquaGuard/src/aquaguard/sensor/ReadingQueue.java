package aquaguard.sensor;

/**
 * Bounded buffer between sensor threads (producers) and the Monitor thread (consumer).
 * CONCEPT: wait() / notifyAll() - producers wait when full, consumer waits when empty.
 * No busy-waiting: a waiting thread uses no CPU.
 */
public class ReadingQueue {
    public static final class RawReading {
        public final String tankId;
        public final double change;
        public RawReading(String tankId, double change) { this.tankId = tankId; this.change = change; }
    }

    private final RawReading[] buffer;
    private int head, tail, count;

    public ReadingQueue(int capacity) { this.buffer = new RawReading[capacity]; }

    public synchronized void put(RawReading r) throws InterruptedException {
        while (count == buffer.length) {   // while, never if
            wait();
        }
        buffer[tail] = r;
        tail = (tail + 1) % buffer.length;
        count++;
        notifyAll();
    }

    public synchronized RawReading take() throws InterruptedException {
        while (count == 0) {
            wait();
        }
        RawReading r = buffer[head];
        buffer[head] = null;
        head = (head + 1) % buffer.length;
        count--;
        notifyAll();
        return r;
    }

    public synchronized int size() { return count; }
}
