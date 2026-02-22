package ru.solonchev;

import org.jetbrains.annotations.NotNull;

public interface CustomBLockingQueue<T> {

    void enqueue(@NotNull T element);

    @NotNull T dequeue();

    int size();

}
