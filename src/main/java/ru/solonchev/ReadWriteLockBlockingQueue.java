package ru.solonchev;

import lombok.SneakyThrows;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ReadWriteLockBlockingQueue<T> implements CustomBLockingQueue<T> {

    private final int capacity;
    private final List<T> list = new LinkedList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock(true);
    private final Lock readLock = lock.readLock();
    private final Lock writeLock = lock.writeLock();
    private final Condition queueIsEmpty = writeLock.newCondition();
    private final Condition queueIsOverflowed = writeLock.newCondition();

    public ReadWriteLockBlockingQueue(int capacity) {
        this.capacity = capacity;
    }

    @SneakyThrows
    public void enqueue(@NotNull T element) {
        writeLock.lock();
        try {
            while (list.size() == capacity) {
                queueIsOverflowed.await();
            }
            list.addLast(element);
            queueIsEmpty.signalAll();
        } finally {
            writeLock.unlock();
        }
    }

    @SneakyThrows
    public @NotNull T dequeue() {
        writeLock.lock();
        try {
            while (list.isEmpty()) {
                queueIsEmpty.await();
            }
            T result = list.removeFirst();
            queueIsOverflowed.signalAll();
            return result;
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public int size() {
        readLock.lock();
        try {
            return list.size();
        } finally {
            readLock.unlock();
        }
    }

}
