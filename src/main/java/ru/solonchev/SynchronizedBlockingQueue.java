package ru.solonchev;

import lombok.SneakyThrows;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;

public class SynchronizedBlockingQueue<T> implements CustomBLockingQueue<T> {

    private final int capacity;
    private final LinkedList<T> list = new LinkedList<>();
    private final Object lock = new Object();


    public SynchronizedBlockingQueue(int capacity) {
        this.capacity = capacity;
    }

    @SneakyThrows
    public void enqueue(@NotNull T element) {
        synchronized (lock) {
            while (list.size() == capacity) {
                lock.wait();
            }
            list.addLast(element);
            lock.notifyAll();
        }
    }

    @SneakyThrows
    public @NotNull T dequeue() {
        synchronized (lock) {
            while (list.isEmpty()) {
                lock.wait();
            }
            T result = list.removeFirst();
            lock.notifyAll();
            return result;
        }
    }

    public int size() {
        synchronized (lock) {
            return list.size();
        }
    }

}
