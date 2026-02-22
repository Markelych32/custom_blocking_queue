package ru.solonchev;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.math3.random.RandomDataGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.stream.IntStream;

@UtilityClass
public class TestUtility {

    private static final RandomDataGenerator randomDataGenerator = new RandomDataGenerator();
    private static final int LOWER_ELEMENT_VALUE_BOUND = -1000;
    private static final int UPPER_ELEMENT_VALUE_BOUND = 1000;


    public static int getRandomNumber(int lowerBound, int upperBound) {
        return randomDataGenerator.nextInt(lowerBound, upperBound);
    }

    public static int getRandomNumber() {
        return randomDataGenerator.nextInt(LOWER_ELEMENT_VALUE_BOUND, UPPER_ELEMENT_VALUE_BOUND);
    }

    public static int[] getRandomArrayInt(int length) {
        int[] result = new int[length];
        IntStream.range(NumberUtils.INTEGER_ZERO, length).forEach(i -> result[i] = getRandomNumber());
        return result;
    }

    public static int[][] getRandomMatrixInt(int rowsNumber, int columnsNumber) {
        int[][] result = new int[rowsNumber][columnsNumber];
        IntStream.range(NumberUtils.INTEGER_ZERO, rowsNumber).forEach(i -> result[i] = getRandomArrayInt(columnsNumber));
        return result;
    }

    public static void waitForThreadState(@NotNull Thread thread, Thread.State expectedThreadState) throws InterruptedException {
        while (!expectedThreadState.equals(thread.getState())) {
            Thread.sleep(TestConstant.THREAD_WAIT_CHANGE_STATUS_MS);
        }
    }

}
