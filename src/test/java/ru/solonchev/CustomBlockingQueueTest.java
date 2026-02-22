package ru.solonchev;


import org.apache.commons.lang3.math.NumberUtils;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static ru.solonchev.TestUtility.getRandomArrayInt;
import static ru.solonchev.TestUtility.getRandomMatrixInt;
import static ru.solonchev.TestUtility.getRandomNumber;
import static ru.solonchev.TestUtility.waitForThreadState;

@Timeout(value = 10, unit = TimeUnit.SECONDS)
class CustomBlockingQueueTest {

    static Stream<Function<Integer, CustomBLockingQueue<Integer>>> queuedFactories() {
        return Stream.of(
                SynchronizedBlockingQueue::new,
                LockBLockingQueue::new,
                ReadWriteLockBlockingQueue::new
        );
    }

    @ParameterizedTest
    @MethodSource("queuedFactories")
    void enqueueElementTest_whenQueueIsNotOverflowed_storesElement(
            Function<Integer, CustomBLockingQueue<Integer>> factory
    ) {
        CustomBLockingQueue<Integer> queueUnderTest = factory.apply(NumberUtils.INTEGER_ONE);

        int elementToEnqueue = getRandomNumber();
        queueUnderTest.enqueue(elementToEnqueue);

        int dequeuedElement = queueUnderTest.dequeue();
        assertEquals(elementToEnqueue, dequeuedElement);
    }

    @ParameterizedTest
    @MethodSource("queuedFactories")
    void enqueueElementTest_whenQueueIsNotOverflowed_storesElementInOrder(
            Function<Integer, CustomBLockingQueue<Integer>> factory
    ) {
        int elementsAmount = 4;
        int[] elementsToEnqueue = getRandomArrayInt(elementsAmount);
        CustomBLockingQueue<Integer> queueUnderTest = factory.apply(elementsAmount);

        for (int element : elementsToEnqueue) {
            queueUnderTest.enqueue(element);
        }

        int[] dequeuedElements = new int[elementsAmount];
        int index = 0;
        while (queueUnderTest.size() != 0) {
            dequeuedElements[index++] = queueUnderTest.dequeue();
        }
        assertArrayEquals(elementsToEnqueue, dequeuedElements);
    }

    @ParameterizedTest
    @MethodSource("queuedFactories")
    void enqueueElementTest_whenQueueIsOverflowed_threadWaiting(
            Function<Integer, CustomBLockingQueue<Integer>> factory
    ) throws InterruptedException {
        CustomBLockingQueue<Integer> queueUnderTest = factory.apply(NumberUtils.INTEGER_ZERO);
        int elementToEnqueue = getRandomNumber();
        Thread producerThread = new Thread(() -> queueUnderTest.enqueue(elementToEnqueue));

        producerThread.start();
        waitForThreadState(producerThread, Thread.State.WAITING);

        assertEquals(Thread.State.WAITING, producerThread.getState());
    }

    @ParameterizedTest
    @MethodSource("queuedFactories")
    void dequeueElementTest_whenQueueIsEmpty_threadWaiting(
            Function<Integer, CustomBLockingQueue<Integer>> factory
    ) throws InterruptedException {
        CustomBLockingQueue<Integer> queueUnderTest = factory.apply(NumberUtils.INTEGER_TWO);
        Thread consumerThread = new Thread(queueUnderTest::dequeue);

        consumerThread.start();
        waitForThreadState(consumerThread, Thread.State.WAITING);

        assertEquals(Thread.State.WAITING, consumerThread.getState());
    }

    @ParameterizedTest
    @MethodSource("queuedFactories")
    void enqueueElementTest_whenConsumerFreesSpace_producerUnlocks(
            Function<Integer, CustomBLockingQueue<Integer>> factory
    ) throws InterruptedException {
        int elementsAmount = getRandomNumber(NumberUtils.INTEGER_ONE, 10);
        int[] elementsToEnqueue = getRandomArrayInt(elementsAmount);
        CustomBLockingQueue<Integer> queueUnderTest = factory.apply(elementsAmount);
        for (int element : elementsToEnqueue) {
            queueUnderTest.enqueue(element);
        }

        int elementTryEnqueue = getRandomNumber();
        Thread producerThread = new Thread(() -> queueUnderTest.enqueue(elementTryEnqueue));
        producerThread.start();
        waitForThreadState(producerThread, Thread.State.WAITING);
        assertEquals(Thread.State.WAITING, producerThread.getState());

        int consumedFirstElement = queueUnderTest.dequeue();

        assertEquals(elementsToEnqueue[0], consumedFirstElement);
        waitForThreadState(producerThread, Thread.State.TERMINATED);
        assertEquals(Thread.State.TERMINATED, producerThread.getState());
    }

    @ParameterizedTest
    @MethodSource("queuedFactories")
    void enqueueDequeueElementsTest_whenSeveralThreads_allEnqueuedElementsAreDequeued(
            Function<Integer, CustomBLockingQueue<Integer>> factory
    ) throws InterruptedException {
        int perProducerMessageProduce = getRandomNumber(NumberUtils.INTEGER_ONE, 3);
        int producersCount = getRandomNumber(NumberUtils.INTEGER_ONE, 10);
        int[][] elementsToProduce = getRandomMatrixInt(producersCount, perProducerMessageProduce);

        CustomBLockingQueue<Integer> queueUnderTest = factory.apply(getRandomNumber(NumberUtils.INTEGER_ONE, producersCount));

        CountDownLatch countDownLatch = new CountDownLatch(producersCount * 2);
        CopyOnWriteArrayList<Integer> storedConsumedResult = new CopyOnWriteArrayList<>();
        startProducers(queueUnderTest, countDownLatch, elementsToProduce, producersCount);
        startConsumers(queueUnderTest, storedConsumedResult, countDownLatch, producersCount, perProducerMessageProduce);
        countDownLatch.await();

        int[] expectedResult = Arrays.stream(elementsToProduce).flatMapToInt(Arrays::stream).toArray();
        int[] actualResult = storedConsumedResult.stream().mapToInt(Integer::intValue).toArray();
        Arrays.sort(expectedResult);
        Arrays.sort(actualResult);
        assertArrayEquals(expectedResult, actualResult);
    }


    private void startProducers(CustomBLockingQueue<Integer> queueUnderTest,
                                CountDownLatch countDownLatch,
                                int[][] elementsToProduce,
                                int producersCount) {
        for (int i = 0; i < producersCount; i++) {
            final int producerIndex = i;
            Thread producerThread = new Thread(() -> {
                int[] elementsToEnqueue = elementsToProduce[producerIndex];
                for (int element : elementsToEnqueue) {
                    queueUnderTest.enqueue(element);
                }
                countDownLatch.countDown();
            });
            producerThread.start();
        }
    }

    private void startConsumers(CustomBLockingQueue<Integer> queueUnderTest,
                                 CopyOnWriteArrayList<Integer> result,
                                 CountDownLatch countDownLatch,
                                 int consumersCount,
                                 int elementsPerConsumer) {
        for (int i = 0; i < consumersCount; i++) {
            Thread consumerThread = new Thread(() -> {
               for (int j = 0; j < elementsPerConsumer; j++) {
                   result.add(queueUnderTest.dequeue());
               }
                countDownLatch.countDown();
            });
            consumerThread.start();
        }
    }

}