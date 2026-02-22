package ru.solonchev;

import lombok.SneakyThrows;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class LockBLockingQueue<T> implements CustomBLockingQueue<T> {

    private final int capacity;
    private final LinkedList<T> list = new LinkedList<>();
    private final Lock lock = new ReentrantLock(true);
    private final Condition queueIsEmpty = lock.newCondition();
    private final Condition queueIsOverflowed = lock.newCondition();

    public LockBLockingQueue(int capacity) {
        this.capacity = capacity;
    }

    @SneakyThrows
    public void enqueue(@NotNull T element) {
        lock.lock();
        try {
            while (list.size() == capacity) {
                queueIsOverflowed.await();
            }
            list.addLast(element);
            queueIsEmpty.signalAll();
        } finally {
            lock.unlock();
        }
    }

    @SneakyThrows
    public @NotNull T dequeue() {
        lock.lock();
        try {
            while (list.isEmpty()) {
                queueIsEmpty.await();
            }
            T result = list.removeFirst();
            queueIsOverflowed.signalAll();
            return result;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int size() {
        lock.lock();
        try {
            return list.size();
        } finally {
            lock.unlock();
        }
    }

}
